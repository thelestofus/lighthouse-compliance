package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.domain.ActivityProvider;
import com.lighthouse.compliance.imports.entity.LearningActivity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LearningActivityRepository extends JpaRepository<LearningActivity, UUID> {

    List<LearningActivity> findByProviderAndNaturalKeyIn(ActivityProvider provider, Collection<String> naturalKeys);

    Page<LearningActivity> findByProvider(ActivityProvider provider, Pageable pageable);

    @Query("""
            select a.provider as provider,
                   count(a) as activities,
                   sum(case when a.completed = true then 1 else 0 end) as completed,
                   count(distinct a.sourceEmail) as people,
                   sum(a.observedHours) as observedHours,
                   sum(case when a.observedHours is null then 1 else 0 end) as activitiesWithoutHours
            from LearningActivity a
            group by a.provider
            order by a.provider
            """)
    List<ProviderTotals> summarizeByProvider();
}
