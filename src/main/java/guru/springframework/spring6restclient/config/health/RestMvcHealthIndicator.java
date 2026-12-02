package guru.springframework.spring6restclient.config.health;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@Slf4j
public class RestMvcHealthIndicator implements HealthIndicator {

    private final RestClient restClient;

    private final String restMvcUrl;

    private boolean wasDownLastCheck = true;

    public RestMvcHealthIndicator(@Value("${rest.mvcUrl}") String restMvcUrl) {
        this.restClient = RestClient.create();
        this.restMvcUrl = restMvcUrl;
    }

    @Override
    public Health health() {
        try {
            String response = this.restClient.get()
                .uri(this.restMvcUrl + "/actuator/health")
                .retrieve()
                .body(String.class);
            if (response != null && response.contains("\"status\":\"UP\"")) {
                if (this.wasDownLastCheck) {
                    log.info("MVC server is ready again under {}", this.restMvcUrl);
                }
                this.wasDownLastCheck = false;
                return Health.up().build();
            }
            else {
                log.warn("MVC server is not reporting UP status at {}", this.restMvcUrl);
                this.wasDownLastCheck = true;
                return Health.down().build();
            }
        }
        catch (Exception e) {
            log.warn("MVC server is not reachable at {}", this.restMvcUrl, e);
            this.wasDownLastCheck = true;
            return Health.down(e).build();
        }
    }

}
