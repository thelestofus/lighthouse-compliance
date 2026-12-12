package com.lighthouse.compliance.calculation.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class CertificationObligations {

    private final IdentityResolver identities;
    private final Set<String> activePeople;
    private final LocalDate referenceDate;

    public CertificationObligations(IdentityResolver identities, Set<String> activePeople, LocalDate referenceDate) {
        this.identities = identities;
        this.activePeople = activePeople;
        this.referenceDate = referenceDate;
    }

    public List<Obligation> build(List<CertificationInput> certifications) {
        List<CertificationInput> held = certifications.stream().filter(CertificationInput::countsAsObligation)
                .filter(certification -> certification.inForceOn(referenceDate)).toList();
        Set<String> renewed = held.stream().map(CertificationInput::renewsCertificationId)
                .filter(id -> id != null && !id.isBlank()).collect(Collectors.toSet());
        return held.stream()
                .filter(certification -> !renewed.contains(certification.certificationId()))
                .flatMap(certification -> identities.resolve(certification.emailKey()).personKey()
                        .filter(activePeople::contains)
                        .map(personKey -> new Obligation(personKey, certification.certificationId(), ObligationKind.CERTIFICATION,
                                certification.expirationDate(), DeadlineSource.CERTIFICATION_EXPIRY))
                        .stream())
                .toList();
    }
}
