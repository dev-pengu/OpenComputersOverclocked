package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.driver.item.Chargeable;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.block.ChargerBlock;
import io.pengudev.opencomputers.common.entity.DroneEntity;
import io.pengudev.opencomputers.common.item.TabletItem;
import io.pengudev.opencomputers.common.menu.ChargerMenu;
import io.pengudev.opencomputers.common.power.RfAcceptor;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * The charger: charges the tablet (or other chargeable item) in it, and those in the inventories of players next
 * to it, with energy from its network. How fast depends on the strongest redstone signal going in: none means not
 * at all, 15 full speed; a wrench inverts that. Its front connects to nothing. A tablet's hard drive is available
 * to the network while the tablet is in it, see {@link io.pengudev.opencomputers.server.driver.item.DriverTablet}.
 */
public class ChargerBlockEntity extends ComponentInventoryBlockEntity implements SidedEnvironment, MenuProvider,
                                DeviceInfo {

    private static final String TAG_INVERT = "invertSignal";
    private static final String TAG_SIGNAL = "signal";

    private boolean invertSignal;
    private int signal;

    public ChargerBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.CHARGER.get(), pos, state, 1);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.None).withConnector(1000).create();
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Charger",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "PowerUpper");
    }

    private Direction facing() {
        return Rotation.facing(getBlockState());
    }

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return side != facing() ? node : null;
    }

    @Override
    public boolean canConnect(Direction side) {
        return side != facing();
    }

    public double chargeSpeed() {
        return (invertSignal ? 15 - signal : signal) / 15.0;
    }

    public void toggleInvert() {
        invertSignal = !invertSignal;
        setChanged();
        syncToClients();
    }

    private void syncToClients() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(),
                    net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    public boolean isInverted() {
        return invertSignal;
    }

    public void checkRedstone() {
        if (level != null) {
            int value = Math.min(15, level.getBestNeighborSignal(worldPosition));
            if (value != signal) {
                signal = value;
                syncToClients();
            }
        }
    }

    @Override
    public void serverTick() {
        super.serverTick();
        updateComponents();
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        if (level.getGameTime() % 20 == 0) {
            checkRedstone();
        }
        double robotCharge = power.chargerChargeRate * chargeSpeed();
        boolean canChargeRobots = robotCharge > 0 && (power.ignorePower ||
                (node instanceof Connector connector && connector.globalBuffer() > 0));
        boolean chargedRobot = false;
        if (canChargeRobots && node instanceof Connector source) {
            for (Direction side : Direction.values()) {
                if (level.getBlockEntity(worldPosition.relative(side)) instanceof RobotBlockEntity proxy &&
                        proxy.robot().bot() != null && proxy.robot().bot().node() instanceof Connector robot) {
                    source.changeBuffer(robot.changeBuffer(robotCharge + source.changeBuffer(-robotCharge)));
                    chargedRobot = true;
                }
            }
            for (Player player : level.getEntitiesOfClass(Player.class, new AABB(worldPosition).inflate(1))) {
                var nanomachines = io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl.INSTANCE
                        .getController(player);
                if (nanomachines != null) {
                    source.changeBuffer(nanomachines.changeBuffer(robotCharge + source.changeBuffer(-robotCharge)));
                    chargedRobot = true;
                }
            }
            for (DroneEntity drone : level.getEntitiesOfClass(DroneEntity.class,
                    new AABB(worldPosition).inflate(1))) {
                if (drone.control() != null && drone.control().node() instanceof Connector target) {
                    source.changeBuffer(target.changeBuffer(robotCharge + source.changeBuffer(-robotCharge)));
                    chargedRobot = true;
                }
            }
        }
        long frequency = (long) power.tickFrequency;
        if (level.getGameTime() % frequency != 0) {
            return;
        }
        double charge = power.chargerChargeRateTablet * chargeSpeed() * frequency;
        boolean canCharge = charge > 0 && (power.ignorePower ||
                (node instanceof Connector connector && connector.globalBuffer() > 0));
        canCharge |= chargedRobot;
        if (canCharge) {
            if (!getItem(0).isEmpty()) {
                chargeStack(getItem(0), charge);
                setChanged();
            }
            for (Player player : level.getEntitiesOfClass(Player.class, new AABB(worldPosition).inflate(1))) {
                for (ItemStack stack : player.getInventory().items) {
                    chargeStack(stack, charge);
                }
            }
        }
        BlockState state = getBlockState();
        if (state.hasProperty(ChargerBlock.CHARGING) && state.getValue(ChargerBlock.CHARGING) != canCharge) {
            level.setBlock(worldPosition, state.setValue(ChargerBlock.CHARGING, canCharge), 3);
        }
    }

    private void chargeStack(ItemStack stack, double charge) {
        if (stack.isEmpty() || !canChargeItem(stack) || !(node instanceof Connector connector)) {
            return;
        }
        double offered = charge + connector.changeBuffer(-charge);
        double surplus = chargeItem(stack, offered);
        connector.changeBuffer(surplus);
    }

    private final RfAcceptor rfAcceptor = new RfAcceptor(side -> node, this::getLevel,
            () -> ConfigModules.get(PowerConfig.class).chargerRate);

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (side != facing()) {
            LazyOptional<T> energy = rfAcceptor.capability(capability, side);
            if (energy != null) {
                return energy;
            }
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        rfAcceptor.invalidate();
    }

    public static boolean canChargeItem(ItemStack stack) {
        if (stack.getItem() instanceof TabletItem) {
            return true;
        }
        if (stack.getItem() instanceof Chargeable chargeable) {
            return chargeable.canCharge(stack);
        }
        return stack.getCapability(ForgeCapabilities.ENERGY).map(storage -> storage.canReceive()).orElse(false);
    }

    private static double chargeItem(ItemStack stack, double amount) {
        if (stack.getItem() instanceof TabletItem) {
            return TabletItem.charge(stack, amount, false);
        }
        if (stack.getItem() instanceof Chargeable chargeable) {
            return chargeable.charge(stack, (long) amount, false) + (amount - (long) amount);
        }
        double rfPerEnergy = ConfigModules.get(PowerConfig.class).rfPerEnergy;
        return stack.getCapability(ForgeCapabilities.ENERGY).map(storage -> {
            int accepted = storage.receiveEnergy((int) Math.min(Integer.MAX_VALUE, amount * rfPerEnergy), false);
            return amount - accepted / rfPerEnergy;
        }).orElse(amount);
    }

    // ----------------------------------------------------------------------- //
    // Inventory: the tablet's drive is a component.

    @Override
    protected boolean isComponentSlot(int slot, ItemStack stack) {
        io.pengudev.opencomputers.api.driver.Item driver = driverFor(stack);
        return driver != null && driver.slot(stack) == io.pengudev.opencomputers.api.driver.item.Slot.OCSlot.Tablet;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return canChargeItem(stack);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ChargerMenu(id, inventory, this);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        invertSignal = tag.getBoolean(TAG_INVERT);
        signal = tag.getInt(TAG_SIGNAL);
    }

    /** Clients know the charge speed, for the lights. */
    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG_SIGNAL, signal);
        tag.putBoolean(TAG_INVERT, invertSignal);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        signal = tag.getInt(TAG_SIGNAL);
        invertSignal = tag.getBoolean(TAG_INVERT);
    }

    @Override
    public @Nullable net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection,
                             net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag() == null ? new CompoundTag() : packet.getTag());
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean(TAG_INVERT, invertSignal);
        tag.putInt(TAG_SIGNAL, signal);
    }
}
