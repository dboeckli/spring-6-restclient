package guru.springframework.spring6restclient.test.config;

import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.Ports;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.util.TestSocketUtils;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.ComposeContainer;
import org.testcontainers.containers.ContainerState;

import java.io.File;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ComposeTestSupport {

    public static final String MYSQL_SERVICE = "mysql";

    public static final int MYSQL_PORT = 3306;

    public static final String KAFKA_SERVICE = "kafka";

    public static final int KAFKA_PORT = 29092;

    public static final String AUTH_SERVER_SERVICE = "auth-server";

    public static final int AUTH_SERVER_PORT = 9000;

    public static final String REST_MVC_SERVICE = "rest-mvc";

    public static final int REST_MVC_PORT = 8081;

    public static final String GATEWAY_SERVICE = "gateway";

    public static final int GATEWAY_PORT = 8080;

    public static final String COLD_MICROSERVICE_SERVICE = "cold-micro-service";

    public static final int COLD_MICROSERVICE_PORT = 8081;

    public static final String COOL_MICROSERVICE_SERVICE = "cool-micro-service";

    public static final int COOL_MICROSERVICE_PORT = 8082;

    public static final String ICECOLD_MICROSERVICE_SERVICE = "icecold-micro-service";

    public static final int ICECOLD_MICROSERVICE_PORT = 8080;

    public static final String BUSYBOX_SERVICE = "busybox";

    private static final String PROJECT_NAME = "spring-6-restclient";

    private static final String MYSQL_HOST_PORT_ENV = "MYSQL_HOST_PORT";

    private static final String KAFKA_HOST_PORT_ENV = "KAFKA_HOST_PORT";

    private static final String KAFKA_PLAINTEXT_HOST_PORT_ENV = "KAFKA_PLAINTEXT_HOST_PORT";

    private static final String AUTH_SERVER_HOST_PORT_ENV = "AUTH_SERVER_HOST_PORT";

    private static final String REST_MVC_HOST_PORT_ENV = "REST_MVC_HOST_PORT";

    private static final String GATEWAY_HOST_PORT_ENV = "GATEWAY_HOST_PORT";

    private static final String COLD_MICROSERVICE_HOST_PORT_ENV = "COLD_MICROSERVICE_HOST_PORT";

    private static final String COOL_MICROSERVICE_HOST_PORT_ENV = "COOL_MICROSERVICE_HOST_PORT";

    private static final String ICECOLD_MICROSERVICE_HOST_PORT_ENV = "ICECOLD_MICROSERVICE_HOST_PORT";

    private ComposeTestSupport() {
    }

    public static ComposeContainer composeContainer(Class<?> testClass, String... services) {
        ComposeContainer composeContainer = new ComposeContainer(projectName(testClass), new File("compose.yaml"));
        if (services.length > 0) {
            composeContainer.withServices(services);
        }
        reserveHostPorts().forEach((name, port) -> composeContainer.withEnv(name, String.valueOf(port)));
        return composeContainer;
    }

    public static String projectName(Class<?> testClass) {
        String className = testClass.getSimpleName().replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
        return PROJECT_NAME + "-" + className;
    }

    public static String serviceUrl(ComposeContainer composeContainer, String serviceName, int servicePort) {
        return "http://" + DockerClientFactory.instance().dockerHostIpAddress() + ":"
                + mappedComposePort(composeContainer, serviceName, servicePort);
    }

    public static String authServerUrl(ComposeContainer composeContainer) {
        return serviceUrl(composeContainer, AUTH_SERVER_SERVICE, AUTH_SERVER_PORT);
    }

    public static String restMvcUrl(ComposeContainer composeContainer) {
        return serviceUrl(composeContainer, REST_MVC_SERVICE, REST_MVC_PORT);
    }

    public static String gatewayUrl(ComposeContainer composeContainer) {
        return serviceUrl(composeContainer, GATEWAY_SERVICE, GATEWAY_PORT);
    }

    public static void registerAuthServerProperties(DynamicPropertyRegistry registry,
            ComposeContainer composeContainer) {
        registry.add("security.auth-server-health-url", () -> authServerUrl(composeContainer));
        registry.add("spring.security.oauth2.client.provider.springauth.token-uri",
                () -> authServerUrl(composeContainer) + "/oauth2/token");
        registry.add("spring.security.oauth2.client.provider.springauth.authorization-uri",
                () -> authServerUrl(composeContainer) + "/auth2/authorize");
    }

    public static void registerGatewayUrl(DynamicPropertyRegistry registry, ComposeContainer composeContainer) {
        registry.add("rest.gatewayUrl", () -> gatewayUrl(composeContainer));
    }

    public static void registerRestMvcUrl(DynamicPropertyRegistry registry, ComposeContainer composeContainer) {
        registry.add("rest.mvcUrl", () -> restMvcUrl(composeContainer));
    }

    public static void registerApplicationProperties(DynamicPropertyRegistry registry,
            ComposeContainer composeContainer) {
        registerAuthServerProperties(registry, composeContainer);
        registerGatewayUrl(registry, composeContainer);
        registerRestMvcUrl(registry, composeContainer);
    }

    private static Map<String, Integer> reserveHostPorts() {
        Set<Integer> reservedPorts = new HashSet<>();
        Map<String, Integer> hostPorts = new LinkedHashMap<>();
        for (String envName : new String[] { MYSQL_HOST_PORT_ENV, KAFKA_HOST_PORT_ENV, KAFKA_PLAINTEXT_HOST_PORT_ENV,
                AUTH_SERVER_HOST_PORT_ENV, REST_MVC_HOST_PORT_ENV, GATEWAY_HOST_PORT_ENV,
                COLD_MICROSERVICE_HOST_PORT_ENV, COOL_MICROSERVICE_HOST_PORT_ENV,
                ICECOLD_MICROSERVICE_HOST_PORT_ENV }) {
            hostPorts.put(envName, findAvailableTcpPort(reservedPorts));
        }
        return hostPorts;
    }

    private static int findAvailableTcpPort(Set<Integer> reservedPorts) {
        int port;
        do {
            port = TestSocketUtils.findAvailableTcpPort();
        }
        while (!reservedPorts.add(port));
        return port;
    }

    private static int mappedComposePort(ComposeContainer composeContainer, String serviceName, int containerPort) {
        ContainerState container = composeContainer.getContainerByServiceName(serviceName)
            .orElseThrow(() -> new IllegalStateException("Compose service not found: " + serviceName));
        Ports.Binding[] bindings = container.getContainerInfo()
            .getNetworkSettings()
            .getPorts()
            .getBindings()
            .get(new ExposedPort(containerPort));
        if (bindings == null || bindings.length == 0 || bindings[0] == null) {
            throw new IllegalStateException(
                    "No host port binding found for service " + serviceName + " port " + containerPort);
        }
        return Integer.parseInt(bindings[0].getHostPortSpec());
    }

}
