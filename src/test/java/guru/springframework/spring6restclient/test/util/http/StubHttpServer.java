package guru.springframework.spring6restclient.test.util.http;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpServer;

public class StubHttpServer {

    private final HttpServer server;

    private final AtomicReference<Response> response = new AtomicReference<>(new Response(200, ""));

    private final AtomicBoolean stopped = new AtomicBoolean();

    public StubHttpServer() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        this.server.createContext("/", (exchange) -> {
            Response current = this.response.get();
            byte[] body = current.body().getBytes(StandardCharsets.UTF_8);
            int length = body.length;
            int status = current.status();
            if (status == 204 || length == 0) {
                exchange.sendResponseHeaders(status, -1);
            }
            else {
                exchange.sendResponseHeaders(status, length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            }
            exchange.close();
        });
        this.server.start();
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + this.server.getAddress().getPort();
    }

    public void respondWith(int status, String body) {
        this.response.set(new Response(status, body));
    }

    public void stop() {
        if (this.stopped.compareAndSet(false, true)) {
            this.server.stop(0);
        }
    }

    private record Response(int status, String body) {
    }

}
