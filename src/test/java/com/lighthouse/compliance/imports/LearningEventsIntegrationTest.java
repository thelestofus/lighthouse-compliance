package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.lighthouse.compliance.platform.messaging.MessagingNames;
import com.lighthouse.compliance.projection.service.BaselineRecalculationJob;
import com.lighthouse.compliance.support.LogCapture;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lighthouse.imports.poll-interval=PT0.25S",
        "lighthouse.imports.max-batches-per-user=1000",
        "lighthouse.calculation.debounce=PT1H"
})
class LearningEventsIntegrationTest extends AbstractImportIntegrationTest {

    private static final String ANA = "ana@example.invalid";
    private static final String EXPIRED = "2026-06-01";
    private static final String VALID = "2027-06-01";

    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private RabbitAdmin admin;

    @Autowired
    private BaselineRecalculationJob job;

    @Autowired
    private FailingEventHandler failing;

    @BeforeEach
    void importBaseline() throws Exception {
        admin.purgeQueue(MessagingNames.LEARNING_EVENTS_QUEUE, false);
        admin.purgeQueue(MessagingNames.LEARNING_EVENTS_DEAD_LETTER_QUEUE, false);
        importAndWait(SyntheticFiles.hr(), SyntheticFiles.structures(), SyntheticFiles.groups(), SyntheticFiles.mapping(),
                SyntheticFiles.catalogue(), SyntheticFiles.supplementary());
        job.recalculateWhenRequested();
        jdbc.update("DELETE FROM compliance.outbox_event");
    }

    @Test
    void validatedCertificationChangesThePersonStateAfterRecalculation() {
        assertThat(anaState()).isEqualTo("COMPLIANT");

        send(UUID.randomUUID(), "learning.certification.validated", certification("CERT-1", EXPIRED, "VALIDATED"));
        awaitProcessed(1);
        job.recalculateWhenRequested();

        assertThat(anaState()).isEqualTo("NON_COMPLIANT");
        assertThat(count("recalculation_request")).isZero();
    }

    @Test
    void theSameEventDeliveredTwiceChangesNothingMore() {
        UUID eventId = UUID.randomUUID();
        send(eventId, "learning.certification.validated", certification("CERT-1", EXPIRED, "VALIDATED"));
        awaitProcessed(1);

        send(eventId, "learning.certification.validated", certification("CERT-1", EXPIRED, "VALIDATED").replace("Cert CERT-1", "Changed"));
        send(UUID.randomUUID(), "learning.request.changed", request());
        awaitProcessed(2);

        assertThat(jdbc.queryForObject("SELECT name FROM compliance.certification_projection WHERE certification_id = 'CERT-1'",
                String.class)).isEqualTo("Cert CERT-1");
        assertThat(count("recalculation_request")).isEqualTo(2);
    }

    @Test
    void aBurstOfTwentyEventsCausesOneRecalculation() {
        int runsBefore = count("calculation_run");

        for (int index = 0; index < 20; index++) {
            send(UUID.randomUUID(), "learning.certification.validated", certification("CERT-" + index, VALID, "VALIDATED"));
        }
        awaitProcessed(20);
        job.recalculateWhenRequested();

        assertThat(count("calculation_run")).isEqualTo(runsBefore + 1);
        assertThat(count("recalculation_request")).isZero();
    }

    @Test
    void aFailingHandlerGoesToTheDeadLetterQueueAfterFiveDeliveries() {
        UUID eventId = UUID.randomUUID();

        send(eventId, FailingEventHandler.EVENT_TYPE, "{\"any\":true}");

        Message dead = await().atMost(Duration.ofSeconds(60))
                .until(() -> rabbit.receive(MessagingNames.LEARNING_EVENTS_DEAD_LETTER_QUEUE), Objects::nonNull);
        assertThat(dead.getMessageProperties().getMessageId()).isEqualTo(eventId.toString());
        assertThat(failing.calls()).isEqualTo(5);
    }

