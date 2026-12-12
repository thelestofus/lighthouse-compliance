package com.lighthouse.compliance.calculation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lighthouse.compliance.platform.web.ApiException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class RecalculationGateTest {

    private final RecalculationGate gate = new RecalculationGate(new CalculationProperties(1, 10, 20));

    @Test
    void refusesARecalculationWhileAllPermitsAreTaken() {
        ApiException refused = gate.run(() -> catchRefusal(() -> gate.run(() -> "inner")));

        assertThat(refused.status()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(refused.retryAfterSeconds()).isEqualTo(Optional.of(10L));
    }

    @Test
    void releasesThePermitAfterASuccessfulRecalculation() {
        gate.run(() -> "first");

        assertThat(gate.run(() -> "second")).isEqualTo("second");
    }

    @Test
    void releasesThePermitAfterAFailedRecalculation() {
        assertThatThrownBy(() -> gate.run(() -> {
            throw new IllegalStateException("engine failed");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(gate.run(() -> "after failure")).isEqualTo("after failure");
    }

    @Test
    void allowsAsManyNestedRecalculationsAsPermits() {
        RecalculationGate twoPermits = new RecalculationGate(new CalculationProperties(2, 10, 20));

        assertThat(twoPermits.run(() -> twoPermits.run(() -> "both"))).isEqualTo("both");
    }

    private static ApiException catchRefusal(Runnable call) {
        try {
            call.run();
        } catch (ApiException exception) {
            return exception;
        }
        throw new AssertionError("The recalculation was not refused");
    }
}
