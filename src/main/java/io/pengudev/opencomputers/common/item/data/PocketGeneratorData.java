package io.pengudev.opencomputers.common.item.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** A pocket generator's state: its stored energy, the fuel in it, the burn under way, and whether it charges items. */
public final class PocketGeneratorData {

    private static final String TAG_ENERGY = "oc:energy";
    private static final String TAG_BURN = "oc:burn";
    private static final String TAG_BURN_TOTAL = "oc:burnTotal";
    private static final String TAG_LIT = "oc:lit";
    private static final String TAG_FUEL = "oc:fuel";
    private static final String TAG_CHARGING_OFF = "oc:chargingOff";

    private PocketGeneratorData() {}

    public static int energy(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(TAG_ENERGY);
    }

    public static void setEnergy(ItemStack stack, int energy) {
        if (energy != energy(stack)) {
            stack.getOrCreateTag().putInt(TAG_ENERGY, energy);
        }
    }

    public static boolean isLit(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_LIT);
    }

    public static int burn(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(TAG_BURN);
    }

    public static void setBurn(ItemStack stack, int burn, boolean lit) {
        if (burn != burn(stack)) {
            stack.getOrCreateTag().putInt(TAG_BURN, burn);
        }
        if (lit != isLit(stack)) {
            stack.getOrCreateTag().putBoolean(TAG_LIT, lit);
        }
    }

    public static void setBurnTotal(ItemStack stack, int burnTime) {
        stack.getOrCreateTag().putInt(TAG_BURN_TOTAL, burnTime);
    }

    public static float burnProgress(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        int total = tag == null ? 0 : tag.getInt(TAG_BURN_TOTAL);
        return total <= 0 ? 0 : Math.min(1, tag.getInt(TAG_BURN) / (float) total);
    }

    public static boolean isCharging(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.getBoolean(TAG_CHARGING_OFF);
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
}