    @Test
    void publishesTransitionsOnlyForRealWorseningsAndNeverOnTheFirstRun() {
        assertThat(count("outbox_event")).isZero();
        send(UUID.randomUUID(), "learning.certification.validated", certification("CERT-1", VALID, "VALIDATED"));
        awaitProcessed(1);
        job.recalculateWhenRequested();
        assertThat(transitions()).isZero();

        send(UUID.randomUUID(), "learning.certification.expired", certification("CERT-1", EXPIRED, "EXPIRED"));
        awaitProcessed(2);
        job.recalculateWhenRequested();
        assertThat(transitions()).isEqualTo(1);

        job.recalculateWhenRequested();
        send(UUID.randomUUID(), "learning.request.changed", request());
        awaitProcessed(3);
        job.recalculateWhenRequested();
        assertThat(transitions()).isEqualTo(1);
    }

    @Test
    void theConsumedEventCorrelationIdAppearsOnTheRecalculationLogLines() {
        UUID eventId = UUID.randomUUID();
        String correlationId = "corr-" + eventId.toString().substring(0, 8);

        try (LogCapture capture = LogCapture.capture()) {
            send(eventId, "learning.certification.validated", certification("CERT-1", EXPIRED, "VALIDATED"));
            awaitProcessed(1);
            job.recalculateWhenRequested();

            assertThat(capture.withMessage("calculation.trigger")).singleElement().satisfies(line -> {
                assertThat(LogCapture.correlationId(line)).isEqualTo(correlationId);
                assertThat(LogCapture.value(line, "reason")).isEqualTo("learning.certification.validated");
                assertThat(LogCapture.value(line, "eventId")).isEqualTo(eventId);
            });
            assertThat(capture.withMessage("calculation.completed")).singleElement()
                    .satisfies(line -> assertThat(LogCapture.correlationId(line)).isEqualTo(correlationId));
        }
    }

    private String anaState() {
        return jdbc.queryForObject("SELECT pr.state FROM compliance.person_result pr "
                + "JOIN compliance.scenario s ON s.current_run_id = pr.run_id "
                + "JOIN compliance.person p ON p.id = pr.person_id WHERE p.email_key = ?", String.class, ANA);
    }

    private int transitions() {
        Integer total = jdbc.queryForObject(
                "SELECT count(*) FROM compliance.outbox_event WHERE event_type = 'compliance.obligation.transitioned'", Integer.class);
        return total == null ? 0 : total;
    }

    private void awaitProcessed(int expected) {
        await().atMost(Duration.ofSeconds(60)).untilAsserted(() -> assertThat(count("processed_event")).isEqualTo(expected));
    }

    private void send(UUID eventId, String eventType, String payload) {
        String body = """
                {"eventId":"%s","eventType":"%s","schemaVersion":1,"occurredAt":"%s","producer":"learning",\
                "correlationId":"corr-%s","payload":%s}"""
                .formatted(eventId, eventType, Instant.now(), eventId.toString().substring(0, 8), payload);
        Message message = MessageBuilder.withBody(body.getBytes(StandardCharsets.UTF_8))
                .setMessageId(eventId.toString())
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .build();
        rabbit.send(MessagingNames.EVENTS_EXCHANGE, eventType, message);
    }

    private static String certification(String id, String expiration, String state) {
        return """
                {"certificationId":"%s","personId":"%s","emailKey":"%s","name":"Cert %s","issuer":"Issuer",\
                "obtainedDate":"2025-06-01","expirationDate":"%s","roleRelevant":true,"validationState":"%s",\
                "renewsCertificationId":null}""".formatted(id, UUID.nameUUIDFromBytes(ANA.getBytes(StandardCharsets.UTF_8)), ANA, id,
                expiration, state);
    }

    private static String request() {
        return """
                {"requestId":"REQ-1","personId":"%s","courseId":"C1","requestDate":"2026-03-01","costEur":10.00,"paid":false,\
                "state":"APPROVED","stage":"DONE"}""".formatted(UUID.nameUUIDFromBytes(ANA.getBytes(StandardCharsets.UTF_8)));
    }
}
