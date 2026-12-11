package com.lighthouse.compliance.calculation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class RateCalculatorTest {

    private static Rate find(List<Rate> rates, RateType type, ScopeType scope, String key) {
        return rates.stream().filter(rate -> rate.type() == type && rate.scopeType() == scope && rate.scopeKey().equals(key))
                .findFirst().orElseThrow();
    }

    @Test
    void ratesKeepNumeratorAndDenominatorAndSumAcrossBusinessUnits() {
        List<PersonOutcome> people = List.of(
                Outcomes.person("a@example.invalid", "CACIB", PersonState.NON_COMPLIANT),
                Outcomes.person("b@example.invalid", "CACIB", PersonState.COMPLIANT),
                Outcomes.person("c@example.invalid", "AZQORE", PersonState.AT_RISK),
                Outcomes.person("d@example.invalid", "AZQORE", PersonState.NOT_APPLICABLE),
                Outcomes.person("e@example.invalid", "Nowhere", PersonState.UNRESOLVED));
        List<EvaluatedObligation> obligations = List.of(
                Outcomes.obligation("a@example.invalid", "C1", ComplianceStatus.NON_COMPLIANT),
                Outcomes.obligation("a@example.invalid", "C2", ComplianceStatus.COMPLIANT),
                Outcomes.obligation("b@example.invalid", "C1", ComplianceStatus.COMPLIANT),
                Outcomes.obligation("c@example.invalid", "C1", ComplianceStatus.AT_RISK));

        List<Rate> rates = new RateCalculator().calculate(people, obligations);

        Rate company = find(rates, RateType.OBLIGATION, ScopeType.COMPANY, "ALL");
        assertThat(company.numerator()).isEqualTo(3);
        assertThat(company.denominator()).isEqualTo(4);
        assertThat(company.percentage()).contains(new BigDecimal("75.000000"));
        Rate employees = find(rates, RateType.EMPLOYEE, ScopeType.COMPANY, "ALL");
        assertThat(employees.numerator()).isEqualTo(2);
        assertThat(employees.denominator()).isEqualTo(3);
        Rate cacib = find(rates, RateType.OBLIGATION, ScopeType.BU, "CACIB");
        Rate azqore = find(rates, RateType.OBLIGATION, ScopeType.BU, "AZQORE");
        assertThat(cacib.numerator() + azqore.numerator()).isEqualTo(company.numerator());
        assertThat(cacib.denominator() + azqore.denominator()).isEqualTo(company.denominator());
        assertThat(find(rates, RateType.TRAINING, ScopeType.COURSE, "C1").numerator()).isEqualTo(2);
        assertThat(find(rates, RateType.TRAINING, ScopeType.COURSE, "C1").denominator()).isEqualTo(3);
        assertThat(find(rates, RateType.EMPLOYEE, ScopeType.CATEGORY, "KLx_Int").denominator()).isEqualTo(3);
    }

    @Test
    void zeroDenominatorHasNoValueAndUnknownBucketIsExplicit() {
        List<PersonOutcome> people = List.of(Outcomes.person("e@example.invalid", "Nowhere", PersonState.UNRESOLVED));

        List<Rate> rates = new RateCalculator().calculate(people, List.of());

        Rate unknown = find(rates, RateType.EMPLOYEE, ScopeType.BU, "Unknown");
        assertThat(unknown.denominator()).isZero();
        assertThat(unknown.percentage()).isEmpty();
        assertThat(find(rates, RateType.OBLIGATION, ScopeType.COMPANY, "ALL").percentage()).isEmpty();
        assertThat(find(rates, RateType.OBLIGATION, ScopeType.COMPANY, "ALL").asDetail()).containsEntry("value", null);
    }
}
