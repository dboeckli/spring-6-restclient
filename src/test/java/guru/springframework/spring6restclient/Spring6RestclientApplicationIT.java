package guru.springframework.spring6restclient;

import guru.springframework.spring6restclient.client.BeerClient;
import guru.springframework.spring6restclient.dto.BeerDTO;
import guru.springframework.spring6restclient.test.config.ComposeTestSupport;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.ComposeContainer;
import org.testcontainers.containers.ContainerState;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.List;

import static guru.springframework.spring6restclient.test.util.docker.MvcServerTestUtil.checkMvcDatabaseInitDone;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("it")
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Slf4j
class Spring6RestclientApplicationIT {

    private static final Duration STARTUP_TIMEOUT = Duration.ofMinutes(5);

    @Container
    static final ComposeContainer COMPOSE_CONTAINER = ComposeTestSupport
        .composeContainer(Spring6RestclientApplicationIT.class)
        .withExposedService(ComposeTestSupport.MYSQL_SERVICE, ComposeTestSupport.MYSQL_PORT,
                Wait.forHealthcheck().withStartupTimeout(STARTUP_TIMEOUT))
        .withExposedService(ComposeTestSupport.KAFKA_SERVICE, ComposeTestSupport.KAFKA_PORT,
                Wait.forHealthcheck().withStartupTimeout(STARTUP_TIMEOUT))
        .withExposedService(ComposeTestSupport.AUTH_SERVER_SERVICE, ComposeTestSupport.AUTH_SERVER_PORT,
                Wait.forHttp("/actuator/health/readiness")
                    .forPort(ComposeTestSupport.AUTH_SERVER_PORT)
                    .forStatusCode(200)
                    .withStartupTimeout(STARTUP_TIMEOUT))
        .withExposedService(ComposeTestSupport.REST_MVC_SERVICE, ComposeTestSupport.REST_MVC_PORT,
                Wait.forHttp("/actuator/health/readiness")
                    .forPort(ComposeTestSupport.REST_MVC_PORT)
                    .forStatusCode(200)
                    .withStartupTimeout(STARTUP_TIMEOUT))
        .withExposedService(ComposeTestSupport.GATEWAY_SERVICE, ComposeTestSupport.GATEWAY_PORT,
                Wait.forHttp("/actuator/health/readiness")
                    .forPort(ComposeTestSupport.GATEWAY_PORT)
                    .forStatusCode(200)
                    .withStartupTimeout(STARTUP_TIMEOUT))
        .withExposedService(ComposeTestSupport.COLD_MICROSERVICE_SERVICE, ComposeTestSupport.COLD_MICROSERVICE_PORT,
                Wait.forHttp("/actuator/health/readiness")
                    .forPort(ComposeTestSupport.COLD_MICROSERVICE_PORT)
                    .forStatusCode(200)
                    .withStartupTimeout(STARTUP_TIMEOUT))
        .withExposedService(ComposeTestSupport.COOL_MICROSERVICE_SERVICE, ComposeTestSupport.COOL_MICROSERVICE_PORT,
                Wait.forHttp("/actuator/health/readiness")
                    .forPort(ComposeTestSupport.COOL_MICROSERVICE_PORT)
                    .forStatusCode(200)
                    .withStartupTimeout(STARTUP_TIMEOUT))
        .withExposedService(ComposeTestSupport.ICECOLD_MICROSERVICE_SERVICE,
                ComposeTestSupport.ICECOLD_MICROSERVICE_PORT,
                Wait.forHttp("/actuator/health/readiness")
                    .forPort(ComposeTestSupport.ICECOLD_MICROSERVICE_PORT)
                    .forStatusCode(200)
                    .withStartupTimeout(STARTUP_TIMEOUT))
        .waitingFor(ComposeTestSupport.BUSYBOX_SERVICE, Wait.forHealthcheck().withStartupTimeout(STARTUP_TIMEOUT))
        .withStartupTimeout(STARTUP_TIMEOUT);

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        ComposeTestSupport.registerApplicationProperties(registry, COMPOSE_CONTAINER);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BeerClient beerClient;

    @Test
    void testAllComposeServicesAreRunning() {
        List.of(ComposeTestSupport.MYSQL_SERVICE, ComposeTestSupport.KAFKA_SERVICE,
                ComposeTestSupport.AUTH_SERVER_SERVICE, ComposeTestSupport.REST_MVC_SERVICE,
                ComposeTestSupport.COLD_MICROSERVICE_SERVICE, ComposeTestSupport.COOL_MICROSERVICE_SERVICE,
                ComposeTestSupport.ICECOLD_MICROSERVICE_SERVICE, ComposeTestSupport.GATEWAY_SERVICE,
                ComposeTestSupport.BUSYBOX_SERVICE)
            .forEach(Spring6RestclientApplicationIT::assertServiceRunning);
    }

    @Test
    void testAuthServerHealthCheck() throws Exception {
        mockMvc.perform(get("/actuator/health/authServer"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void testRestMvcHealthCheck() throws Exception {
        mockMvc.perform(get("/actuator/health/restMvc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void testListBeersViaGateway() {
        checkMvcDatabaseInitDone(beerClient);

        Page<BeerDTO> page = beerClient.listBeers();

        assertFalse(page.isEmpty(), "Beer list should not be empty");
        assertEquals(503L, page.getTotalElements(), "Expected 503 beers in the database");
        assertEquals(25, page.getContent().size(), "Expected 25 beers per page");
    }

    private static void assertServiceRunning(String serviceName) {
        ContainerState container = COMPOSE_CONTAINER.getContainerByServiceName(serviceName)
            .orElseGet(() -> fail("Compose service not started: " + serviceName));
        assertTrue(container.isRunning(), "Compose service is not running: " + serviceName);
    }

}
