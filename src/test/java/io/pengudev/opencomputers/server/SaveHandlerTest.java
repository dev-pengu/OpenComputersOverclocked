package io.pengudev.opencomputers.server;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SaveHandlerTest {

    @TempDir
    Path root;

    private SaveHandler handler() {
        return new SaveHandler(() -> root);
    }

    private static SaveHandler.Location location(String dimension, int x, int z) {
        return new SaveHandler.Location(new ResourceLocation(dimension), new ChunkPos(x, z));
    }

    private static CompoundTag data(String value) {
        CompoundTag tag = new CompoundTag();
        tag.putString("value", value);
        return tag;
    }

    @Test
    void savedDataCanBeLoadedThroughOwnerNbt() {
        SaveHandler handler = handler();
        CompoundTag owner = new CompoundTag();

        handler.scheduleSave(location("minecraft:overworld", 3, -2), owner, "abc_tmp", data("hello"));
        handler.awaitPendingSaves();

        assertEquals("minecraft:overworld", owner.getString("dimension"));
        assertEquals(3, owner.getInt("chunkX"));
        assertEquals(-2, owner.getInt("chunkZ"));
        assertEquals("hello", handler().load(owner, "abc_tmp").getString("value"), "a fresh handler reads the file");
    }

    @Test
    void filesUseSafeFolderNames() {
        SaveHandler handler = handler();

        handler.scheduleSave(location("somemod:sub/dimension", 1, 2), new CompoundTag(), "x", data("y"));
        handler.awaitPendingSaves();

        assertTrue(Files.exists(root.resolve("somemod").resolve("sub_dimension").resolve("1.2").resolve("x")));
    }

    @Test
    void loadWaitsForPendingWrite() {
        SaveHandler handler = handler();
        CompoundTag owner = new CompoundTag();
        handler.scheduleSave(location("minecraft:overworld", 0, 0), owner, "f", data("first"));

        handler.scheduleSave(location("minecraft:overworld", 0, 0), owner, "f", data("second"));

        assertEquals("second", handler.load(owner, "f").getString("value"));
    }

    @Test
    void writesLeaveNoTemporaryFiles() throws IOException {
        SaveHandler handler = handler();
        for (int i = 0; i < 5; i++) {
            handler.scheduleSave(location("minecraft:overworld", 0, 0), new CompoundTag(), "f", data("v" + i));
        }
        handler.awaitPendingSaves();

        try (Stream<Path> files = Files.walk(root)) {
            assertTrue(files.noneMatch(file -> file.toString().endsWith(".tmp")));
        }
    }

    @Test
    void missingOrUnknownDataLoadsEmpty() {
        SaveHandler handler = handler();
        CompoundTag owner = new CompoundTag();

        assertTrue(handler.load(owner, "f").isEmpty(), "owner never saved");

        owner.putString("dimension", "minecraft:overworld");
        assertTrue(handler.load(owner, "f").isEmpty(), "no file");
    }

    @Test
    void corruptedDataLoadsEmpty() throws IOException {
        SaveHandler handler = handler();
        CompoundTag owner = new CompoundTag();
        handler.scheduleSave(location("minecraft:overworld", 0, 0), owner, "f", data("x"));
        handler.awaitPendingSaves();
        Path file = root.resolve("minecraft").resolve("overworld").resolve("0.0").resolve("f");
        Files.write(file, new byte[] { 1, 2, 3 });

        assertTrue(handler.load(owner, "f").isEmpty());
    }

    @Test
    void noWorldMeansNoSave() {
        SaveHandler handler = new SaveHandler(() -> null);
        CompoundTag owner = new CompoundTag();

        assertDoesNotThrow(() -> handler.scheduleSave(location("minecraft:overworld", 0, 0), owner, "f", data("x")));
        assertTrue(handler.load(owner, "f").isEmpty());
    }

    @Test
    void unsafeNamesAreRejected() {
        SaveHandler handler = handler();

        assertThrows(IllegalArgumentException.class,
                () -> handler.scheduleSave(location("minecraft:overworld", 0, 0), new CompoundTag(), "../escape",
                        data("x")));
        assertThrows(IllegalArgumentException.class, () -> handler.load(new CompoundTag(), "a/b"));
    }

    @Test
    void chunkSaveDeletesFilesNoOwnerWrote() {
        SaveHandler handler = handler();
        SaveHandler.Location here = location("minecraft:overworld", 0, 0);
        handler.scheduleSave(here, new CompoundTag(), "kept", data("1"));
        handler.scheduleSave(here, new CompoundTag(), "orphan", data("2"));
        handler.chunkSaved(here);
        handler.awaitPendingSaves();
        Path folder = root.resolve("minecraft").resolve("overworld").resolve("0.0");
        assertTrue(Files.exists(folder.resolve("orphan")), "written during the first save");

        // Next save: the owner of "orphan" is gone, so only "kept" is written.
        handler.scheduleSave(here, new CompoundTag(), "kept", data("1"));
        handler.chunkSaved(here);
        handler.awaitPendingSaves();

        assertTrue(Files.exists(folder.resolve("kept")));
        assertFalse(Files.exists(folder.resolve("orphan")));
    }

    @Test
    void filesTheSavedChunkRefersToSurvive() {
        SaveHandler handler = handler();
        SaveHandler.Location here = location("minecraft:overworld", 0, 0);
        CompoundTag owner = new CompoundTag();
        handler.scheduleSave(here, owner, "server_kernel", data("state"));
        handler.chunkSaved(here, SaveHandler.referencedNames(owner));

        // Like a rack whose servers don't exist yet: it saves their old NBT without rewriting their files.
        handler.chunkSaved(here, SaveHandler.referencedNames(owner));
        handler.awaitPendingSaves();

        assertEquals("state", handler.load(owner, "server_kernel").getString("value"));
    }

    @Test
    void referencedNamesAreFoundAtAnyDepth() {
        SaveHandler handler = handler();
        SaveHandler.Location here = location("minecraft:overworld", 0, 0);
        CompoundTag machine = new CompoundTag();
        handler.scheduleSave(here, machine, "a_kernel", data("1"));
        handler.scheduleSave(here, machine, "a_tmp", data("2"));
        handler.scheduleSave(here, machine, "a_tmp", data("3"));
        CompoundTag item = new CompoundTag();
        item.put("tag", new CompoundTag());
        item.getCompound("tag").put("machine", machine);
        net.minecraft.nbt.ListTag items = new net.minecraft.nbt.ListTag();
        items.add(item);
        CompoundTag blockEntity = new CompoundTag();
        blockEntity.put("Items", items);
        net.minecraft.nbt.ListTag blockEntities = new net.minecraft.nbt.ListTag();
        blockEntities.add(blockEntity);
        handler.awaitPendingSaves();

        assertEquals(java.util.Set.of("a_kernel", "a_tmp"), SaveHandler.referencedNames(blockEntities));
    }

    @Test
    void retainedFilesSurviveChunkSave() {
        SaveHandler handler = handler();
        SaveHandler.Location here = location("minecraft:overworld", 0, 0);
        handler.scheduleSave(here, new CompoundTag(), "busy", data("1"));
        handler.chunkSaved(here);

        handler.retain(here, "busy");
        handler.chunkSaved(here);
        handler.awaitPendingSaves();

        assertTrue(Files.exists(root.resolve("minecraft").resolve("overworld").resolve("0.0").resolve("busy")));
    }

    @Test
    void chunkWithoutOwnersLosesItsFolder() {
        SaveHandler handler = handler();
        SaveHandler.Location here = location("minecraft:overworld", 4, 4);
        handler.scheduleSave(here, new CompoundTag(), "f", data("1"));
        handler.chunkSaved(here);

        handler.chunkSaved(here);
        handler.awaitPendingSaves();

        assertFalse(Files.exists(root.resolve("minecraft").resolve("overworld").resolve("4.4")));
    }

    @Test
    void chunkSaveOnlyAffectsItsOwnFolder() {
        SaveHandler handler = handler();
        handler.scheduleSave(location("minecraft:overworld", 1, 1), new CompoundTag(), "other", data("1"));
        handler.scheduleSave(location("minecraft:the_nether", 0, 0), new CompoundTag(), "nether", data("1"));
        handler.awaitPendingSaves();

        handler.chunkSaved(location("minecraft:overworld", 0, 0));
        handler.awaitPendingSaves();

        assertTrue(Files.exists(root.resolve("minecraft").resolve("overworld").resolve("1.1").resolve("other")));
        assertTrue(Files.exists(root.resolve("minecraft").resolve("the_nether").resolve("0.0").resolve("nether")));
    }

    @Test
    void emptyFileSystemFoldersAreRemovedAfterGracePeriod() throws IOException {
        long now = System.currentTimeMillis();
        long old = now - SaveHandler.EMPTY_FOLDER_GRACE_MILLIS - 1000;
        Path emptyOld = createFolder("11111111-1111-1111-1111-111111111111", old);
        Path emptyRecent = createFolder("22222222-2222-2222-2222-222222222222", now);
        Path fullOld = createFolder("33333333-3333-3333-3333-333333333333", old);
        Files.writeString(fullOld.resolve("file"), "x");
        Files.setLastModifiedTime(fullOld, java.nio.file.attribute.FileTime.fromMillis(old));
        Path notAFileSystem = createFolder("state", old);

        SaveHandler.cleanEmptyFileSystemFolders(root, now);

        assertFalse(Files.exists(emptyOld));
        assertTrue(Files.exists(emptyRecent), "may be in use");
        assertTrue(Files.exists(fullOld));
        assertTrue(Files.exists(notAFileSystem), "only folders named like addresses are file systems");
    }

    private Path createFolder(String name, long modified) throws IOException {
        Path folder = Files.createDirectories(root.resolve(name));
        Files.setLastModifiedTime(folder, java.nio.file.attribute.FileTime.fromMillis(modified));
        return folder;
    }
}
