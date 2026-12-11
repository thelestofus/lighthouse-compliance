package com.lighthouse.compliance.imports.entity;

import com.lighthouse.compliance.imports.domain.RowDiagnostic;
import com.lighthouse.compliance.imports.domain.Severity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "import_diagnostic")
public class ImportDiagnostic {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "import_diagnostic_gen")
    @SequenceGenerator(name = "import_diagnostic_gen", sequenceName = "import_diagnostic_seq", allocationSize = 50)
    private Long id;

    @Column(name = "file_id")
    private UUID fileId;

    @Column(name = "row_number")
    private Integer rowNumber;

    @Enumerated(EnumType.STRING)
    private Severity severity;

    private String code;

    @Column(name = "column_name")
    private String columnName;

    @Column(name = "raw_value")
    private String rawValue;

    private String outcome;

    private String detail;

    public ImportDiagnostic(UUID fileId, RowDiagnostic diagnostic) {
        this.fileId = fileId;
        this.rowNumber = diagnostic.rowNumber();
        this.severity = diagnostic.severity();
        this.code = diagnostic.code();
        this.columnName = diagnostic.column();
        this.rawValue = diagnostic.rawValue();
        this.outcome = diagnostic.outcome();
        this.detail = diagnostic.detail();
    }
}
