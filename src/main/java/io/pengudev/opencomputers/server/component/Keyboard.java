package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.util.Reach;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The {@code keyboard} component. Screens forward key presses of players using them to the keyboards next to them
 * ({@code keyboard.keyDown} and similar messages), which turn them into {@code key_down} and similar signals.
 */
public class Keyboard extends ManagedEnvironment implements io.pengudev.opencomputers.api.internal.Keyboard,
                      DeviceInfo {

    private final EnvironmentHost host;

    /** The keys each player is holding down, by key code, so they can be released when the player leaves. */
    private final Map<Player, Map<Integer, Character>> pressedKeys = new WeakHashMap<>();
    private @Nullable UsabilityChecker usableOverride;

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Input,
            DeviceAttribute.Description, "Keyboard",
            DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "Fancytyper MX-Stone");

    public Keyboard(EnvironmentHost host) {
        this.host = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("keyboard")
                .create());
    }

    @Override
    public void setUsableOverride(UsabilityChecker callback) {
        usableOverride = callback;
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    /**
     * Whether the player may type on this keyboard, through the screen that sent the input. Players are in range of a
     * keyboard attached to a screen block while they're in range of any part of that screen, so they can type
     * anywhere in front of a large multiblock screen, not only near the keyboard.
     */
    private boolean isUsableByPlayer(Player player, Node source) {
        if (usableOverride != null) {
            return usableOverride.isUsableByPlayer(this, player);
        }
        return Reach.canReach(player, BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition())) ||
                source.host() instanceof ScreenTextBuffer buffer && buffer.host() instanceof ScreenBlockEntity screen &&
                        Reach.canReach(player, screen.bounds());
    }

    /** Releases all keys the player is holding, e.g. when they close the screen. */
    public synchronized void releasePressedKeys(Player player) {
        Map<Integer, Character> keys = pressedKeys.remove(player);
        if (keys != null) {
            for (Map.Entry<Integer, Character> key : keys.entrySet()) {
                signal(player, "key_up", key.getValue(), key.getKey());
            }
        }
    }

    @Override
    public synchronized void onMessage(Message message) {
        super.onMessage(message);
        Object[] data = message.data();
        if (data.length < 2 || !(data[0] instanceof Player player)) {
            return;
        }
        switch (message.name()) {
            case "keyboard.keyDown" -> {
                if (data.length == 3 && data[1] instanceof Character character && data[2] instanceof Integer code &&
                        isUsableByPlayer(player, message.source())) {
                    pressedKeys.computeIfAbsent(player, p -> new HashMap<>()).put(code, character);
                    signal(player, "key_down", character, code);
                }
            }
            case "keyboard.keyUp" -> {
                if (data.length == 3 && data[1] instanceof Character character && data[2] instanceof Integer code) {
                    Map<Integer, Character> keys = pressedKeys.get(player);
                    if (keys != null && keys.remove(code) != null) {
                        signal(player, "key_up", character, code);
                    }
                }
            }
            case "keyboard.clipboard" -> {
                if (data[1] instanceof String value && isUsableByPlayer(player, message.source())) {
                    for (String line : linesWithSeparators(value)) {
                        signal(player, "clipboard", line);
                    }
                }
            }
            default -> {}
        }
    }

    /** Sends a signal to computers, which only accept it if the player may use them. */
    private void signal(Player player, String name, Object... args) {
        List<Object> values = new ArrayList<>();
        values.add(player);
        values.add(name);
        values.addAll(List.of(args));
        if (ConfigModules.get(ComputerConfig.class).inputUsername) {
            values.add(player.getName().getString());
        }
        if (node() != null) {
            node().sendToReachable("computer.checked_signal", values.toArray());
        }
    }

    private static List<String> linesWithSeparators(String value) {
        List<String> lines = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) == '\n') {
                lines.add(value.substring(start, i + 1));
                start = i + 1;
            }
        }
        if (start < value.length()) {
            lines.add(value.substring(start));
        }
        return lines;
    }
}
