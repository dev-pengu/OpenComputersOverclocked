package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.config.module.InternetConfig;
import io.pengudev.opencomputers.server.internet.InternetHttp;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

/** Internet card HTTP requests against a local server. */
@ExtendWith(ServerSideExtension.class)
class InternetCardHttpTest {

    private FileSystemComponentTest.Computer computer;
    private InternetCard card;
    private HttpServer server;
    private String base;
    /** What the server saw, by path: method, body, and the headers we look at. */
    private final Map<String, Map<String, String>> seen = new ConcurrentHashMap<>();

    @BeforeEach
    void setUp() throws IOException {
        ServerSideExtension.config(InternetConfig.class).filteringRules = new String[] { "allow ip:127.0.0.1",
                "deny all" };
        computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        card = new InternetCard();
        computer.node.connect(card.node());

        server = HttpServer.create(new InetSocketAddress(0), 0);
        int port = server.getAddress().getPort();
        base = "http://127.0.0.1:" + port;
        server.createContext("/echo", exchange -> {
            record(exchange);
            exchange.getResponseHeaders().add("X-GitHub-Request-Id", "abc");
            reply(exchange, 200, exchange.getRequestMethod() + " " + seen.get("/echo").get("body"));
        });
        server.createContext("/missing", exchange -> reply(exchange, 404, "nope"));
        server.createContext("/moved", exchange -> {
            record(exchange);
            exchange.getResponseHeaders().add("Location", "/echo?from=moved");
            reply(exchange, 302, "");
        });
        server.createContext("/elsewhere", exchange -> {
            exchange.getResponseHeaders().add("Location", "http://localhost:" + port + "/echo");
            reply(exchange, 307, "");
        });
        server.createContext("/blocked", exchange -> {
            exchange.getResponseHeaders().add("Location", "http://[::1]:" + port + "/echo");
            reply(exchange, 302, "");
        });
        server.createContext("/big", exchange -> reply(exchange, 200, "x".repeat(100_000)));
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void record(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        seen.put(exchange.getRequestURI().getPath(), Map.of("method", exchange.getRequestMethod(), "body", body,
                "contentType", String.valueOf(contentType), "auth", String.valueOf(auth),
                "query", String.valueOf(exchange.getRequestURI().getRawQuery())));
    }

    private static void reply(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private InternetCard.HttpRequest request(Object... args) throws Exception {
        return (InternetCard.HttpRequest) ((Component) card.node()).invoke("request", computer, args)[0];
    }

    private void connect(InternetCard.HttpRequest request) throws Exception {
        for (int i = 0; i < 500; i++) {
            if ((boolean) request.finishConnect(computer, null)[0]) {
                return;
            }
            Thread.sleep(10);
        }
        fail("no response");
    }

    /** Reads the whole body like OpenOS' internet library: until read returns nil. */
    private String readAll(InternetCard.HttpRequest request) throws Exception {
        connect(request);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int i = 0; i < 5000; i++) {
            Object data = request.read(computer, new ArgumentsImpl(new Object[0]))[0];
            if (data == null) {
                return out.toString(StandardCharsets.UTF_8);
            }
            byte[] bytes = (byte[]) data;
            out.write(bytes);
            if (bytes.length == 0) {
                Thread.sleep(5);
            }
        }
        return fail("body never ended");
    }

    @Test
    void anyMethodWorks() throws Exception {
        assertEquals("PATCH {\"a\":1}", readAll(request(base + "/echo", "{\"a\":1}",
                Map.of("Content-Type", "application/json"), "PATCH")));
        assertEquals("application/json", seen.get("/echo").get("contentType"));
        assertEquals("DELETE ", readAll(request(base + "/echo", null, null, "delete")));
    }

    @Test
    void bodiesDefaultToFormsAndPost() throws Exception {
        assertEquals("POST a=1", readAll(request(base + "/echo", "a=1")));
        assertEquals("application/x-www-form-urlencoded", seen.get("/echo").get("contentType"));
        assertEquals("GET ", readAll(request(base + "/echo")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void headerNamesAreCapitalized() throws Exception {
        InternetCard.HttpRequest request = request(base + "/echo");
        connect(request);
        Object[] response = request.response(computer, null);
        assertEquals(200, response[0]);
        assertEquals("OK", response[1]);
        Map<String, String[]> headers = (Map<String, String[]>) response[2];
        // HttpClient lowercases names; scripts get the usual spelling back.
        assertArrayEquals(new String[] { "abc" }, headers.get("X-Github-Request-Id"));
        assertArrayEquals(new String[] { "4" }, headers.get("Content-Length"));
        assertEquals("ETag", InternetHttp.headerName("etag"));
        assertEquals("WWW-Authenticate", InternetHttp.headerName("www-authenticate"));
    }

    @Test
    void restrictedHeadersAreDropped() throws Exception {
        assertEquals("GET ", readAll(request(base + "/echo", null, Map.of("Host", "example.com",
                "Connection", "close"))));
    }

    @Test
    void errorStatusesFailWithTheResponseKept() throws Exception {
        InternetCard.HttpRequest request = request(base + "/missing");
        IOException error = assertThrows(IOException.class, () -> connect(request));
        assertEquals(base + "/missing", error.getMessage());
        assertEquals(404, request.response(computer, null)[0]);
        assertEquals("Not Found", request.response(computer, null)[1]);
    }

    @Test
    void redirectsAreFollowed() throws Exception {
        assertEquals("GET ", readAll(request(base + "/moved", "a=1")));
        assertEquals("POST", seen.get("/moved").get("method"));
        assertEquals("from=moved", seen.get("/echo").get("query"), "a 302 after POST continues with GET");
    }

    @Test
    void credentialsStayOnTheirHost() throws Exception {
        ServerSideExtension.config(InternetConfig.class).filteringRules = new String[] { "allow ip:127.0.0.1",
                "allow ip:0:0:0:0:0:0:0:1", "deny all" };
        assertEquals("POST x", readAll(request(base + "/elsewhere", "x", Map.of("Authorization", "token t"))));
        assertEquals("null", seen.get("/echo").get("auth"));
        assertEquals("POST x", readAll(request(base + "/echo", "x", Map.of("Authorization", "token t"))));
        assertEquals("token t", seen.get("/echo").get("auth"));
    }

    @Test
    void redirectsGoThroughTheFilter() throws Exception {
        IOException error = assertThrows(IOException.class, () -> connect(request(base + "/blocked")));
        assertEquals("address is not allowed", error.getMessage());
        assertFalse(seen.containsKey("/echo"));
    }

    @Test
    void largeBodiesArriveWhole() throws Exception {
        assertEquals(100_000, readAll(request(base + "/big")).length());
    }

    @Test
    void addressesAreEscaped() throws Exception {
        readAll(request(base + "/echo?q=a b|c&ok=%41"));
        assertEquals("q=a%20b%7Cc&ok=%41", seen.get("/echo").get("query"));
    }

    @Test
    void closingFreesTheSlot() throws Exception {
        ServerSideExtension.config(InternetConfig.class).maxTcpConnections = 1;
        InternetCard.HttpRequest request = request(base + "/big");
        connect(request);
        request.close();
        assertEquals("GET ", readAll(request(base + "/echo")));
    }

    @Test
    void unknownMethodsAreRefusedUpFront() {
        assertThrows(IllegalArgumentException.class, () -> request(base + "/echo", null, null, "BAD METHOD"));
        assertTrue(List.of("CONNECT").stream().allMatch(method -> assertThrows(IllegalArgumentException.class,
                () -> request(base + "/echo", null, null, method)) != null));
    }
}
