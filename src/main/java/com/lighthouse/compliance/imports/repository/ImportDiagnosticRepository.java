package com.lighthouse.compliance.imports.repository;

import com.lighthouse.compliance.imports.domain.Severity;
import com.lighthouse.compliance.imports.entity.ImportDiagnostic;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ImportDiagnosticRepository extends JpaRepository<ImportDiagnostic, Long> {

    @Query("""
            select d.fileId as fileId, d.severity as severity, count(d) as total
            from ImportDiagnostic d
            where d.fileId in :fileIds
            group by d.fileId, d.severity
            """)
    List<SeverityCount> countBySeverity(@Param("fileIds") Collection<UUID> fileIds);

    @Query(value = """
            select d.id as id, d.fileId as fileId, f.originalName as fileName, d.rowNumber as rowNumber,
                   d.severity as severity, d.code as code, d.columnName as columnName, d.rawValue as rawValue,
                   d.outcome as outcome, d.detail as detail
            from ImportDiagnostic d join ImportFile f on f.id = d.fileId
            where f.batchId = :batchId
              and (:fileId is null or d.fileId = :fileId)
              and (:severity is null or d.severity = :severity)
              and (:code is null or d.code = :code)
            order by f.position, d.rowNumber nulls first, d.id
            """, countQuery = """
            select count(d)
            from ImportDiagnostic d join ImportFile f on f.id = d.fileId
            where f.batchId = :batchId
              and (:fileId is null or d.fileId = :fileId)
              and (:severity is null or d.severity = :severity)
              and (:code is null or d.code = :code)
            """)
    Page<DiagnosticRow> search(@Param("batchId") UUID batchId, @Param("fileId") UUID fileId,
            @Param("severity") Severity severity, @Param("code") String code, Pageable pageable);
}
