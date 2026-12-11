package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.entity.ProcessLock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface ProcessLockRepository extends JpaRepository<ProcessLock, String> {

    String ADMISSION = "import-admission";
    String CLAIM = "import-claim";

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ProcessLock> findByName(String name);

    default void lockAdmission() {
        acquire(ADMISSION);
    }

    default void lockClaim() {
        acquire(CLAIM);
    }

    private void acquire(String name) {
        findByName(name).orElseThrow(() -> new IllegalStateException("Process lock " + name + " is missing"));
    }
}
