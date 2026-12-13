package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.StateAware;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.block.DisassemblerBlock;
import io.pengudev.opencomputers.common.menu.DisassemblerMenu;
import io.pengudev.opencomputers.common.power.RfAcceptor;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.registry.OCDisassemblerTemplates;
import io.pengudev.opencomputers.common.template.DisassemblerTemplate;
import io.pengudev.opencomputers.common.template.RecipeIngredients;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.util.WorldInventories;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

public class DisassemblerBlockEntity extends BlockEntityEnvironment implements SidedEnvironment, Container,
                                     MenuProvider, DeviceInfo, StateAware {

    /** Items with this set in their tag can't be disassembled, see {@code /oc_preventDisassembling}. */
    public static final String TAG_UNDISASSEMBLABLE = "oc:undisassemblable";

    private static final String TAG_ITEM = "oc:item";
    private static final String TAG_QUEUE = "oc:queue";
    private static final String TAG_BUFFER = "oc:buffer";
    private static final String TAG_TOTAL = "oc:total";

    private ItemStack item = ItemStack.EMPTY;
    private final List<ItemStack> queue = new ArrayList<>();
    private double totalRequiredEnergy;
    private double buffer;
    private boolean disassembleNextInstantly;

    private final RfAcceptor rfAcceptor = new RfAcceptor(
            side -> node, this::getLevel,
            () -> ConfigModules.get(PowerConfig.class).disassemblerRate);

    public DisassemblerBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.DISASSEMBLER.get(), pos, state);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.None)
                .withConnector(ConfigModules.get(PowerConfig.class).powerAcceptorBuffer)
                .create();
    }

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

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Disassembler",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Break.3R-100");
    }

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return side != Direction.UP ? node : null;
    }

    @Override
    public boolean canConnect(Direction side) {
        return side != Direction.UP;
    }

    @Override
    public EnumSet<State> getCurrentState() {
        if (isActive()) {
            return EnumSet.of(State.Working);
        }
        return queue.isEmpty() ? EnumSet.noneOf(State.class) : EnumSet.of(State.Idle);
    }

    // ----------------------------------------------------------------------- //

    public boolean isActive() {
        BlockState state = getBlockState();
        return state.hasProperty(DisassemblerBlock.ACTIVE) && state.getValue(DisassemblerBlock.ACTIVE);
    }

    private void setActive(boolean active) {
        if (level != null && active != isActive()) {
            level.setBlock(worldPosition, getBlockState().setValue(DisassemblerBlock.ACTIVE, active),
                    Block.UPDATE_ALL);
        }
    }

    public double progress() {
        if (queue.isEmpty() || totalRequiredEnergy <= 0) {
            return 0;
        }
        double itemCost = ConfigModules.get(PowerConfig.class).disassemblerItemCost;
        return (1 - (queue.size() * itemCost - buffer) / totalRequiredEnergy) * 100;
    }

    @Override
    public void serverTick() {
        super.serverTick();
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        long frequency = (long) power.tickFrequency;
        if (level.getGameTime() % frequency != 0) {
            return;
        }
        if (queue.isEmpty()) {
            boolean instant = disassembleNextInstantly;
            ItemStack stack = removeItem(0, 1);
            if (!stack.isEmpty()) {
                disassemble(stack, instant);
            }
            setActive(!queue.isEmpty());
        } else {
            if (buffer < power.disassemblerItemCost) {
                double want = power.disassemblerTickAmount * frequency;
                boolean success = power.ignorePower ||
                        node instanceof Connector connector && connector.tryChangeBuffer(-want);
                setActive(success);
                if (success) {
                    buffer += want;
                }
            }
            double breakChance = ConfigModules.get(ComputerConfig.class).disassemblerBreakChance;
            while (buffer >= power.disassemblerItemCost && !queue.isEmpty()) {
                buffer -= power.disassemblerItemCost;
                ItemStack part = queue.remove(0);
                if (disassembleNextInstantly || level.random.nextDouble() >= breakChance) {
                    drop(part);
                }
            }
            setChanged();
        }
        disassembleNextInstantly = !queue.isEmpty();
    }

    private void disassemble(ItemStack stack, boolean instant) {
        if (!canDisassemble(stack)) {
            drop(stack);
            return;
        }
        List<ItemStack> ingredients = RecipeIngredients.of(stack, level.getRecipeManager(), level.registryAccess());
        OCDisassemblerTemplates.get(stack)
                .ifPresentOrElse(
                        template -> {
                            DisassemblerTemplate.Result result = template.disassemble().apply(stack, ingredients);
                            result.parts().stream()
                                    .filter(part -> !part.isEmpty())
                                    .map(ItemStack::copy)
                                    .forEach(queue::add);
                            result.drops().forEach(this::drop);
                        },
                        () -> ingredients.stream().map(ItemStack::copy).forEach(queue::add));
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        totalRequiredEnergy = queue.size() * power.disassemblerItemCost;
        if (instant) {
            buffer = totalRequiredEnergy;
        }
        setChanged();
    }

    private void drop(ItemStack stack) {
        ItemStack rest = stack.copy();
        for (Direction side : Direction.values()) {
            if (rest.isEmpty()) {
                return;
            }
            WorldInventories.Source inventory = WorldInventories.inventoryAt(level, worldPosition.relative(side),
                    side.getOpposite());
            if (inventory != null) {
                rest = ItemHandlerHelper.insertItemStacked(inventory.inventory(), rest, false);
            }
        }
        if (!rest.isEmpty()) {
            BlockPos above = worldPosition.above();
            ItemEntity entity = new ItemEntity(level, above.getX() + 0.5, above.getY() + 0.25, above.getZ() + 0.5,
                    rest);
            entity.setDeltaMovement(0, 0.1, 0);
            entity.setDefaultPickUpDelay();
            level.addFreshEntity(entity);
        }
    }

    public boolean canDisassemble(ItemStack stack) {
        if (stack.isEmpty() || stack.getTag() != null && stack.getTag().getBoolean(TAG_UNDISASSEMBLABLE)) {
            return false;
        }
        if (OCDisassemblerTemplates.get(stack).isPresent()) {
            return true;
        }
        if (level == null) {
            return false;
        }
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        boolean allowed = ConfigModules.get(ComputerConfig.class).disassembleAllTheThings ||
                id != null && Constants.MOD_ID.equals(id.getNamespace());
        return allowed && !RecipeIngredients.of(stack, level.getRecipeManager(), level.registryAccess()).isEmpty();
    }

    public void onPlayerInput(Player player) {
        if (level != null && !level.isClientSide()) {
            disassembleNextInstantly = !item.isEmpty() && player.getAbilities().instabuild;
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return item.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? item : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot != 0 || item.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack result = item.split(amount);
        setItem(0, item);
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack result = getItem(slot);
        item = ItemStack.EMPTY;
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == 0) {
            item = stack;
            if (level != null && !level.isClientSide()) {
                disassembleNextInstantly = false;
            }
            setChanged();
        }
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && canDisassemble(stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        item = ItemStack.EMPTY;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DisassemblerMenu(id, inventory, this);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        item = tag.contains(TAG_ITEM) ? ItemStack.of(tag.getCompound(TAG_ITEM)) : ItemStack.EMPTY;
        queue.clear();
        ListTag list = tag.getList(TAG_QUEUE, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack stack = ItemStack.of(list.getCompound(i));
            if (!stack.isEmpty()) {
                queue.add(stack);
            }
        }
        buffer = tag.getDouble(TAG_BUFFER);
        totalRequiredEnergy = tag.getDouble(TAG_TOTAL);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!item.isEmpty()) {
            tag.put(TAG_ITEM, item.save(new CompoundTag()));
        }
        ListTag list = new ListTag();
        for (ItemStack stack : queue) {
            list.add(stack.save(new CompoundTag()));
        }
        tag.put(TAG_QUEUE, list);
        tag.putDouble(TAG_BUFFER, buffer);
        tag.putDouble(TAG_TOTAL, totalRequiredEnergy);
    }
}
