package com.lighthouse.compliance.support;

import java.util.Arrays;
import java.util.List;

public final class DatasetHeaders {

    public static final String HR = "Full Name,Short Name,Employee Type,Internal KLx,External KLx,Organization,Business Unit,Other BU,Team,Other Team,Email,Email K Lx,Client Email,Profile,Seniority,Entry Date,Internalization Date,Leave Date,Windows,Role,Manager,Manager Email,French Speaker,English Speaker,Portuguese Speaker,Date Of Birth,Gender,Nationality,Hard Skills,Soft Skills,Job Title,Commentary,Is Active,Is Invited";
    public static final String STRUCTURES = "BU KLx 360,Structure Name";
    public static final String PIFOR_GROUPS = "KLx Int or Ext,Trainings groups target,PIFOR training list (pipe separated)";
    public static final String DIRECTORY_SPEC = "ExternalId,Login,LastName,FirstName,Mail,Import_DomainExternalId,Structures.Structure.ExternalId,Import_CodeProfils,Prefix,PositionTitle,JobStartedOn#,Category,ManagerExternalId#,Code,PasswordClear!,Gender,BornOn,DomainStartedOn#,StartedOn#,FinishedOn#,Language!,OptionalField1,OptionalField2,OptionalField3,OptionalField4#,OptionalEnumField4#,OptionalField5,ImportName";
    public static final String PREVIOUS_DIRECTORY = "ExternalID;Login;LastName;FirstName;Email;Import_DomainExternalId;Structures.Structure.ExternalId;Import_CodeProfils;Prefix;PositionTitle;JobStartedOn;Category;ManagerExternalId;Code;PasswordClear!;Gender;BornOn;DomainStartedOn;StartedOn;FinishedOn;Language!;OptionalField1;OptionalField2;OptionalField3;OptionalField4#;OptionalEnumField42;";
    public static final String CONTRACT_HISTORY = "PersonReference,SourceRow," + HR;
    public static final String MOVEMENTS = "MovementID,Scenario,EffectiveDate,EmployeeEmailBefore,EmployeeExternalIDBefore,BeforeJSON,AfterJSON,Provenance";
    public static final String PIFOR_MAPPING = "PIFORCode,CourseID,ProviderContentID,InitialDeadlineDays,Provenance";
    public static final String CATALOGUE = "CourseID,Provider,ProviderContentID,Title,Category,DurationHours,CostEUR,Active,ExternalURL,URLProvenance";
    public static final String SUPPLEMENTARY = "ActivityID,EmployeeEmail,Provider,ProviderContentID,CourseID,ProgressPercent,CompletionDate,ActivityDate,Hours,Provenance,RequestID";
    public static final String REQUESTS = "RequestID,EmployeeEmail,CourseID,RequestDate,CostEUR,Currency,State,Justification,Provenance";
    public static final String APPROVALS = "ApprovalID,RequestID,Sequence,Role,Decision,DecisionDate,Provenance";
    public static final String ASSIGNMENTS = "AssignmentID,EmployeeEmail,CourseID,Type,AssignedDate,TargetDate,Provenance";
    public static final String CERTIFICATIONS = "CertificationID,EmployeeEmail,Name,Issuer,ObtainedDate,ExpirationDate,RoleRelevant,ValidationState,EvidenceReference,CostEUR,Provenance";
    public static final String LEARNING_PATHS = "PathID,PathName,ModuleID,CourseID,Mandatory,Sequence";
    public static final String PATH_ASSIGNMENTS = "PathAssignmentID,EmployeeEmail,PathID,AssignedDate,TargetDate,Provenance";
    public static final String PLATFORM_ACCESS = "AccessID,EmployeeEmail,Provider,State,RenewalDate,Provenance";

    private DatasetHeaders() {
    }

    public static List<Object> columns(String header) {
        return Arrays.asList((Object[]) header.split("[,;]", -1));
    }
}
