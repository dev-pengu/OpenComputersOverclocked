package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.OpenComputers;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The Data Pad's bookmarks: guide entries and API pages, by target, in the order they were added. Kept in a file in
 * the game directory, so they last across games and worlds.
 */
final class DataPadBookmarks {

    private static final Path FILE = OpenComputers.getGameDir().resolve("open_computers_rebooted")
            .resolve("data_pad_bookmarks.txt");

    private static List<String> targets;

    private DataPadBookmarks() {}

    static List<String> all() {
        if (targets == null) {
            targets = new ArrayList<>();
            try {
                if (Files.exists(FILE)) {
                    Files.readAllLines(FILE, StandardCharsets.UTF_8).stream().map(String::trim)
                            .filter(line -> !line.isEmpty() && !targets.contains(line)).forEach(targets::add);
                }
            } catch (IOException e) {
                OpenComputers.log().warn("Couldn't read the Data Pad's bookmarks", e);
            }
        }
        return targets;
    }

    static boolean has(String target) {
        return all().contains(target);
    }

    /** Adds the target, or removes it if it's there; returns whether it's bookmarked now. */
    static boolean toggle(String target) {
        boolean added = !all().remove(target);
        if (added) {
            targets.add(target);
        }
        save();
        return added;
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.write(FILE, targets, StandardCharsets.UTF_8);
        } catch (IOException e) {
            OpenComputers.log().warn("Couldn't save the Data Pad's bookmarks", e);
        }
    }
}
