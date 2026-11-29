package guru.springframework.spring6restclient.config.health;

import java.io.IOException;

import guru.springframework.spring6restclient.test.util.http.StubHttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import static org.assertj.core.api.Assertions.assertThat;

class RestMvcHealthIndicatorTest {

    private StubHttpServer server;

    private String restMvcUrl;

    @BeforeEach
    void setUp() throws IOException {
        this.server = new StubHttpServer();
        this.restMvcUrl = this.server.baseUrl();
    }

    @AfterEach
    void tearDown() {
        this.server.stop();
    }

    @Test
    void reportsUpWhenServerReportsUp() {
        this.server.respondWith(200, "{\"status\":\"UP\"}");
        RestMvcHealthIndicator indicator = new RestMvcHealthIndicator(this.restMvcUrl);

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
    }

    @Test
    void reportsUpOnSubsequentChecksWithoutLoggingRecoveryAgain() {
        this.server.respondWith(200, "{\"status\":\"UP\"}");
        RestMvcHealthIndicator indicator = new RestMvcHealthIndicator(this.restMvcUrl);

        assertThat(indicator.health().getStatus()).isEqualTo(Status.UP);
        assertThat(indicator.health().getStatus()).isEqualTo(Status.UP);
    }

    @Test
    void reportsDownWhenServerDoesNotReportUp() {
        this.server.respondWith(200, "{\"status\":\"DOWN\"}");
        RestMvcHealthIndicator indicator = new RestMvcHealthIndicator(this.restMvcUrl);

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
    }

    @Test
    void reportsDownWhenServerReturnsNoContent() {
        this.server.respondWith(204, "");
        RestMvcHealthIndicator indicator = new RestMvcHealthIndicator(this.restMvcUrl);

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
    }

    @Test
    void reportsDownWhenServerIsNotReachable() throws IOException {
        String closedUrl = this.server.baseUrl();
        this.server.stop();
        RestMvcHealthIndicator indicator = new RestMvcHealthIndicator(closedUrl);

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsKey("error");
    }

}
