package io.pengudev.opencomputers.server.internet;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.InternetConfig;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.server.MinecraftServer;

import org.jetbrains.annotations.Nullable;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The HTTP side of internet cards, on {@link HttpClient}: building requests, the shared client, and redirects.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class InternetHttp {

    public static final int MAX_REDIRECTS = 20;

    private static final Set<String> RESTRICTED_HEADERS = Set.of("connection", "content-length", "expect", "host",
            "upgrade");

    private static final Set<String> CREDENTIAL_HEADERS = Set.of("authorization", "cookie", "proxy-authorization");

    private record Settings(Proxy proxy, int timeout) {}

    private static @Nullable Settings settings;
    private static @Nullable HttpClient client;

    public static synchronized HttpClient client() throws IOException {
        MinecraftServer server = OpenComputers.getMinecraftServer();
        Proxy proxy = server != null && server.getProxy() != null ? server.getProxy() : Proxy.NO_PROXY;
        Settings wanted = new Settings(proxy, timeout());
        if (client == null || !wanted.equals(settings)) {
            client = build(wanted);
            settings = wanted;
        }
        return client;
    }

    private static HttpClient build(Settings settings) throws IOException {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NEVER)
                .executor(InternetThreads.pool());
        switch (settings.proxy().type()) {
            case DIRECT -> builder.proxy(HttpClient.Builder.NO_PROXY);
            case HTTP -> builder.proxy(ProxySelector.of((InetSocketAddress) settings.proxy().address()));
            // HttpClient has no SOCKS support; refuse rather than quietly bypass the proxy.
            case SOCKS -> throw new IOException("http requests can't use the server's SOCKS proxy");
        }
        if (settings.timeout() > 0) {
            builder.connectTimeout(Duration.ofSeconds(settings.timeout()));
        }
        return builder.build();
    }

    private static int timeout() {
        return ConfigModules.get(InternetConfig.class).requestTimeout;
    }

    public static URI parse(String address) throws FileNotFoundException {
        URI uri;
        try {
            uri = new URI(escape(address));
        } catch (URISyntaxException e) {
            throw new FileNotFoundException(ErrorMessage.INVALID_ADDRESS);
        }
        if (uri.getScheme() == null) {
            throw new FileNotFoundException(ErrorMessage.INVALID_ADDRESS);
        }
        if (!uri.getScheme().equalsIgnoreCase("http") && !uri.getScheme().equalsIgnoreCase("https")) {
            throw new FileNotFoundException("unsupported protocol");
        }
        if (uri.getHost() == null) {
            throw new FileNotFoundException(ErrorMessage.INVALID_ADDRESS);
        }
        return uri;
    }

    static String escape(String address) {
        StringBuilder result = new StringBuilder(address.length());
        for (int i = 0; i < address.length(); i++) {
            char c = address.charAt(i);
            if (c == '%' && i + 2 < address.length() && isHex(address.charAt(i + 1)) && isHex(address.charAt(i + 2))) {
                result.append(c);
            } else if (c < 128 && c > ' ' && c != '%' && c != '"' && c != '<' && c != '>' && c != '\\' && c != '^' &&
                    c != '`' && c != '{' && c != '|' && c != '}' && c != 127) {
                        result.append(c);
                    } else {
                        int end = Character.isHighSurrogate(c) && i + 1 < address.length() ? i + 2 : i + 1;
                        for (byte b : address.substring(i, end).getBytes(StandardCharsets.UTF_8)) {
                            result.append('%').append(Character.toUpperCase(Character.forDigit((b >> 4) & 0xF, 16)))
                                    .append(Character.toUpperCase(Character.forDigit(b & 0xF, 16)));
                        }
                        i = end - 1;
                    }
        }
        return result.toString();
    }

    private static boolean isHex(char c) {
        return Character.digit(c, 16) >= 0;
    }

    /**
     * Builds a request. Without a method it's POST with a body and GET without one.
     *
     * @throws IllegalArgumentException for a method or header HTTP doesn't allow
     */
    public static HttpRequest request(URI uri, @Nullable String body, Map<String, String> headers,
                                      @Nullable String method) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri);
        if (timeout() > 0) {
            builder.timeout(Duration.ofSeconds(timeout()));
        }
        boolean hasContentType = false;
        for (Map.Entry<String, String> header : headers.entrySet()) {
            String name = header.getKey().toLowerCase(Locale.ROOT);
            if (!RESTRICTED_HEADERS.contains(name)) {
                builder.header(header.getKey(), header.getValue());
                hasContentType |= name.equals("content-type");
            }
        }
        if (body != null && !hasContentType) {
            builder.header("Content-Type", "application/x-www-form-urlencoded");
        }
        String verb = method != null ? method.toUpperCase(Locale.ROOT) : body != null ? "POST" : "GET";
        builder.method(verb, body != null ?
                HttpRequest.BodyPublishers.ofByteArray(body.getBytes(StandardCharsets.UTF_8)) :
                HttpRequest.BodyPublishers.noBody());
        return builder.build();
    }

    /**
     * The request to follow a redirect with, if the response is one. Like {@code HttpClient.Redirect.NORMAL}:
     * not from https to http; 303 (and 301/302 after a POST) continue with GET; credentials stay on the original
     * host.
     */
    public static Optional<HttpRequest> redirect(HttpRequest request, int status, HttpHeaders headers) {
        if (status != 301 && status != 302 && status != 303 && status != 307 && status != 308) {
            return Optional.empty();
        }
        Optional<String> location = headers.firstValue("Location");
        if (location.isEmpty()) {
            return Optional.empty();
        }
        URI target;
        try {
            target = request.uri().resolve(new URI(escape(location.get())));
        } catch (URISyntaxException | IllegalArgumentException e) {
            return Optional.empty();
        }
        String scheme = target.getScheme() == null ? "" : target.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https") || target.getHost() == null ||
                scheme.equals("http") && request.uri().getScheme().equalsIgnoreCase("https")) {
            return Optional.empty();
        }
        boolean sameHost = target.getHost().equalsIgnoreCase(request.uri().getHost());
        HttpRequest.Builder builder = HttpRequest.newBuilder(request,
                (name, value) -> sameHost || !CREDENTIAL_HEADERS.contains(name.toLowerCase(Locale.ROOT)))
                .uri(target);
        String method = request.method();
        if (status == 303 && !method.equals("HEAD") || (status == 301 || status == 302) && method.equals("POST")) {
            builder.method("GET", HttpRequest.BodyPublishers.noBody());
        }
        return Optional.of(builder.build());
    }

    public static IOException statusError(URI uri, int status) {
        return status == 404 || status == 410 ? new FileNotFoundException(uri.toString()) :
                new IOException("Server returned HTTP response code: " + status + " for URL: " + uri);
    }

    public static String headerName(String name) {
        String known = IRREGULAR_HEADERS.get(name.toLowerCase(Locale.ROOT));
        if (known != null) {
            return known;
        }
        StringBuilder result = new StringBuilder(name.length());
        boolean upper = true;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            result.append(upper ? Character.toUpperCase(c) : Character.toLowerCase(c));
            upper = c == '-';
        }
        return result.toString();
    }

    private static final Map<String, String> IRREGULAR_HEADERS = Map.ofEntries(
            Map.entry("etag", "ETag"),
            Map.entry("www-authenticate", "WWW-Authenticate"),
            Map.entry("content-md5", "Content-MD5"),
            Map.entry("dnt", "DNT"),
            Map.entry("te", "TE"),
            Map.entry("x-xss-protection", "X-XSS-Protection"),
            Map.entry("x-ua-compatible", "X-UA-Compatible"),
            Map.entry("x-dns-prefetch-control", "X-DNS-Prefetch-Control"));

    public static String reasonPhrase(int status) {
        return REASONS.getOrDefault(status, "");
    }

    private static final Map<Integer, String> REASONS = new HashMap<>();

    static {
        String[] reasons = {
                "100 Continue", "101 Switching Protocols", "200 OK", "201 Created", "202 Accepted",
                "203 Non-Authoritative Information", "204 No Content", "205 Reset Content", "206 Partial Content",
                "300 Multiple Choices", "301 Moved Permanently", "302 Found", "303 See Other", "304 Not Modified",
                "307 Temporary Redirect", "308 Permanent Redirect", "400 Bad Request", "401 Unauthorized",
                "402 Payment Required", "403 Forbidden", "404 Not Found", "405 Method Not Allowed",
                "406 Not Acceptable", "407 Proxy Authentication Required", "408 Request Timeout", "409 Conflict",
                "410 Gone", "411 Length Required", "412 Precondition Failed", "413 Content Too Large",
                "414 URI Too Long", "415 Unsupported Media Type", "416 Range Not Satisfiable",
                "417 Expectation Failed", "418 I'm a teapot", "421 Misdirected Request",
                "422 Unprocessable Content", "425 Too Early", "426 Upgrade Required", "428 Precondition Required",
                "429 Too Many Requests", "431 Request Header Fields Too Large",
                "451 Unavailable For Legal Reasons", "500 Internal Server Error", "501 Not Implemented",
                "502 Bad Gateway", "503 Service Unavailable", "504 Gateway Timeout",
                "505 HTTP Version Not Supported", "511 Network Authentication Required"
        };
        for (String reason : reasons) {
            REASONS.put(Integer.parseInt(reason.substring(0, 3)), reason.substring(4));
        }
    }
}
