package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.domain.PersonState;
import com.lighthouse.compliance.calculation.entity.PersonResult;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PersonResultRepository extends JpaRepository<PersonResult, UUID> {

    Optional<PersonResult> findByRunIdAndPersonId(UUID runId, UUID personId);

    Page<PersonResult> findByRunIdAndManagerPersonIdAndActiveTrueOrderByPersonId(UUID runId, UUID managerPersonId, Pageable pageable);

    @Query("select p.state as state, count(p) as total from PersonResult p where " + PersonScope.FILTER + " group by p.state")
    List<StateCount> countByState(@Param("runId") UUID runId, @Param("bu") String bu, @Param("category") String category,
            @Param("personId") UUID personId);

    @Query("""
            select p.primaryBu as primaryBu, p.buSupported as buSupported, p.state as state, count(p) as total
            from PersonResult p
            where p.runId = :runId and p.active = true
            group by p.primaryBu, p.buSupported, p.state
            """)
    List<BucketStateCount> countByBucketAndState(@Param("runId") UUID runId);

    @Query(value = "select p from PersonResult p join Person pe on pe.id = p.personId where " + PersonScope.FILTER
            + " and (:state is null or p.state = :state) and (:pattern is null or lower(pe.emailKey) like :pattern escape '\\')"
            + " order by pe.emailKey, p.personId",
            countQuery = "select count(p) from PersonResult p join Person pe on pe.id = p.personId where " + PersonScope.FILTER
                    + " and (:state is null or p.state = :state) and (:pattern is null or lower(pe.emailKey) like :pattern escape '\\')")
    Page<PersonResult> findPeople(@Param("runId") UUID runId, @Param("bu") String bu, @Param("category") String category,
            @Param("personId") UUID personId, @Param("state") PersonState state, @Param("pattern") String pattern, Pageable pageable);

    @Query(value = "select p from PersonResult p where " + PersonScope.FILTER + " and p.state in :states order by p.personId",
            countQuery = "select count(p) from PersonResult p where " + PersonScope.FILTER + " and p.state in :states")
    Page<PersonResult> findInScopeWithStates(@Param("runId") UUID runId, @Param("bu") String bu, @Param("category") String category,
            @Param("personId") UUID personId, @Param("states") Collection<PersonState> states, Pageable pageable);
}
