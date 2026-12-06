package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.menu.PocketGeneratorMenu;
import io.pengudev.opencomputers.common.nanomachines.NanomachineController;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;
import io.pengudev.opencomputers.common.power.PocketGeneratorEnergy;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.network.NetworkHooks;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PocketGeneratorItem extends Item {

    public static final String LIT_PROPERTY = "lit";

    private static final String TAG_ENERGY = "oc:energy";
    private static final String TAG_BURN = "oc:burn";
    private static final String TAG_BURN_TOTAL = "oc:burnTotal";
    private static final String TAG_LIT = "oc:lit";
    private static final String TAG_FUEL = "oc:fuel";
    private static final String TAG_CHARGING_OFF = "oc:chargingOff";

    private static final String PREFIX = "item." + Constants.MOD_ID + ".pocket_generator.";
    public static final String ENERGY = PREFIX + "energy";
    public static final String FUEL = PREFIX + "fuel";
    public static final String NO_FUEL = PREFIX + "no_fuel";
    public static final String CHARGING_ON = PREFIX + "charging_on";
    public static final String CHARGING_OFF = PREFIX + "charging_off";
    public static final String TOGGLE_HINT = PREFIX + "toggle_hint";

    public static final List<String[]> ENGLISH = List.of(
            new String[] { ENERGY, "Energy: %s / %s RF" },
            new String[] { FUEL, "Fuel: %s %s" },
            new String[] { NO_FUEL, "Fuel: none" },
            new String[] { CHARGING_ON, "Charging items: On" },
            new String[] { CHARGING_OFF, "Charging items: Off" },
            new String[] { TOGGLE_HINT, "Sneak + use to switch charging items" });

    public PocketGeneratorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    private static PowerConfig config() {
        return ConfigModules.get(PowerConfig.class);
    }

    // ----------------------------------------------------------------------- //

    public static int energy(ItemStack stack) {
        return stack.getTag() == null ? 0 : stack.getTag().getInt(TAG_ENERGY);
    }

    public static void setEnergy(ItemStack stack, int energy) {
        if (energy != energy(stack)) {
            stack.getOrCreateTag().putInt(TAG_ENERGY, energy);
        }
    }

    public static int capacity() {
        return config().pocketGeneratorCapacity;
    }

    public static boolean isLit(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(TAG_LIT);
    }

    public static float burnProgress(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        int total = tag == null ? 0 : tag.getInt(TAG_BURN_TOTAL);
        return total <= 0 ? 0 : Math.min(1, tag.getInt(TAG_BURN) / (float) total);
    }

    public static boolean isCharging(ItemStack stack) {
        return stack.getTag() == null || !stack.getTag().getBoolean(TAG_CHARGING_OFF);
    }

    public static void toggleCharging(ItemStack stack) {
        if (isCharging(stack)) {
            stack.getOrCreateTag().putBoolean(TAG_CHARGING_OFF, true);
        } else {
            stack.removeTagKey(TAG_CHARGING_OFF);
        }
    }

    public static @Nullable CompoundTag fuelTag(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_FUEL, Tag.TAG_COMPOUND) ? tag.getCompound(TAG_FUEL) : null;
    }

    public static ItemStack fuel(ItemStack stack) {
        CompoundTag tag = fuelTag(stack);
        return tag == null ? ItemStack.EMPTY : ItemStack.of(tag);
    }

    public static @Nullable CompoundTag setFuel(ItemStack stack, ItemStack fuel) {
        if (fuel.isEmpty()) {
            stack.removeTagKey(TAG_FUEL);
            return null;
        }
        CompoundTag tag = fuel.save(new CompoundTag());
        stack.getOrCreateTag().put(TAG_FUEL, tag);
        return tag;
    }

    public static boolean isFuel(ItemStack stack) {
        return !(stack.getItem() instanceof PocketGeneratorItem) && ForgeHooks.getBurnTime(stack, null) > 0;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide() || !(entity instanceof Player player)) {
            return;
        }
        int interval = config().pocketGeneratorUpdateInterval;
        if ((level.getGameTime() + player.getId()) % interval == 0) {
            update(stack, player, interval);
        }
    }

    static void update(ItemStack stack, Player player, int ticks) {
        PowerConfig config = config();
        int capacity = config.pocketGeneratorCapacity;
        int energy = Math.min(energy(stack), capacity);
        CompoundTag tag = stack.getOrCreateTag();
        int burn = tag.getInt(TAG_BURN);
        boolean lit = false;

        int remaining = ticks;
        while (remaining > 0 && energy < capacity && config.pocketGeneratorGeneration > 0) {
            if (burn <= 0) {
                burn = burnFuel(stack, player);
                if (burn <= 0) {
                    break;
                }
            }
            int needed = (int) Math.ceil((capacity - energy) / (double) config.pocketGeneratorGeneration);
            int run = Math.min(remaining, Math.min(burn, needed));
            energy = (int) Math.min(capacity, energy + (long) run * config.pocketGeneratorGeneration);
            burn -= run;
            remaining -= run;
            lit = true;
        }

        int budget = (int) Math.min(Integer.MAX_VALUE, (long) config.pocketGeneratorTransferRate * ticks);
        int before = energy;
        energy -= chargeNanomachines(player, Math.min(budget, energy));
        budget -= before - energy;
        if (isCharging(stack)) {
            energy -= chargeItems(stack, player, Math.min(budget, energy), ticks);
        }

        setEnergy(stack, energy);
        if (burn != tag.getInt(TAG_BURN)) {
            tag.putInt(TAG_BURN, burn);
        }
        if (lit != tag.getBoolean(TAG_LIT)) {
            tag.putBoolean(TAG_LIT, lit);
        }
    }

    private static int burnFuel(ItemStack stack, Player player) {
        ItemStack fuel = fuel(stack);
        int burnTime = fuel.isEmpty() ? 0 : ForgeHooks.getBurnTime(fuel, null);
        if (burnTime <= 0) {
            return 0;
        }
        ItemStack leftover = fuel.getCraftingRemainingItem();
        fuel.shrink(1);
        if (fuel.isEmpty()) {
            fuel = leftover;
        } else if (!leftover.isEmpty()) {
            player.getInventory().placeItemBackInInventory(leftover);
        }
        setFuel(stack, fuel);
        stack.getOrCreateTag().putInt(TAG_BURN_TOTAL, burnTime);
        return burnTime;
    }

    private static int chargeNanomachines(Player player, int available) {
        NanomachineController controller = NanomachinesAPIImpl.INSTANCE.getController(player);
        double rfPerEnergy = ConfigModules.get(PowerConfig.class).rfPerEnergy;
        if (controller == null || available <= 0 || rfPerEnergy <= 0) {
            return 0;
        }
        double room = controller.getLocalBufferSize() - controller.getLocalBuffer();
        int rf = (int) Math.min(available, Math.floor(room * rfPerEnergy));
        if (rf <= 0) {
            return 0;
        }
        double rejected = controller.changeBuffer(rf / rfPerEnergy);
        return rf - (int) Math.floor(rejected * rfPerEnergy);
    }

    private static int chargeItems(ItemStack generator, Player player, int available, int ticks) {
        Inventory inventory = player.getInventory();
        int used = 0;
        used += chargeItem(inventory.getSelected(), generator, available - used, ticks);
        for (List<ItemStack> compartment : List.of(inventory.offhand, inventory.armor, inventory.items)) {
            for (ItemStack stack : compartment) {
                if (used >= available) {
                    return used;
                }
                if (stack != inventory.getSelected()) {
                    used += chargeItem(stack, generator, available - used, ticks);
                }
            }
        }
        return used;
    }

    private static int chargeItem(ItemStack stack, ItemStack generator, int available, int ticks) {
        if (available <= 0 || stack.isEmpty() || stack == generator ||
                stack.getItem() instanceof PocketGeneratorItem) {
            return 0;
        }
        IEnergyStorage storage = stack.getCapability(ForgeCapabilities.ENERGY).resolve().orElse(null);
        if (storage == null || !storage.canReceive()) {
            return 0;
        }
        int used = 0;
        for (int i = 0; i < ticks && used < available; i++) {
            int received = storage.receiveEnergy(available - used, false);
            if (received <= 0) {
                break;
            }
            used += received;
        }
        return used;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                toggleCharging(stack);
                player.displayClientMessage(Component.translatable(isCharging(stack) ? CHARGING_ON : CHARGING_OFF),
                        true);
            } else {
                NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                        (id, inventory, p) -> new PocketGeneratorMenu(id, inventory, hand), stack.getHoverName()),
                        buffer -> buffer.writeEnum(hand));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || other.isEmpty() || !slot.allowModification(player) || !isFuel(other)) {
            return false;
        }
        ItemStack fuel = fuel(stack);
        if (fuel.isEmpty()) {
            setFuel(stack, other.split(other.getCount()));
        } else if (ItemStack.isSameItemSameTags(fuel, other)) {
            int moved = Math.min(other.getCount(), fuel.getMaxStackSize() - fuel.getCount());
            if (moved <= 0) {
                return false;
            }
            fuel.grow(moved);
            other.shrink(moved);
            setFuel(stack, fuel);
        } else {
            return false;
        }
        return true;
    }

    @Override
    public @Nullable ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new PocketGeneratorEnergy(stack);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return !newStack.is(oldStack.getItem());
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * Math.min(1, energy(stack) / (float) Math.max(1, capacity())));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xE0302A;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ItemTooltips.line(ENERGY, String.format("%,d", energy(stack)), String.format("%,d", capacity())));
        ItemStack fuel = fuel(stack);
        tooltip.add(fuel.isEmpty() ? ItemTooltips.line(NO_FUEL) :
                ItemTooltips.line(FUEL, fuel.getCount() + "x", fuel.getHoverName().getString()));
        tooltip.add(ItemTooltips.line(isCharging(stack) ? CHARGING_ON : CHARGING_OFF));
        tooltip.add(Component.translatable(TOGGLE_HINT).withStyle(ChatFormatting.DARK_GRAY));
    }
}
