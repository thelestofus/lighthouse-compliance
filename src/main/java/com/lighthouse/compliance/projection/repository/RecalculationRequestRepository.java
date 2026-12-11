package com.lighthouse.compliance.projection.repository;

import com.lighthouse.compliance.projection.entity.RecalculationRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecalculationRequestRepository extends JpaRepository<RecalculationRequest, UUID> {

    List<RecalculationRequest> findAllByOrderByRequestedAtDescIdDesc();
}
