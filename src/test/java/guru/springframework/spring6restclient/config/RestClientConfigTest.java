package guru.springframework.spring6restclient.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;

import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.mockito.Mockito.mock;

class RestClientConfigTest {

    @Test
    void rejectsMissingGatewayUrl() {
        RestClientConfig config = new RestClientConfig();
        RestClientBuilderConfigurer configurer = mock(RestClientBuilderConfigurer.class);
        OAuthClientInterceptor interceptor = mock(OAuthClientInterceptor.class);

        assertThatNullPointerException().isThrownBy(() -> config.restClientBuilder(configurer, interceptor))
            .withMessage("rest.gatewayUrl must be configured");
    }

}
