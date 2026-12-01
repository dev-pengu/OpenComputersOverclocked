package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.integration.extendedae.DriverFilterBus;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.IPartItem;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The AE2 (and ExtendedAE) drivers against the real mods, mainly to catch API changes: a small network of a
 * creative energy cell, a drive with a cell, an interface and a pattern provider.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AppEngGameTests {

    private AppEngGameTests() {}

    /** A computer's context; pausing (for the redstone delay) does nothing. */
    private static final Context CONTEXT = new Context() {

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

    private static boolean cpuBusy(GameTestHelper helper, BlockPos pos) {
        return AEUtil.grid(helper.getLevel(), helper.absolutePos(pos)).getCraftingService().getCpus().stream()
                .anyMatch(appeng.api.networking.crafting.ICraftingCPU::isBusy);
    }

    private static Map<?, ?> table(Object value) {
        return (Map<?, ?>) value;
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void networkThroughInterfaceAndPatternProvider(GameTestHelper helper) {
        BlockPos cell = new BlockPos(0, 1, 0);
        BlockPos drive = new BlockPos(1, 1, 0);
        BlockPos iface = new BlockPos(2, 1, 0);
        BlockPos provider = new BlockPos(1, 1, 1);
        helper.setBlock(cell, AEBlocks.CREATIVE_ENERGY_CELL.block());
        helper.setBlock(drive, AEBlocks.DRIVE.block());
        helper.setBlock(iface, AEBlocks.INTERFACE.block());
        helper.setBlock(provider, AEBlocks.PATTERN_PROVIDER.block());
        helper.setBlock(new BlockPos(0, 1, 1), AEBlocks.CRAFTING_STORAGE_1K.block());
        ItemStack storageCell = AEItems.ITEM_CELL_1K.stack();
        ((DriveBlockEntity) helper.getBlockEntity(drive)).getInternalInventory().setItemDirect(0, storageCell);

        // A pattern making a diamond out of dirt, of which there's none.
        ItemStack pattern = PatternDetailsHelper.encodeProcessingPattern(
                new GenericStack[] { new GenericStack(AEItemKey.of(Items.DIRT), 4) },
                new GenericStack[] { new GenericStack(AEItemKey.of(Items.DIAMOND), 1) });
        ((PatternProviderBlockEntity) helper.getBlockEntity(provider)).getLogic().getPatternInv()
                .setItemDirect(0, pattern);
        ((InterfaceBlockEntity) helper.getBlockEntity(iface)).getConfig()
                .setStack(0, new GenericStack(AEItemKey.of(Items.DIAMOND), 5));

        DriverBlockInterface.Environment network = new DriverBlockInterface.Environment(helper.getLevel(),
                helper.absolutePos(iface));
        DriverBlockPatternProvider.Environment patterns = new DriverBlockPatternProvider.Environment(
                helper.getLevel(), helper.absolutePos(provider));
        AtomicReference<CraftingStatus> status = new AtomicReference<>();
        AtomicReference<CraftingStatus> reloadedStatus = new AtomicReference<>();

        helper.startSequence()
                .thenWaitUntil(() -> {
                    // Until the network is up and the drive's cell takes things.
                    appeng.api.networking.IGrid grid;
                    try {
                        grid = AEUtil.grid(helper.getLevel(), helper.absolutePos(iface));
                    } catch (IllegalStateException e) {
                        throw new net.minecraft.gametest.framework.GameTestAssertException("network isn't up");
                    }
                    long inserted = grid.getStorageService().getInventory().insert(AEItemKey.of(Items.DIAMOND), 42,
                            Actionable.MODULATE, IActionSource.empty());
                    helper.assertTrue(inserted == 42, "inserted " + inserted);
                })
                .thenExecute(() -> {
                    List<?> items = (List<?>) network.getItemsInNetwork(CONTEXT, new ArgumentsImpl(new Object[0]))[0];
                    helper.assertTrue(items.size() == 1, "items " + items);
                    Map<?, ?> diamonds = table(items.get(0));
                    helper.assertTrue("minecraft:diamond".equals(diamonds.get("name")) &&
                            Long.valueOf(42).equals(diamonds.get("size")) &&
                            Boolean.TRUE.equals(diamonds.get("isCraftable")),
                            "diamonds " + diamonds);
                    List<?> filtered = (List<?>) network.getItemsInNetwork(CONTEXT,
                            new ArgumentsImpl(new Object[] { Map.of("name", "minecraft:dirt") }))[0];
                    helper.assertTrue(filtered.isEmpty(), "dirt " + filtered);
                    helper.assertTrue(((Number) network.getStoredPower(CONTEXT, new ArgumentsImpl(new Object[0]))[0])
                            .doubleValue() > 0, "no power");

                    Map<?, ?> config = table(network.getInterfaceConfiguration(CONTEXT,
                            new ArgumentsImpl(new Object[] { 1 }))[0]);
                    helper.assertTrue("minecraft:diamond".equals(config.get("name")) &&
                            Long.valueOf(5).equals(config.get("size")), "config " + config);

                    Map<?, ?> cellInfo = new ConverterCellInventory().convert(storageCell);
                    helper.assertTrue(cellInfo != null && Long.valueOf(42).equals(cellInfo.get("storedItemCount")),
                            "cell " + cellInfo);

                    Map<?, ?> slots = table(patterns.getPatterns(CONTEXT, new ArgumentsImpl(new Object[0]))[0]);
                    Map<?, ?> first = table(slots.get(1));
                    Map<?, ?> input = table(((List<?>) first.get("inputs")).get(0));
                    helper.assertTrue("minecraft:dirt".equals(input.get("name")) &&
                            Long.valueOf(4).equals(input.get("size")), "pattern " + slots);

                    List<?> craftables = (List<?>) network.getCraftables(CONTEXT, new ArgumentsImpl(new Object[0]))[0];
                    helper.assertTrue(craftables.size() == 1, "craftables " + craftables);
                    Craftable craftable = (Craftable) craftables.get(0);
                    status.set((CraftingStatus) craftable.request(CONTEXT, new ArgumentsImpl(new Object[] { 1 }))[0]);
                })
                .thenWaitUntil(() -> {
                    Object[] done = status.get().isDone(CONTEXT, new ArgumentsImpl(new Object[0]));
                    helper.assertTrue(done.length > 1 && !"computing".equals(done[1]), "still computing");
                    helper.assertTrue(Boolean.FALSE.equals(done[0]) &&
                            String.valueOf(done[1]).contains("missing resources"),
                            "done " + java.util.Arrays.toString(done));
                })
                // With the dirt there, the request is accepted by the CPU (and waits for a machine to process the
                // pattern). The calculation asks for the requester's node off the server thread: this catches losing
                // it.
                .thenExecute(() -> AEUtil.grid(helper.getLevel(), helper.absolutePos(iface)).getStorageService()
                        .getInventory().insert(AEItemKey.of(Items.DIRT), 4, Actionable.MODULATE, IActionSource.empty()))
                .thenIdle(2)
                .thenExecute(() -> {
                    List<?> craftables = (List<?>) network.getCraftables(CONTEXT, new ArgumentsImpl(new Object[0]))[0];
                    status.set((CraftingStatus) ((Craftable) craftables.get(0))
                            .request(CONTEXT, new ArgumentsImpl(new Object[] { 1 }))[0]);
                })
                .thenWaitUntil(() -> {
                    Object[] done = status.get().isDone(CONTEXT, new ArgumentsImpl(new Object[0]));
                    helper.assertTrue(!(done.length > 1 && "computing".equals(done[1])), "still computing");
                    helper.assertTrue(done.length == 1 && Boolean.FALSE.equals(done[0]),
                            "request " + java.util.Arrays.toString(done));
                })
                // As after a reload: the status comes back from its NBT, without AE2's link. AE2 would cancel a job
                // whose requester doesn't come back within 60 ticks; these jobs have none.
                .thenExecute(() -> {
                    net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
                    status.get().save(saved);
                    CraftingStatus reloaded = new CraftingStatus();
                    reloaded.load(saved);
                    reloadedStatus.set(reloaded);
                })
                .thenIdle(80)
                .thenExecute(() -> {
                    helper.assertTrue(cpuBusy(helper, iface), "the job was canceled");
                    Object[] done = reloadedStatus.get().isDone(CONTEXT, new ArgumentsImpl(new Object[0]));
                    helper.assertTrue(done.length == 1 && Boolean.FALSE.equals(done[0]),
                            "reloaded " + java.util.Arrays.toString(done));
                    // Canceled in AE2 (as from a terminal): the status with the link tells.
                    AEUtil.grid(helper.getLevel(), helper.absolutePos(iface)).getCraftingService().getCpus()
                            .forEach(cpu -> ((appeng.me.cluster.implementations.CraftingCPUCluster) cpu).cancel());
                    Object[] canceled = status.get().isCanceled(CONTEXT, new ArgumentsImpl(new Object[0]));
                    helper.assertTrue(Boolean.TRUE.equals(canceled[0]),
                            "canceled " + java.util.Arrays.toString(canceled));
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void extendedAEBlocksAndFilterBuses(GameTestHelper helper) throws Exception {
        BlockPos iface = new BlockPos(0, 1, 0);
        BlockPos provider = new BlockPos(2, 1, 0);
        BlockPos bus = new BlockPos(1, 1, 2);
        helper.setBlock(iface,
                ForgeRegistries.BLOCKS.getValue(new ResourceLocation("expatternprovider", "ex_interface")));
        helper.setBlock(provider, ForgeRegistries.BLOCKS.getValue(new ResourceLocation("expatternprovider",
                "ex_pattern_provider")));
        helper.assertTrue(
                new DriverBlockInterface().worksWith(helper.getLevel(), helper.absolutePos(iface), Direction.UP),
                "extended interfaces are interfaces");
        helper.assertTrue(new DriverBlockPatternProvider().worksWith(helper.getLevel(), helper.absolutePos(provider),
                Direction.UP), "extended pattern providers are pattern providers");

        IPartItem<?> tagBus = (IPartItem<?>) ForgeRegistries.ITEMS.getValue(new ResourceLocation("expatternprovider",
                "tag_export_bus"));
        helper.assertTrue(
                PartHelper.setPart(helper.getLevel(), helper.absolutePos(bus), Direction.UP, null, tagBus) != null,
                "placed no tag bus");
        helper.assertTrue(new DriverFilterBus().worksWith(helper.getLevel(), helper.absolutePos(bus), Direction.UP),
                "tag bus isn't a filter bus");
        DriverFilterBus.Environment filter = new DriverFilterBus.Environment(helper.getLevel(),
                helper.absolutePos(bus));
        int up = Direction.UP.get3DDataValue();
        filter.setTagFilter(CONTEXT, new ArgumentsImpl(new Object[] { up, "forge:gems/*" }));
        Object expression = filter.getTagFilter(CONTEXT, new ArgumentsImpl(new Object[] { up }))[0];
        helper.assertTrue("forge:gems/*".equals(expression), "tag filter " + expression);
        helper.succeed();
    }
}
