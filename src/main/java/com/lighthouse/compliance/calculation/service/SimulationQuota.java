package com.lighthouse.compliance.calculation.service;

import com.lighthouse.compliance.calculation.entity.ScenarioKind;
import com.lighthouse.compliance.calculation.repository.ScenarioRepository;
import com.lighthouse.compliance.platform.web.ApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
class SimulationQuota {

    private static final long CREATION_LOCK = 0x4c48_5349_4d51L;

    private final JdbcClient jdbc;
    private final ScenarioRepository scenarios;
    private final CalculationProperties properties;

    void requireAvailable() {
        jdbc.sql("SELECT 1 FROM (SELECT pg_advisory_xact_lock(:key)) AS acquired")
                .param("key", CREATION_LOCK)
                .query(Integer.class)
                .single();
        long simulations = scenarios.countByKind(ScenarioKind.SIMULATION);
        if (simulations < properties.maxSimulations()) {
            return;
        }
        log.atWarn()
                .addKeyValue("operation", "scenario.create")
                .addKeyValue("outcome", "rejected")
                .addKeyValue("reason", "max_simulations")
                .addKeyValue("count", simulations)
                .log("scenario.rejected");
        throw ApiException.conflict("At most %d simulations can exist. Delete one first.".formatted(properties.maxSimulations()));
    }
}
