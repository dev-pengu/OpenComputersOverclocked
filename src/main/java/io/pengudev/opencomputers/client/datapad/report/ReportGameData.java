package io.pengudev.opencomputers.client.datapad.report;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.versions.forge.ForgeVersion;

import com.mojang.blaze3d.platform.GlUtil;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/** What a bug report can carry about the game besides the player's words. Read on the render thread. */
final class ReportGameData {

    static final int LOG_LINES = 150;
    static final int CRASH_LINES = 200;
    /** How much of the end of the log is read, enough for {@link #LOG_LINES} long lines. */
    private static final int LOG_TAIL_BYTES = 128 * 1024;

    private ReportGameData() {}

    /** Versions and the system, nothing personal. */
    static Map<String, String> game() {
        Map<String, String> game = new LinkedHashMap<>();
        game.put("version", modVersion());
        game.put("minecraft", SharedConstants.getCurrentVersion().getName());
        game.put("forge", ForgeVersion.getVersion());
        game.put("java", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")");
        game.put("os", System.getProperty("os.name") + " " + System.getProperty("os.version") + " " +
                System.getProperty("os.arch"));
        game.put("memory", Runtime.getRuntime().maxMemory() / (1024 * 1024) + " MB");
        game.put("cpu", GlUtil.getCpuInfo());
        game.put("gpu", GlUtil.getRenderer() + " (" + GlUtil.getVendor() + ")");
        game.put("opengl", GlUtil.getOpenGLVersion());
        Minecraft minecraft = Minecraft.getInstance();
        game.put("world", minecraft.level == null ? "none" : minecraft.hasSingleplayerServer() ? "singleplayer" :
                "multiplayer");
        game.put("language", minecraft.getLanguageManager().getSelected());
        return game;
    }

    /** Every mod loaded, as {@code "<id> <version>"}. */
    static List<String> mods() {
        return ModList.get().getMods().stream()
                .map(mod -> mod.getModId() + " " + mod.getVersion())
                .sorted()
                .toList();
    }

    static String modVersion() {
        return ModList.get().getModContainerById(Constants.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString()).orElse("unknown");
    }

    static String playerName() {
        return Minecraft.getInstance().getUser().getName();
    }

    /** What's hidden from the log and crash report: the player, and the computer's user and home folder. */
    static ReportScrubber scrubber() {
        List<ReportScrubber.Secret> secrets = new ArrayList<>();
        secrets.add(new ReportScrubber.Secret(System.getProperty("user.home", ""), "home"));
        secrets.add(new ReportScrubber.Secret(System.getProperty("user.name", ""), "user"));
        secrets.add(new ReportScrubber.Secret(playerName(), "player"));
        User user = Minecraft.getInstance().getUser();
        String uuid = user.getUuid();
        if (uuid != null && !uuid.isBlank()) {
            secrets.addAll(ReportScrubber.uuid(uuid, "player id"));
        }
        if (user.getAccessToken() != null) {
            secrets.add(new ReportScrubber.Secret(user.getAccessToken(), "hidden"));
        }
        return new ReportScrubber(secrets);
    }

    /** The last lines of the game's log, scrubbed, or an empty list if there's none. */
    static List<String> log(ReportScrubber scrubber) {
        Path log = FMLPaths.GAMEDIR.get().resolve("logs").resolve("latest.log");
        try {
            return scrubber.lastLines(tail(log), LOG_LINES);
        } catch (IOException e) {
            OpenComputers.log().warn("Couldn't read the log for a bug report", e);
            return List.of();
        }
    }

    /** The newest crash report, if there is one. */
    static Optional<Path> lastCrash() {
        Path folder = FMLPaths.GAMEDIR.get().resolve("crash-reports");
        if (!Files.isDirectory(folder)) {
            return Optional.empty();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(file -> file.getFileName().toString().endsWith(".txt"))
                    .max(Comparator.comparing(file -> file.toFile().lastModified()));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /** The beginning of the crash report, where the error is, scrubbed. */
    static @Nullable List<String> crash(Path report, ReportScrubber scrubber) {
        try (Stream<String> lines = Files.lines(report, StandardCharsets.UTF_8)) {
            List<String> head = lines.limit(CRASH_LINES).toList();
            List<String> scrubbed = new ArrayList<>(head.size() + 1);
            scrubbed.add("File: " + report.getFileName());
            scrubbed.addAll(scrubber.lastLines(head, CRASH_LINES));
            return scrubbed;
        } catch (IOException | java.io.UncheckedIOException e) {
            OpenComputers.log().warn("Couldn't read crash report {} for a bug report", report, e);
            return null;
        }
    }

    /** The lines at the end of the file, the first of which may be partial and is dropped. */
    private static List<String> tail(Path file) throws IOException {
        try (RandomAccessFile in = new RandomAccessFile(file.toFile(), "r")) {
            long length = in.length();
            long start = Math.max(0, length - LOG_TAIL_BYTES);
            byte[] bytes = new byte[(int) (length - start)];
            in.seek(start);
            in.readFully(bytes);
            List<String> lines = new ArrayList<>(List.of(new String(bytes, StandardCharsets.UTF_8).split("\\R")));
            if (start > 0 && !lines.isEmpty()) {
                lines.remove(0);
            }
            return lines;
        }
    }
}
