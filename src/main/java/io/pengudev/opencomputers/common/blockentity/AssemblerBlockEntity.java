package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.block.AssemblerBlock;
import io.pengudev.opencomputers.common.menu.AssemblerMenu;
import io.pengudev.opencomputers.common.power.RfAcceptor;
import io.pengudev.opencomputers.common.registry.OCAssemblerTemplates;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.registry.OCRegistries;
import io.pengudev.opencomputers.common.template.Template;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;

/**
 * The electronics assembler: builds devices from their parts, by the template its base part selects. Starting it
 * takes the parts and puts the device in the base part's slot once enough energy went into it. It's an
 * {@code assembler} component too. It connects on all sides but its top.
 */
public class AssemblerBlockEntity extends BlockEntityEnvironment implements SidedEnvironment, Container,
                                  MenuProvider, DeviceInfo {

    private static final String TAG_OUTPUT = "oc:output";
    private static final String TAG_TOTAL = "oc:total";
    private static final String TAG_REMAINING = "oc:remaining";

    private final NonNullList<ItemStack> items = NonNullList.withSize(Template.SIZE, ItemStack.EMPTY);
    private ItemStack output = ItemStack.EMPTY;
    private double totalRequiredEnergy;
    private double requiredEnergy;

    private final RfAcceptor rfAcceptor = new RfAcceptor(
            side -> node, this::getLevel,
            () -> ConfigModules.get(PowerConfig.class).assemblerRate);

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (side != Direction.UP) {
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

    public AssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.ASSEMBLER.get(), pos, state);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("assembler")
                .withConnector(1000)
                .create();
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Assembler",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Factorizer R1D1");
    }

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return side != Direction.UP ? node : null;
    }

    @Override
    public boolean canConnect(Direction side) {
        return side != Direction.UP;
    }

    // ----------------------------------------------------------------------- //

    public boolean isAssembling() {
        return requiredEnergy > 0;
    }

    public double progress() {
        return totalRequiredEnergy <= 0 ? 0 : (1 - requiredEnergy / totalRequiredEnergy) * 100;
    }

    public int timeRemaining() {
        return (int) (requiredEnergy / ConfigModules.get(PowerConfig.class).assemblerTickAmount / 20);
    }

    public ItemStack output() {
        return output;
    }

    public Optional<Template> template() {
      return Optional.ofNullable(OCAssemblerTemplates.get(items.get(0)));
    }

    public boolean canAssemble() {
        return !isAssembling() && output.isEmpty() &&
                template().map(template -> template.validate(this).valid()).orElse(false);
    }

    public boolean start(boolean finishImmediately) {
        if (!canAssemble()) {
            return false;
        }
        Template template = template().orElseThrow();
        Template.Result result = template.assemble(this);
        output = result.stack();
        totalRequiredEnergy = Math.max(1, result.energy());
        requiredEnergy = finishImmediately ? 0 : totalRequiredEnergy;
        for (int slot = 0; slot < items.size(); slot++) {
            items.set(slot, ItemStack.EMPTY);
        }
        if (finishImmediately) {
            finish();
        }
        changed();
        return true;
    }

    public ItemStack takeOutput() {
        ItemStack result = output;
        output = ItemStack.EMPTY;
        requiredEnergy = 0;
        return result;
    }

    private void finish() {
        requiredEnergy = 0;
        items.set(0, output);
        output = ItemStack.EMPTY;
    }

    private void changed() {
        setChanged();
        if (level != null) {
            BlockState state = getBlockState();
            if (state.hasProperty(AssemblerBlock.ASSEMBLING) &&
                    state.getValue(AssemblerBlock.ASSEMBLING) != isAssembling()) {
                level.setBlock(worldPosition, state.setValue(AssemblerBlock.ASSEMBLING, isAssembling()),
                        Block.UPDATE_CLIENTS);
            }
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void serverTick() {
        super.serverTick();
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        long frequency = (long) power.tickFrequency;
        if (output.isEmpty() || level.getGameTime() % frequency != 0) {
            return;
        }
        double want = Math.max(1, Math.min(requiredEnergy, power.assemblerTickAmount * frequency));
        double have = power.ignorePower ? want :
                node instanceof Connector connector ? want + connector.changeBuffer(-want) : 0;
        boolean success = have > 0;
        if (success) {
            requiredEnergy -= have;
        }
        if (requiredEnergy <= 0) {
            finish();
            changed();
        } else if (success) {
            setChanged();
        }
    }

    // ----------------------------------------------------------------------- //

    @Callback(doc = "function(): string, number or boolean -- The current state of the assembler, `busy' or " +
            "`idle', followed by the progress or template validity, respectively.")
    public Object[] status(Context context, Arguments args) {
        if (isAssembling()) {
            return new Object[] { "busy", progress() };
        }
        boolean valid = template().map(template -> template.validate(this).valid()).orElse(false);
        return new Object[] { "idle", valid };
    }

    @Callback(doc = "function():boolean -- Start assembling, if possible. Returns whether assembly was started " +
            "or not.")
    public Object[] start(Context context, Arguments args) {
        return new Object[] { start(false) };
    }

    // ----------------------------------------------------------------------- //
    // Container: the base part, containers, upgrades and components, one each.

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(items, slot, amount);
        if (!result.isEmpty()) {
            setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (isAssembling()) {
            return false;
        }
        if (slot == 0) {
          return OCAssemblerTemplates.get(stack) != null;
        }
        return template().map(template -> Template.slot(template, slot).accepts(stack)).orElse(false);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AssemblerMenu(id, inventory, this);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
        output = tag.contains(TAG_OUTPUT) ? ItemStack.of(tag.getCompound(TAG_OUTPUT)) : ItemStack.EMPTY;
        totalRequiredEnergy = tag.getDouble(TAG_TOTAL);
        requiredEnergy = tag.getDouble(TAG_REMAINING);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        if (!output.isEmpty()) {
            tag.put(TAG_OUTPUT, output.save(new CompoundTag()));
        }
        tag.putDouble(TAG_TOTAL, totalRequiredEnergy);
        tag.putDouble(TAG_REMAINING, requiredEnergy);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble(TAG_REMAINING, requiredEnergy);
        tag.putDouble(TAG_TOTAL, totalRequiredEnergy);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        requiredEnergy = tag.getDouble(TAG_REMAINING);
        totalRequiredEnergy = tag.getDouble(TAG_TOTAL);
    }

    @Override
    public @Nullable net.minecraft.network.protocol.Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag() == null ? new CompoundTag() : packet.getTag());
    }
}
