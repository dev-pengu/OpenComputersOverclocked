package io.pengudev.opencomputers.integration.computercraft;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Mode;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.machine.LimitReachedException;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.WirelessEndpoint;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RedstoneIOBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RelayBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.server.network.WirelessNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.filesystem.Mount;
import dan200.computercraft.api.filesystem.WritableMount;
import dan200.computercraft.api.lua.ObjectArguments;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.WorkMonitor;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * The CC: Tweaked integration against the real mod, mainly to catch changes in the CC internals it uses
 * ({@link CCInternals}): peripherals through the adapter driver, CC mounts as file systems, relays as modems.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ComputerCraftGameTests {

    private ComputerCraftGameTests() {}

    /** A computer's context that isn't on the peripheral's network, as for a call from an unknown computer. */
    private static final Context NO_NETWORK = new Context() {

        @Override
        public Node node() {
            return null;
        }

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
            return false;
        }

        @Override
        public boolean stop() {
            return false;
        }

        @Override
        public void consumeCallBudget(double callCost) {}

        @Override
        public boolean signal(String name, Object... args) {
            return true;
        }
    };

    @GameTest(template = "empty")
    public static void peripheralThroughAdapterDriver(GameTestHelper helper) throws Exception {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, ForgeRegistries.BLOCKS.getValue(new ResourceLocation("computercraft",
                "disk_drive")));
        BlockPos pos = helper.absolutePos(relative);
        helper.assertTrue(DriverPeripheral.INSTANCE.worksWith(helper.getLevel(), pos, Direction.UP),
                "disk drive isn't a peripheral");
        ManagedEnvironment environment = DriverPeripheral.INSTANCE.createEnvironment(helper.getLevel(), pos,
                Direction.UP);
        PeripheralEnvironment peripheral = (PeripheralEnvironment) environment;
        helper.assertTrue("drive".equals(peripheral.preferredName()), "type " + peripheral.preferredName());
        helper.assertTrue(Arrays.asList(peripheral.methods()).contains("isDiskPresent"),
                "methods " + Arrays.toString(peripheral.methods()));

        Object[] present = peripheral.invoke("isDiskPresent", NO_NETWORK, new ArgumentsImpl(new Object[0]));
        helper.assertTrue(Boolean.FALSE.equals(present[0]), "isDiskPresent " + Arrays.toString(present));

        // A main thread method, called on the computer's thread, makes OC retry it on the server thread.
        CompletableFuture<Throwable> offThread = CompletableFuture.supplyAsync(() -> {
            try {
                peripheral.invoke("setDiskLabel", NO_NETWORK, new ArgumentsImpl(new Object[] { "x".getBytes() }));
                return null;
            } catch (Throwable t) {
                return t;
            }
        });
        Throwable thrown = offThread.get(5, TimeUnit.SECONDS);
        helper.assertTrue(thrown instanceof LimitReachedException, "off the server thread: " + thrown);
        // On the server thread it runs (and fails: there's no disk).
        try {
            peripheral.invoke("setDiskLabel", NO_NETWORK, new ArgumentsImpl(new Object[] { "x".getBytes() }));
        } catch (IllegalArgumentException expected) {
            // CC's LuaException, as a Lua error.
        }
        helper.succeed();
    }

    /** CC's sides, all of them, so the relay's rotation doesn't matter. */
    private static final String[] CC_SIDES = { "top", "bottom", "left", "right", "front", "back" };

    @GameTest(template = "empty")
    public static void bundledRedstoneWithRelay(GameTestHelper helper) throws Exception {
        BlockPos io = new BlockPos(1, 1, 1);
        BlockPos relay = new BlockPos(2, 1, 1);
        helper.setBlock(io, OCBlocks.REDSTONE_IO.get());
        helper.setBlock(relay, ForgeRegistries.BLOCKS.getValue(new ResourceLocation("computercraft",
                "redstone_relay")));
        RedstoneIOBlockEntity block = (RedstoneIOBlockEntity) helper.getBlockEntity(io);
        PeripheralEnvironment peripheral = (PeripheralEnvironment) DriverPeripheral.INSTANCE.createEnvironment(
                helper.getLevel(), helper.absolutePos(relay), Direction.WEST);
        int red = 14;

        // OC to CC: the I/O block's red output is on for CC.
        int[] values = new int[16];
        java.util.Arrays.fill(values, -1);
        values[red] = 15;
        block.setBundledOutput(Direction.EAST, values);

        helper.startSequence()
                .thenWaitUntil(() -> {
                    int input = 0;
                    for (String side : CC_SIDES) {
                        input |= ((Number) invoke(peripheral, "getBundledInput", side)[0]).intValue();
                    }
                    helper.assertTrue(input == 1 << red, "relay reads " + input);
                })
                // CC to OC: the relay's red output reads as 15.
                .thenExecute(() -> {
                    for (String side : CC_SIDES) {
                        invoke(peripheral, "setBundledOutput", side, 1 << red);
                    }
                })
                .thenWaitUntil(() -> {
                    int input = block.getBundledInput(Direction.EAST, red);
                    helper.assertTrue(input == 15, "I/O block reads " + input);
                    helper.assertTrue(block.getBundledInput(Direction.EAST, 0) == 0, "white is off");
                })
                .thenSucceed();
    }

    private static Object[] invoke(PeripheralEnvironment peripheral, String method, Object... args) {
        Object[] converted = Arrays.stream(args)
                .map(arg -> arg instanceof String string ? string.getBytes(StandardCharsets.UTF_8) : arg)
                .toArray();
        try {
            return peripheral.invoke(method, NO_NETWORK, new ArgumentsImpl(converted));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @GameTest(template = "empty")
    public static void mountAsFileSystem(GameTestHelper helper) throws Exception {
        WritableMount mount = ComputerCraftAPI.createSaveDirMount(helper.getLevel().getServer(),
                "oc_gametest/" + System.nanoTime(), 64 * 1024);
        FileSystem fileSystem = FileSystemAPIImpl.INSTANCE.fromComputerCraft(mount);
        helper.assertTrue(fileSystem != null && !fileSystem.isReadOnly(), "not writable: " + fileSystem);

        helper.assertTrue(fileSystem.makeDirectory("dir"), "makeDirectory");
        int handle = fileSystem.open("dir/file.txt", Mode.Write);
        fileSystem.getHandle(handle).write("hello".getBytes(StandardCharsets.UTF_8));
        fileSystem.getHandle(handle).close();

        helper.assertTrue(Arrays.asList(fileSystem.list("/")).contains("dir/"), "list " +
                Arrays.toString(fileSystem.list("/")));
        helper.assertTrue(fileSystem.size("dir/file.txt") == 5, "size " + fileSystem.size("dir/file.txt"));
        int read = fileSystem.open("/dir/file.txt", Mode.Read);
        byte[] buffer = new byte[16];
        int count = fileSystem.getHandle(read).read(buffer);
        fileSystem.getHandle(read).close();
        helper.assertTrue(new String(buffer, 0, count, StandardCharsets.UTF_8).equals("hello"), "read back");

        helper.assertTrue(!fileSystem.delete("dir"), "deleted a non-empty directory");
        helper.assertTrue(fileSystem.delete("dir/file.txt") && fileSystem.delete("dir"), "delete");
        helper.assertTrue(!fileSystem.exists("dir"), "still exists");
        helper.succeed();
    }

    /** CC's disks go in OC's disk drives, with their files as a file system. */
    @GameTest(template = "empty")
    public static void diskInDiskDrive(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, OCBlocks.DISK_DRIVE.get());
        DiskDriveBlockEntity drive = (DiskDriveBlockEntity) helper.getLevel()
                .getBlockEntity(helper.absolutePos(relative));
        ItemStack disk = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("computercraft", "disk")));
        ItemStack record = new ItemStack(Items.MUSIC_DISC_13);
        helper.assertTrue(drive.canPlaceItem(0, disk), "CC disk not accepted");
        helper.assertTrue(!drive.canPlaceItem(0, record), "record accepted");
        drive.setItem(0, disk);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(drive.component(0) != null, "no file system for the CC disk");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void relayIsModem(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, OCBlocks.RELAY.get());
        RelayBlockEntity relay = (RelayBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relative));
        RelayPeripheral modem = new RelayPeripheral(relay);
        FakeComputer computer = new FakeComputer();
        modem.attach(computer);
        List<String> methods = Arrays.asList(modem.getMethodNames());
        try {
            modem.callMethod(computer, null, methods.indexOf("open"), new ObjectArguments(5.0));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        // Not listening on 6.
        relay.send(NetworkAPIImpl.INSTANCE.newPacket("someone", null, 6, new Object[] { 1.0, "no".getBytes() }));
        relay.send(NetworkAPIImpl.INSTANCE.newPacket("someone", null, 5,
                new Object[] { 7.0, "hi".getBytes(StandardCharsets.ISO_8859_1) }));
        helper.assertTrue(computer.events.size() == 1, "events " + computer.events);
        Object[] event = computer.events.get(0);
        helper.assertTrue(event[0].equals("modem_message") && Integer.valueOf(5).equals(event[2]) &&
                Integer.valueOf(7).equals(event[3]) && "hi".equals(event[4]), "event " + Arrays.toString(event));
        modem.detach(computer);
        helper.succeed();
    }

    /** What a CC computer transmits through a relay with a wireless card goes out wirelessly too. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void relaySendsCCMessagesWirelessly(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, OCBlocks.RELAY.get());
        BlockPos pos = helper.absolutePos(relative);
        RelayBlockEntity relay = (RelayBlockEntity) helper.getLevel().getBlockEntity(pos);
        relay.setItem(RelayBlockEntity.CARD_SLOT, new ItemStack(OCItems.WIRELESS_NETWORK_CARD_1.get()));
        List<Packet> received = new ArrayList<>();
        WirelessEndpoint receiver = new WirelessEndpoint() {

            @Override
            public int x() {
                return pos.getX() + 8;
            }

            @Override
            public int y() {
                return pos.getY();
            }

            @Override
            public int z() {
                return pos.getZ();
            }

            @Override
            public Level level() {
                return helper.getLevel();
            }

            @Override
            public void receivePacket(Packet packet, WirelessEndpoint sender) {
                received.add(packet);
            }
        };
        WirelessNetwork.add(receiver);
        helper.runAfterDelay(2, () -> {
            for (Direction side : Direction.values()) {
                if (relay.sidedNode(side) instanceof Connector connector) {
                    connector.changeBuffer(10000);
                }
            }
            relay.send(NetworkAPIImpl.INSTANCE.newPacket("cc1_top", null, 123, new Object[] { 5.0, "hi".getBytes() }));
        });
        helper.runAfterDelay(20, () -> {
            WirelessNetwork.remove(receiver);
            helper.assertTrue(!received.isEmpty(), "nothing received; strength " + relay.strength() + ", wireless " +
                    relay.isWirelessEnabled());
            helper.succeed();
        });
    }

    private static final class FakeComputer implements IComputerAccess {

        final List<Object[]> events = new ArrayList<>();

        @Override
        public String mount(String desiredLocation, Mount mount, String driveName) {
            return null;
        }

        @Override
        public String mountWritable(String desiredLocation, WritableMount mount, String driveName) {
            return null;
        }

        @Override
        public void unmount(String location) {}

        @Override
        public int getID() {
            return 1;
        }

        @Override
        public void queueEvent(String event, Object... arguments) {
            Object[] all = new Object[arguments.length + 1];
            all[0] = event;
            System.arraycopy(arguments, 0, all, 1, arguments.length);
            events.add(all);
        }

        @Override
        public String getAttachmentName() {
            return "top";
        }

        @Override
        public Map<String, IPeripheral> getAvailablePeripherals() {
            return Map.of();
        }

        @Override
        public IPeripheral getAvailablePeripheral(String name) {
            return null;
        }

        @Override
        public WorkMonitor getMainThreadMonitor() {
            return null;
        }
    }
}
