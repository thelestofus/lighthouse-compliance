package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.platform.audit.AuditEvent;
import com.lighthouse.compliance.platform.audit.AuditEventRepository;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.views.domain.StateLabels;
import com.lighthouse.compliance.views.dto.TrainingViews.AuditData;
import com.lighthouse.compliance.views.dto.TrainingViews.AuditEntry;
import com.lighthouse.compliance.views.service.AuditSources.AuditSource;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditViewService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private static final Instant EARLIEST = Instant.EPOCH;
    private static final Instant LATEST = Instant.parse("9999-01-01T00:00:00Z");

    private final AuditEventRepository events;
    private final AuditSources auditSources;
    private final OperationLog operations;
    private final Clock clock;

    @Transactional(readOnly = true)
    public AuditData audit(LocalDate from, LocalDate to, int page, int size) {
        Instant started = operations.start();
        if (from != null && to != null && from.isAfter(to)) {
            throw ApiException.badRequest("from must not be after to.");
        }
        Page<AuditEvent> found = events.findBetween(from == null ? EARLIEST : from.atStartOfDay().toInstant(ZoneOffset.UTC),
                to == null ? LATEST : to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC), PageRequest.of(page, size));
        Function<AuditEvent, AuditSource> sources = auditSources.resolverFor(found.getContent());
        List<AuditEntry> entries = found.stream().map(event -> entry(event, sources.apply(event))).toList();
        operations.success("audit.list", null, entries.size(), started);
        return new AuditData(LocalDate.now(clock.withZone(ZoneOffset.UTC)), entries, found.getNumber(), found.getSize(),
                found.getTotalElements(), found.getTotalPages());
    }

    private static AuditEntry entry(AuditEvent event, AuditSource source) {
        ZonedDateTime when = event.getOccurredAt().atZone(ZoneOffset.UTC);
        return new AuditEntry(event.getId(), when.toLocalDate(), when.format(TIME), event.getActorUsername(), StateLabels.role(event.getActorRole()),
                event.getAction(), eventCode(event), event.getTargetType(), event.getTargetId(), event.getOutcome(),
                event.getDetails().get("old"), event.getDetails().get("new"), source.file(), source.row(), source.period(),
                event.getDetails());
    }

    private static String eventCode(AuditEvent event) {
        return event.getAction().toLowerCase(Locale.ROOT).replace('_', '.');
    }
}
