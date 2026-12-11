package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.platform.audit.AuditEvent;
import com.lighthouse.compliance.platform.audit.AuditEventRepository;
import com.lighthouse.compliance.platform.web.ApiException;
import com.lighthouse.compliance.views.domain.StateLabels;
import com.lighthouse.compliance.views.dto.TrainingViews.AuditData;
import com.lighthouse.compliance.views.dto.TrainingViews.AuditEntry;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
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
        List<AuditEntry> entries = found.stream().map(AuditViewService::entry).toList();
        operations.success("audit.list", null, entries.size(), started);
        return new AuditData(LocalDate.now(clock.withZone(ZoneOffset.UTC)), entries, found.getNumber(), found.getSize(),
                found.getTotalElements(), found.getTotalPages());
    }

    private static AuditEntry entry(AuditEvent event) {
        ZonedDateTime when = event.getOccurredAt().atZone(ZoneOffset.UTC);
        return new AuditEntry(event.getId(), when.toLocalDate(), when.format(TIME), event.getActorUsername(), StateLabels.role(event.getActorRole()),
                event.getAction(), event.getTargetType(), event.getTargetId(), event.getOutcome(), event.getDetails().get("old"),
                event.getDetails().get("new"), event.getDetails());
    }
}
