package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Label;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.config.module.FileSystemConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;
import io.pengudev.opencomputers.server.fs.RamFileSystem;
import io.pengudev.opencomputers.server.fs.ReadOnlyLabel;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class FileSystemComponentTest {

    /** Stands in for a computer: a node in the network and the context callbacks are invoked with. */
    static final class Computer implements Environment, Context {

        final Node node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).create();
        double budgetUsed;
        double paused;

        @Override
        public Node node() {
            return node;
        }

        @Override
        public void onConnect(Node node) {}

        @Override
        public void onDisconnect(Node node) {}

        @Override
        public void onMessage(Message message) {}

        @Override
        public boolean canInteract(String player) {
            return true;
        }

        @Override
        public boolean isRunning() {
            return true;
        }

        @Override
        public boolean isPaused() {
            return false;
        }

        @Override
        public boolean start() {
            return false;
        }

        @Override
        public boolean pause(double seconds) {
            paused += seconds;
            return false;
        }

        @Override
        public boolean stop() {
            return false;
        }

        @Override
        public void consumeCallBudget(double callCost) {
            budgetUsed += callCost;
        }

        @Override
        public boolean signal(String name, Object... args) {
            return false;
        }
    }

    /** A writable label, like the one of a hard drive. */
    static final class MutableLabel implements Label {

        @Nullable
        String value;

        @Override
        public @Nullable String getLabel() {
            return value;
        }

        @Override
        public void setLabel(@Nullable String value) {
            this.value = value == null ? null : value.substring(0, Math.min(value.length(), 16));
        }

        @Override
        public void load(CompoundTag nbt) {
            value = nbt.contains("label") ? nbt.getString("label") : null;
        }

        @Override
        public void save(CompoundTag nbt) {
            if (value != null) nbt.putString("label", value);
        }
    }

    private FileSystem fileSystem;
    private FileSystemComponent drive;
    private Component component;
    private Computer computer;

    private FileSystemComponent createDrive(FileSystem fs, Label label) {
        FileSystemComponent drive = (FileSystemComponent) FileSystemAPIImpl.INSTANCE.asManagedEnvironment(fs, label,
                null, null, 1);
        return drive;
    }

    @BeforeEach
    void setUp() {
        ServerSideExtension.config(PowerConfig.class).ignorePower = true;
        fileSystem = new RamFileSystem(1 << 20);
        drive = createDrive(fileSystem, new MutableLabel());
        component = (Component) drive.node();
        computer = new Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        computer.node.connect(component);
    }

    private Object[] call(String method, Object... args) throws Exception {
        return call(computer, method, args);
    }

    private Object[] call(Computer caller, String method, Object... args) throws Exception {
        return component.invoke(method, caller, args);
    }

    private HandleValue open(String path, String mode) throws Exception {
        return (HandleValue) call("open", path, mode)[0];
    }

    private String readAll(HandleValue handle) throws Exception {
        StringBuilder result = new StringBuilder();
        Object[] chunk;
        while ((chunk = call("read", handle, 4))[0] != null) {
            result.append(new String((byte[]) chunk[0], StandardCharsets.UTF_8));
        }
        return result.toString();
    }

    @Test
    void exposesTheFilesystemComponent() {
        assertEquals("filesystem", component.name());
        assertEquals(Visibility.Neighbors, component.visibility());
        assertTrue(component.methods().containsAll(Set.of("open", "read", "write", "seek", "close", "list",
                "exists", "makeDirectory", "remove", "rename", "getLabel", "setLabel", "spaceTotal")));
    }

    @Test
    void writeAndReadThroughHandles() throws Exception {
        HandleValue out = open("/home/../file.txt", "w");
        assertEquals(true, call("write", out, "hello world")[0]);
        call("close", out);

        HandleValue in = open("file.txt", "r");
        assertEquals("hello world", readAll(in));
        assertEquals(6L, call("seek", in, "set", 6)[0]);
        assertEquals("world", readAll(in));
        assertEquals(1L, call("seek", in, "end", -10)[0]);
        call("close", in);

        assertTrue(computer.budgetUsed > 0, "reads, writes and seeks consume call budget");
    }

    @Test
    void handlesAcceptNumbersAndTables() throws Exception {
        HandleValue out = open("f", "w");

        call("write", out.handle(), "a");
        call("write", Map.of("handle", out.handle()), "b");
        call("close", out);

        assertEquals(2L, call("size", "f")[0]);
    }

    @Test
    void pathsCannotLeaveTheFileSystem() {
        assertThrows(java.io.FileNotFoundException.class, () -> call("open", "../outside", "w"));
        assertThrows(java.io.FileNotFoundException.class, () -> call("exists", "a/../../b"));
    }

    @Test
    void directoriesAreCreatedAndRemovedRecursively() throws Exception {
        assertEquals(true, call("makeDirectory", "/a/b/c")[0]);
        assertEquals(true, call("isDirectory", "a/b/c")[0]);
        assertEquals(false, call("makeDirectory", "a/b")[0], "already exists");
        HandleValue out = open("a/b/file", "w");
        call("close", out);

        assertArrayEquals(new String[] { "b/" }, (String[]) call("list", "a")[0]);
        assertEquals(true, call("remove", "a")[0]);
        assertEquals(false, call("exists", "a")[0]);
        assertNull(call("list", "missing"));
    }

    @Test
    void handlesBelongToTheComputerThatOpenedThem() throws Exception {
        HandleValue out = open("f", "w");
        Computer other = new Computer();
        computer.node.connect(other.node);

        IOException e = assertThrows(IOException.class, () -> call(other, "write", out, "x"));
        assertEquals("bad file descriptor", e.getMessage());
        assertThrows(IOException.class, () -> call(other, "close", out));
    }

    @Test
    void openHandlesAreLimitedPerComputer() throws Exception {
        ServerSideExtension.config(FileSystemConfig.class).maxHandles = 2;
        open("a", "w");
        open("b", "w");

        IOException e = assertThrows(IOException.class, () -> open("c", "w"));
        assertEquals("too many open handles", e.getMessage());
    }

    @Test
    void stoppingComputerClosesItsHandles() throws Exception {
        HandleValue out = open("f", "w");

        computer.node.sendToReachable("computer.stopped");

        assertNull(fileSystem.getHandle(out.handle()));
        assertThrows(IOException.class, () -> call("write", out, "x"));
    }

    @Test
    void disconnectingComputerClosesItsHandles() throws Exception {
        HandleValue out = open("f", "w");

        computer.node.disconnect(component);

        assertNull(fileSystem.getHandle(out.handle()));
    }

    @Test
    void readsAreLimitedToMaxReadBuffer() throws Exception {
        ServerSideExtension.config(FileSystemConfig.class).maxReadBuffer = 3;
        HandleValue out = open("f", "w");
        call("write", out, "123456");
        call("close", out);

        HandleValue in = open("f", "r");
        assertEquals(3, ((byte[]) call("read", in, 100)[0]).length);
    }

    @Test
    void readAndWriteCostEnergy() throws Exception {
        ServerSideExtension.config(PowerConfig.class).ignorePower = false;
        HandleValue out = open("f", "w");

        IOException e = assertThrows(IOException.class, () -> call("write", out, "x".repeat(1024)));
        assertEquals("not enough energy", e.getMessage());

        Computer battery = new Computer();
        Connector source = (Connector) NetworkAPIImpl.INSTANCE.newNode(battery, Visibility.Network)
                .withConnector(10).create();
        computer.node.connect(source);
        source.changeBuffer(10);

        assertEquals(true, call("write", out, "x".repeat(1024))[0]);
        assertEquals(10 - 0.25, source.globalBuffer(), 1e-9, "writing a kilobyte costs hddWriteCost");
    }

    @Test
    void labelsCanBeChangedUnlessReadOnly() throws Exception {
        assertEquals("a much too long ", call("setLabel", "a much too long label")[0], "returns the truncated label");
        assertEquals("a much too long ", call("getLabel")[0]);

        FileSystemComponent loot = createDrive(new RamFileSystem(1024), new ReadOnlyLabel("openos"));
        Component lootComponent = (Component) loot.node();
        computer.node.connect(lootComponent);
        assertEquals("openos", lootComponent.invoke("getLabel", computer)[0]);
        assertThrows(IllegalArgumentException.class, () -> lootComponent.invoke("setLabel", computer, "x"));
    }

    @Test
    void spaceTotalIsInfiniteForUnlimitedFileSystems() throws Exception {
        assertEquals(1L << 20, call("spaceTotal")[0]);
        assertEquals(false, call("isReadOnly")[0]);
    }

    @Test
    void stateSurvivesSavingAndLoading() throws Exception {
        call("setLabel", "my drive");
        HandleValue out = open("f", "w");
        call("write", out, "abc");
        CompoundTag nbt = new CompoundTag();
        drive.save(nbt);

        RamFileSystem restoredFs = new RamFileSystem(1 << 20);
        MutableLabel restoredLabel = new MutableLabel();
        FileSystemComponent restored = createDrive(restoredFs, restoredLabel);
        restored.load(nbt);
        Component restoredComponent = (Component) restored.node();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(restoredComponent);
        // The computer reconnects with the same address, so it still owns its handle.
        Computer sameComputer = new Computer();
        CompoundTag computerNbt = new CompoundTag();
        computer.node.save(computerNbt);
        sameComputer.node.load(computerNbt);
        restoredComponent.connect(sameComputer.node);

        assertEquals("my drive", restoredLabel.getLabel());
        assertEquals(component.address(), restoredComponent.address());
        restoredComponent.invoke("write", sameComputer, out, "def");
        restoredComponent.invoke("close", sameComputer, out);
        assertEquals(6L, restoredComponent.invoke("size", sameComputer, "f")[0]);
    }

    @Test
    void handleValuesSurviveSavingAndLoading() {
        HandleValue value = new HandleValue("some-address", 42);
        CompoundTag nbt = new CompoundTag();
        value.save(nbt);

        HandleValue loaded = new HandleValue();
        loaded.load(nbt);

        assertEquals("some-address", loaded.owner());
        assertEquals(42, loaded.handle());
    }

    @Test
    void disposingHandleValueClosesFile() throws Exception {
        HandleValue out = open("f", "w");

        out.dispose(computer);

        assertNull(fileSystem.getHandle(out.handle()));
    }

    @Test
    void cleanNormalizesPaths() throws Exception {
        assertEquals("", FileSystemComponent.clean("/"));
        assertEquals("", FileSystemComponent.clean("."));
        assertEquals("a/c", FileSystemComponent.clean("/a/./b/../c/"));
        assertThrows(java.io.FileNotFoundException.class, () -> FileSystemComponent.clean(".."));
    }
}
