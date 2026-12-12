package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;

import appeng.api.config.Actionable;
import appeng.api.config.FuzzyMode;
import appeng.api.config.Settings;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageHelper;
import appeng.core.definitions.AEItems;
import appeng.helpers.externalstorage.GenericStackInv;
import appeng.parts.automation.ExportBusPart;

import java.util.ArrayList;
import java.util.List;

/** Export buses (AE2's and ExtendedAE's): their config, and exporting into a specific slot. */
public final class DriverExportBus extends PartEnvironment.Driver {

    public DriverExportBus() {
        super(ExportBusPart.class);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends PartEnvironment {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, "me_exportbus", 2);
        }

        @Callback(doc = "function(side:number[, slot:number]):table -- Get the configuration of the export bus on the specified side.")
        public Object[] getExportConfiguration(Context context, Arguments args) {
            return AEUtil.getConfig(part(args, 0, ExportBusPart.class).getConfig(), args, 1);
        }

        @Callback(doc = "function(side:number[, slot:number][, database:address, entry:number]):boolean -- Configure the export bus on the specified side to export item stacks matching the specified descriptor.")
        public Object[] setExportConfiguration(Context context, Arguments args) {
            Object[] result = AEUtil.setConfig(node(), part(args, 0, ExportBusPart.class).getConfig(), args, 1);
            context.pause(0.5);
            return result;
        }

        @Callback(doc = "function(side:number, slot:number):boolean -- Make the export bus on the specified side perform a single export operation into the specified slot.")
        public Object[] exportIntoSlot(Context context, Arguments args) {
            ExportBusPart bus = part(args, 0, ExportBusPart.class);
            Direction side = bus.getSide();
            BlockEntity neighbor = level.getBlockEntity(target.relative(side));
            IItemHandler inventory = neighbor == null ? null :
                    neighbor.getCapability(ForgeCapabilities.ITEM_HANDLER, side.getOpposite()).orElse(null);
            if (inventory == null) {
                return new Object[] { null, ErrorMessage.NO_INVENTORY };
            }
            int slot = args.checkInteger(1) - 1;
            if (slot < 0 || slot >= inventory.getSlots()) {
                throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
            }
            IGrid grid = bus.getMainNode().getGrid();
            if (grid == null) {
                return new Object[] { null, ErrorMessage.NOT_CONNECTED_TO_NETWORK };
            }
            MEStorage storage = grid.getStorageService().getInventory();
            IActionSource source = IActionSource.ofMachine(bus);
            long count = switch (bus.getInstalledUpgrades(AEItems.SPEED_CARD)) {
                case 1 -> 8;
                case 2 -> 32;
                case 3 -> 64;
                case 4 -> 96;
                default -> 1;
            };
            boolean fuzzy = bus.isUpgradedWith(AEItems.FUZZY_CARD);
            FuzzyMode fuzzyMode = bus.getConfigManager().getSetting(Settings.FUZZY_MODE);
            GenericStackInv config = bus.getConfig();
            boolean exported = false;
            for (int i = 0; i < config.size() && count > 0; i++) {
                AEKey filter = config.getKey(i);
                if (!(filter instanceof AEItemKey)) {
                    continue;
                }
                List<AEKey> candidates = new ArrayList<>();
                if (fuzzy) {
                    grid.getStorageService().getCachedInventory().findFuzzy(filter, fuzzyMode)
                            .forEach(entry -> candidates.add(entry.getKey()));
                } else {
                    candidates.add(filter);
                }
                for (AEKey candidate : candidates) {
                    if (count <= 0 || !(candidate instanceof AEItemKey item)) {
                        continue;
                    }
                    ItemStack probe = item.toStack((int) Math.min(count, item.toStack().getMaxStackSize()));
                    int fits = probe.getCount() - inventory.insertItem(slot, probe, true).getCount();
                    if (fits <= 0) {
                        continue;
                    }
                    long extracted = StorageHelper.poweredExtraction(grid.getEnergyService(), storage, item, fits,
                            source);
                    if (extracted <= 0) {
                        continue;
                    }
                    ItemStack left = inventory.insertItem(slot, item.toStack((int) extracted), false);
                    if (!left.isEmpty()) {
                        storage.insert(item, left.getCount(), Actionable.MODULATE, source);
                    }
                    count -= extracted - left.getCount();
                    exported = true;
                }
            }
            if (exported) {
                context.pause(0.25);
            }
            return new Object[] { exported };
        }
    }
}
