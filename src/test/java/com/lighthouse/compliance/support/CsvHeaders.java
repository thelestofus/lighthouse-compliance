package com.lighthouse.compliance.support;

public final class CsvHeaders {

    public static final String IFCAM = "ExternalId;Employee code;ID;Last Name;First name;Date of Job entry - UTC Date;Date archivage;PresenceWitness;Eligibility;Email address;Contrat;Poste;Domaine;Str. niv 3;Str. niv 4;Str. niv 5;Str. niv 6;Str. niv 7;Manager;N+2;Code;Grouping code;Formation;Version;Learning mode;Import Name;ExternalId (Import code);Session;Session créée par;Modalité d'inscription;Start of registration;End of registration;Nbre mails;Success;Date de la première complétude;Meilleur score %;1er succès;Progression %;1ère complétude;Temps passé (min);Durée estimée (en minutes);Nbre accès;Dernier accès;Nbre d'inscriptions";

    public static final String LINKEDIN = "Name,Email,Unique User ID,Content Name,Content Provider,Content Type,Content ID,Hours Viewed (LinkedIn Learning and Organization Content Only),Percent Completed,Started (PST/PDT),Last Viewed During Time Range (PST/PDT),Completed At (PST/PDT),Total Assessments,Number of Assessments Completed,Skills,Course Name (LinkedIn Videos Only),Course ID (LinkedIn Videos Only),Groups (At Time Of Engagement),Groups (Current Membership)";

    public static final String PLURALSIGHT = "AccountName,TeamName,FirstName,LastName,Email,Note,StartDate,ContentType,ContentId,ContentName,ContentDuration,LastViewDate,Year,Month,TotalHours,CompletionPercentage,Subjects,UserType,RoleType";

    private CsvHeaders() {
    }
}
