package guru.springframework.spring6restclient.config.health;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@Slf4j
public class AuthServerHealthIndicator implements HealthIndicator {

    private final RestClient restClient;

    private final String authServerUrl;

    private boolean wasDownLastCheck = true;

    public AuthServerHealthIndicator(@Value("${security.auth-server-health-url}") String authServerUrl) {
        this.restClient = RestClient.create();
        this.authServerUrl = authServerUrl;
    }

    @Override
    public Health health() {
        try {
            String response = this.restClient.get()
                .uri(this.authServerUrl + "/actuator/health")
                .retrieve()
                .body(String.class);
            if (response != null && response.contains("\"status\":\"UP\"")) {
                if (this.wasDownLastCheck) {
                    log.info("Auth server is ready again under {}", this.authServerUrl);
                }
                this.wasDownLastCheck = false;
                return Health.up().build();
            }
            else {
                log.warn("Auth server is not reporting UP status at {}", this.authServerUrl);
                this.wasDownLastCheck = true;
                return Health.down().build();
            }
        }
        catch (Exception e) {
            log.warn("Auth server is not reachable at {}", this.authServerUrl, e);
            this.wasDownLastCheck = true;
            return Health.down(e).build();
        }
    }

}
