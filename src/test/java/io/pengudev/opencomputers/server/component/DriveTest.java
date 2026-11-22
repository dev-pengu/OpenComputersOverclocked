package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.config.module.FileSystemConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class DriveTest {

    private static final int CAPACITY = 64 * 1024;

    @TempDir
    Path saveFolder;

    /** Saves its contents to the temporary folder instead of the world. */
    final class TestDrive extends Drive {

        TestDrive(boolean locked) {
            super(CAPACITY, 2, new FileSystemComponentTest.MutableLabel(), null, null, 2, locked);
        }

        @Override
        protected @Nullable Path dataFile() {
            return node().address() == null ? null : saveFolder.resolve(node().address() + ".bin");
        }
    }

    private FileSystemComponentTest.Computer computer;

    @BeforeEach
    void setUp() {
        ServerSideExtension.config(PowerConfig.class).ignorePower = true;
        computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
    }

    private Component connect(Drive drive) {
        computer.node.connect(drive.node());
        return (Component) drive.node();
    }

    private Object[] call(Component component, String method, Object... args) throws Exception {
        return component.invoke(method, computer, args);
    }

    private static byte[] sector(int value) {
        byte[] data = new byte[Drive.SECTOR_SIZE];
        Arrays.fill(data, (byte) value);
        return data;
    }

    @Test
    void reportsItsGeometry() throws Exception {
        Component drive = connect(new TestDrive(false));

        assertEquals("drive", drive.name());
        assertEquals(CAPACITY, call(drive, "getCapacity")[0]);
        assertEquals(512, call(drive, "getSectorSize")[0]);
        assertEquals(2, call(drive, "getPlatterCount")[0]);
    }

    @Test
    void sectorsAndBytesAreOneBased() throws Exception {
        Component drive = connect(new TestDrive(false));

        call(drive, "writeSector", 2, sector(7));
        assertArrayEquals(sector(7), (byte[]) call(drive, "readSector", 2)[0]);
        assertArrayEquals(sector(0), (byte[]) call(drive, "readSector", 1)[0]);
        assertEquals((byte) 7, call(drive, "readByte", 513)[0], "byte 513 is the first of sector 2");
        assertEquals((byte) 0, call(drive, "readByte", 512)[0]);

        call(drive, "writeByte", 1, -1);
        assertEquals((byte) -1, call(drive, "readByte", 1)[0]);
    }

    @Test
    void shortSectorWritesOnlyReplaceTheirBytes() throws Exception {
        Component drive = connect(new TestDrive(false));
        call(drive, "writeSector", 1, sector(1));

        call(drive, "writeSector", 1, new byte[] { 9, 9 });

        byte[] expected = sector(1);
        expected[0] = expected[1] = 9;
        assertArrayEquals(expected, (byte[]) call(drive, "readSector", 1)[0]);
    }

    @Test
    void rejectsOffsetsOutsideTheDrive() {
        Component drive = connect(new TestDrive(false));
        int sectors = CAPACITY / Drive.SECTOR_SIZE;

        assertThrows(IllegalArgumentException.class, () -> call(drive, "readSector", 0));
        assertThrows(IllegalArgumentException.class, () -> call(drive, "readSector", sectors + 1));
        assertThrows(IllegalArgumentException.class, () -> call(drive, "readByte", 0));
        assertThrows(IllegalArgumentException.class, () -> call(drive, "readByte", -600),
                "negative offsets must not round to the first sector");
        assertThrows(IllegalArgumentException.class, () -> call(drive, "readByte", CAPACITY + 1));
    }

    @Test
    void lockedDrivesAreReadOnly() {
        Component drive = connect(new TestDrive(true));

        assertThrows(Exception.class, () -> call(drive, "writeSector", 1, sector(1)));
        assertThrows(Exception.class, () -> call(drive, "writeByte", 1, 1));
        assertThrows(Exception.class, () -> call(drive, "setLabel", "label"));
    }

    @Test
    void farHeadMovementsPauseTheComputer() throws Exception {
        ServerSideExtension.config(FileSystemConfig.class).sectorSeekThreshold = 8;
        ServerSideExtension.config(FileSystemConfig.class).sectorSeekTime = 0.5;
        Component drive = connect(new TestDrive(false));

        call(drive, "readSector", 5);
        assertEquals(0, computer.paused, "short seeks are free");
        call(drive, "readSector", 60);
        assertEquals(0.5, computer.paused, 1e-9);
        // With two platters, sector 64 + 60 is under the same head position as sector 60.
        call(drive, "readSector", 124);
        assertEquals(0.5, computer.paused, 1e-9);
    }

    @Test
    void contentsAreSavedToASeparateFile() throws Exception {
        TestDrive drive = new TestDrive(false);
        Component component = connect(drive);
        call(component, "writeSector", 3, sector(42));
        call(component, "setLabel", "disk");
        CompoundTag nbt = new CompoundTag();
        drive.save(nbt);
        Path file = drive.dataFile();
        assertNotNull(file);

        TestDrive loaded = new TestDrive(false);
        loaded.load(nbt);

        assertTrue(Files.exists(file), "contents are written outside of the NBT");
        assertTrue(nbt.toString().length() < 1024, "the contents aren't in the NBT");
        Component loadedComponent = connect(loaded);
        assertArrayEquals(sector(42), (byte[]) call(loadedComponent, "readSector", 3)[0]);
        assertEquals("disk", call(loadedComponent, "getLabel")[0]);
    }
}
