package guru.springframework.spring6restclient.config;

import java.net.URI;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OAuthClientInterceptorTest {

    private OAuth2AuthorizedClientManager manager;

    private ClientRegistration clientRegistration;

    private OAuthClientInterceptor interceptor;

    @BeforeEach
    void setUp() {
        this.manager = mock(OAuth2AuthorizedClientManager.class);
        ClientRegistrationRepository repository = mock(ClientRegistrationRepository.class);
        this.clientRegistration = ClientRegistration.withRegistrationId("springauth")
            .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
            .clientId("test-client")
            .tokenUri("http://localhost/token")
            .build();
        when(repository.findByRegistrationId("springauth")).thenReturn(this.clientRegistration);
        this.interceptor = new OAuthClientInterceptor(this.manager, repository);
    }

    @Test
    void addsBearerTokenToRequest() throws Exception {
        OAuth2AccessToken token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "token-value", Instant.MIN,
                Instant.MAX);
        when(this.manager.authorize(any()))
            .thenReturn(new OAuth2AuthorizedClient(this.clientRegistration, "test-client", token));
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET,
                URI.create("http://localhost/resource"));
        byte[] body = new byte[0];
        ClientHttpResponse expectedResponse = new MockClientHttpResponse(new byte[0], HttpStatus.OK);
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        when(execution.execute(request, body)).thenReturn(expectedResponse);

        ClientHttpResponse response = this.interceptor.intercept(request, body, execution);

        assertThat(response).isSameAs(expectedResponse);
        assertThat(request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer token-value");
    }

    @Test
    void throwsWhenAuthorizedClientIsMissing() {
        when(this.manager.authorize(any())).thenReturn(null);
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET,
                URI.create("http://localhost/resource"));
        byte[] body = new byte[0];
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);

        assertThatThrownBy(() -> this.interceptor.intercept(request, body, execution))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Missing credentials");
    }

}
