package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.entity.Scenario;
import com.lighthouse.compliance.calculation.repository.ScenarioRepository;
import com.lighthouse.compliance.platform.web.ApiException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CourseRecords {

    private final JdbcClient jdbc;
    private final ScenarioRepository scenarios;

    public record Counts(LocalDate referenceDate, long total, long completed, long compliant, long atRisk, long nonCompliant) {
    }

    public record Activity(String provider, long records, long completed) {
    }

    public record Summary(Counts obligations, List<String> piforCodes, long importedVoluntary, List<Activity> activity) {
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Summary get(UUID scenarioId, String courseId, String provider, String contentId) {
        UUID scenario = scenarioId == null ? Scenario.BASELINE_ID : scenarioId;
        if (!scenarios.existsById(scenario)) {
            throw ApiException.notFound("Scenario not found.");
        }
        Counts counts = jdbc.sql("""
                select r.reference_date, count(o.id) as total,
                       count(*) filter (where o.training_status = 'COMPLETED') as completed,
                       count(*) filter (where o.compliance_status = 'COMPLIANT' and o.training_status <> 'COMPLETED') as compliant,
                       count(*) filter (where o.compliance_status = 'AT_RISK') as at_risk,
                       count(*) filter (where o.compliance_status = 'NON_COMPLIANT') as non_compliant
                from compliance.scenario s join compliance.calculation_run r on r.id = s.current_run_id
                left join compliance.obligation_result o on o.run_id = r.id and o.course_id = :courseId
                    and o.kind <> 'CERTIFICATION'
                    and exists (select 1 from compliance.person_result p
                        where p.run_id = r.id and p.person_id = o.person_id and p.active)
                where s.id = :scenario group by r.reference_date
                """).param("courseId", courseId).param("scenario", scenario)
                .query(Counts.class).optional().orElse(null);
        List<String> codes = jdbc.sql("""
                select natural_key from compliance.source_record where dataset_type = 'PIFOR_COURSE_MAPPING'
                    and present_in_latest and trim(cast(record_values as jsonb)->>'CourseID') = :courseId
                order by natural_key
                """).param("courseId", courseId).query(String.class).list();
        List<Activity> activity = jdbc.sql("""
                select provider, count(*) as records, count(*) filter (where completed) as completed
                from compliance.learning_activity
                where (provider = 'SUPPLEMENTARY' and trim(cast(source_values as jsonb)->>'CourseID') = :courseId)
                   or (nullif(:contentId, '') is not null and (
                       (provider = 'IFCAM' and :provider = 'IFCAM' and grouping_code = :contentId)
                    or (provider = 'LINKEDIN_LEARNING' and :provider = 'LinkedIn' and content_id = :contentId)
                    or (provider = 'PLURALSIGHT' and :provider = 'Pluralsight' and content_id = :contentId)))
                group by provider order by provider
                """).param("courseId", courseId).param("provider", provider).param("contentId", contentId)
                .query(Activity.class).list();
        long importedVoluntary = jdbc.sql("""
                select count(*) from compliance.source_record where dataset_type = 'TRAINING_ASSIGNMENTS'
                    and trim(cast(record_values as jsonb)->>'CourseID') = :courseId
                    and lower(trim(cast(record_values as jsonb)->>'Type')) = 'voluntary'
                """).param("courseId", courseId).query(Long.class).single();
        return new Summary(counts, codes, importedVoluntary, activity);
    }
}
