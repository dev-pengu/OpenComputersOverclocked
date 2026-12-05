package io.pengudev.opencomputers.client.datapad.report;

import io.pengudev.opencomputers.OpenComputers;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.concurrent.CompletableFuture;

/**
 * Sends a report's JSON to the bug report relay, which opens it as an issue on the mod's GitHub. The relay, not the
 * game, holds the GitHub key, so it can't be taken out of the mod and misused. The relay is the {@code
 * bug-report-relay} Cloudflare Worker in the mod-utils repository; its README has the full contract.
 * <p>
 * The relay gets a {@code POST} of the JSON with {@code Content-Type: application/json} and answers 201 with {@code
 * {"id": "#123", "url": "<issue>"}}, 429 when there are too many reports, and anything else when it failed, with
 * {@code {"error": "<message>"}}.
 * <p>
 * To show it's a real Minecraft account (against spam), the game first tells Mojang the player is joining a "server"
 * whose id is the SHA-1 of the report's bytes, the way joining a multiplayer server works, and sends the player's
 * name in {@value #USERNAME_HEADER}; the relay asks Mojang to confirm. The relay never sees the player's login. Where
 * that fails (offline or dev accounts), the report goes without the header and the relay decides.
 */
final class ReportSender {

    static final String USERNAME_HEADER = "X-Minecraft-Username";

    private static final Duration TIMEOUT = Duration.ofSeconds(20);
    private static @Nullable HttpClient client;

    private ReportSender() {}

    /** How sending went: sent with the issue's id and link, or not with the reason. */
    record Result(boolean sent, @Nullable String reference, @Nullable String url, @Nullable String error,
                  boolean tooMany) {}

    /** Call on the render thread: the account check reads the signed-in user there. */
    static CompletableFuture<Result> send(String url, String json, String version) {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            return CompletableFuture.completedFuture(failed("Bad report address: " + url));
        }
        Minecraft minecraft = Minecraft.getInstance();
        User user = minecraft.getUser();
        MinecraftSessionService sessions = minecraft.getMinecraftSessionService();
        return CompletableFuture.supplyAsync(() -> checkAccount(sessions, user, body), Util.ioPool())
                .thenCompose(username -> {
                    HttpRequest.Builder request = HttpRequest.newBuilder(uri)
                            .timeout(TIMEOUT)
                            .header("Content-Type", "application/json; charset=utf-8")
                            .header("User-Agent", "OpenComputersOverclocked/" + version)
                            .POST(HttpRequest.BodyPublishers.ofByteArray(body));
                    if (username != null) {
                        request.header(USERNAME_HEADER, username);
                    }
                    return client().sendAsync(request.build(),
                            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                })
                .thenApply(ReportSender::result)
                .exceptionally(error -> {
                    Throwable cause = error.getCause() != null ? error.getCause() : error;
                    String message = cause.getMessage();
                    return failed(message == null || message.isBlank() ? cause.getClass().getSimpleName() :
                            message);
                });
    }

    /** The player's name if Mojang took the join for this report, else null. Blocks. */
    private static @Nullable String checkAccount(MinecraftSessionService sessions, User user, byte[] body) {
        try {
            sessions.joinServer(user.getGameProfile(), user.getAccessToken(), serverId(body));
            return user.getName();
        } catch (AuthenticationException | RuntimeException e) {
            OpenComputers.log().info("Sending the bug report without a Minecraft account check: {}", e.getMessage());
            return null;
        }
    }

    /** The "server" id tying the account check to this report: the lowercase hex SHA-1 of its bytes. */
    static String serverId(byte[] body) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(body));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Result failed(String error) {
        return new Result(false, null, null, error, false);
    }

    private static Result result(HttpResponse<String> response) {
        int status = response.statusCode();
        if (status / 100 == 2) {
            return new Result(true, field(response.body(), "id"), field(response.body(), "url"), null, false);
        }
        if (status == 429) {
            return new Result(false, null, null, null, true);
        }
        String error = field(response.body(), "error");
        return failed(error != null ? error : "HTTP " + status);
    }

    /** A string field of a JSON object answer, if the answer is one and has it. */
    static @Nullable String field(@Nullable String body, String name) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
            return json.has(name) && json.get(name).isJsonPrimitive() ? json.get(name).getAsString() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static synchronized HttpClient client() {
        if (client == null) {
            client = HttpClient.newBuilder()
                    .connectTimeout(TIMEOUT)
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();
        }
        return client;
    }
}
