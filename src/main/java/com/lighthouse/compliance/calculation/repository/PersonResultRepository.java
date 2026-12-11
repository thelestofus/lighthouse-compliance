package com.lighthouse.compliance.calculation.repository;

import com.lighthouse.compliance.calculation.entity.PersonResult;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonResultRepository extends JpaRepository<PersonResult, UUID> {
}
