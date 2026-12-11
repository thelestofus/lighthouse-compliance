package com.lighthouse.compliance.imports;

import static org.assertj.core.api.Assertions.assertThat;

import com.lighthouse.compliance.support.Fixtures;
import com.lighthouse.compliance.support.LocalJwt;
import com.lighthouse.compliance.support.LocalJwtConfig;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(LocalJwtConfig.class)
@TestPropertySource(properties = {
        "lighthouse.imports.scheduler.enabled=false",
        "spring.servlet.multipart.max-request-size=3KB"
})
class ImportMultipartLimitIntegrationTest extends AbstractImportIntegrationTest {

    private static final String BOUNDARY = "lighthouse-test-boundary";

    @LocalServerPort
    int port;

    private static byte[] multipartBody(int files) {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        byte[] content = Fixtures.bytes(Fixtures.PLURALSIGHT_FILE);
        for (int index = 0; index < files; index++) {
            body.writeBytes(("--" + BOUNDARY + "\r\nContent-Disposition: form-data; name=\"files\"; filename=\"p" + index
                    + ".csv\"\r\nContent-Type: text/csv\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            body.writeBytes(content);
            body.writeBytes("\r\n".getBytes(StandardCharsets.UTF_8));
        }
        body.writeBytes(("--" + BOUNDARY + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return body.toByteArray();
    }

    private HttpResponse<String> post(int files) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + IMPORTS))
                .header("Authorization", "Bearer " + LocalJwt.token("training-1", "training"))
                .header("Content-Type", "multipart/form-data; boundary=" + BOUNDARY)
                .POST(HttpRequest.BodyPublishers.ofByteArray(multipartBody(files)))
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void requestAboveTheMultipartLimitIsPayloadTooLarge() throws Exception {
        assertThat(Fixtures.bytes(Fixtures.PLURALSIGHT_FILE).length * 4).isGreaterThan(3 * 1024);

        HttpResponse<String> response = post(4);

        assertThat(response.statusCode()).isEqualTo(413);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(
                type -> assertThat(type).startsWith("application/problem+json"));
        assertNothingStored();
    }

    @Test
    void requestInsideTheMultipartLimitIsAccepted() throws Exception {
        HttpResponse<String> response = post(1);

        assertThat(response.statusCode()).isEqualTo(202);
    }
}
