package io.pengudev.opencomputers.server.debug;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraftforge.fml.loading.FMLPaths;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Who may use debug cards, per the {@code debugCardAccess} setting. */
public final class DebugCardAccess {

    public record Context(String player, String nonce) {}

    private static @Nullable Whitelist whitelist;

    private DebugCardAccess() {}

    public static @Nullable String check(@Nullable Context context) {
        return switch (ConfigModules.get(ComputerConfig.class).debugCardAccess) {
            case ALLOW -> null;
            case DENY -> "debug card is disabled";
            case WHITELIST -> whitelist().check(context);
        };
    }

    public static @Nullable Whitelist whitelistIfEnabled() {
        return ConfigModules.get(ComputerConfig.class).debugCardAccess == ComputerConfig.DebugCardAccess.WHITELIST ?
                whitelist() : null;
    }

    private static synchronized Whitelist whitelist() {
        if (whitelist == null) {
            whitelist = new Whitelist(FMLPaths.CONFIGDIR.get().resolve(Constants.MOD_ID)
                    .resolve("debug_card_whitelist.txt"));
        }
        return whitelist;
    }

    public static final class Whitelist {

        private final Path file;
        private final Map<String, String> nonces = new TreeMap<>();
        private final SecureRandom random = new SecureRandom();

        public Whitelist(Path file) {
            this.file = file;
            load();
        }

        private synchronized void load() {
            nonces.clear();
            if (!Files.exists(file)) {
                return;
            }
            try {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    String[] parts = line.split(" ", 2);
                    if (parts.length == 2) {
                        nonces.put(parts[0], parts[1]);
                    }
                }
            } catch (IOException e) {
                OpenComputers.log().warn("Failed loading the debug card whitelist.", e);
            }
        }

        private synchronized void save() {
            try {
                Files.createDirectories(file.getParent());
                Files.write(file, nonces.entrySet().stream().map(e -> e.getKey() + " " + e.getValue()).toList(),
                        StandardCharsets.UTF_8);
            } catch (IOException e) {
                OpenComputers.log().warn("Failed saving the debug card whitelist.", e);
            }
        }

        private String newNonce() {
            byte[] bytes = new byte[16];
            random.nextBytes(bytes);
            return HexFormat.of().formatHex(bytes);
        }

        private static String key(String player) {
            return player.toLowerCase(Locale.ROOT);
        }

        public synchronized @Nullable String nonce(String player) {
            return nonces.get(key(player));
        }

        public synchronized boolean isWhitelisted(String player) {
            return nonces.containsKey(key(player));
        }

        public synchronized Set<String> players() {
            return new TreeSet<>(nonces.keySet());
        }

        public synchronized void add(String player) {
            if (!nonces.containsKey(key(player))) {
                nonces.put(key(player), newNonce());
                save();
            }
        }

        public synchronized void remove(String player) {
            if (nonces.remove(key(player)) != null) {
                save();
            }
        }

        public synchronized void invalidate(String player) {
            if (nonces.containsKey(key(player))) {
                nonces.put(key(player), newNonce());
                save();
            }
        }

        public synchronized @Nullable String check(@Nullable Context context) {
            if (context == null) {
                return "debug card is whitelisted, Shift+Click with it to bind card to yourself";
            }
            String nonce = nonces.get(key(context.player()));
            if (nonce == null) {
                return "you are not whitelisted to use debug card";
            }
            return nonce.equals(context.nonce()) ? null : "debug card is invalidated, please re-bind it to yourself";
        }
    }
}
