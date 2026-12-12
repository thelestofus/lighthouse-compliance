package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.entity.Scenario;
import com.lighthouse.compliance.calculation.entity.ScenarioKind;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface ScenarioRepository extends JpaRepository<Scenario, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Scenario s where s.id = :id")
    Optional<Scenario> lockById(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "0"))
    @Query("select s from Scenario s where s.id = :id")
    Optional<Scenario> lockByIdWithoutWaiting(@Param("id") UUID id);

    List<Scenario> findAllByOrderByCreatedAtAscIdAsc();

    long countByKind(ScenarioKind kind);
}
