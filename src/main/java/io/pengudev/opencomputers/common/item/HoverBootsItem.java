package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.item.Chargeable;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Hover boots: diamond-grade boots that, while they have energy, boost jumps, soften falls, slow falling a little
 * and step up full blocks.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class HoverBootsItem extends ArmorItem implements Chargeable, CreativeTabVariants {

    public static final int DEFAULT_LIGHT_COLOR = 0x66DD55;

    private static final String TAG_CHARGE = "oc:charge";
    private static final String TAG_DISPLAY = "display";
    private static final String TAG_COLOR = "color";

    public HoverBootsItem(Properties properties) {
        super(Material.INSTANCE, Type.BOOTS, properties.stacksTo(1));
    }

    private static PowerConfig config() {
        return ConfigModules.get(PowerConfig.class);
    }

    public static double capacity() {
        return Math.max(1, config().hoverBootsBuffer);
    }

    // ----------------------------------------------------------------------- //

    public static double charge(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Mth.clamp(tag.getDouble(TAG_CHARGE), 0, capacity());
    }

    public static void setCharge(ItemStack stack, double charge) {
        double clamped = Mth.clamp(charge, 0, capacity());
        if (clamped != charge(stack)) {
            stack.getOrCreateTag().putDouble(TAG_CHARGE, clamped);
        }
    }

    /** Whether the boots have energy to work with, or power is switched off in the config. */
    public static boolean isPowered(ItemStack stack) {
        return config().ignorePower || charge(stack) > 0;
    }

    public static boolean consume(ItemStack stack, double amount) {
        double charge = charge(stack);
        if (charge < amount) {
            return false;
        }
        setCharge(stack, charge - amount);
        return true;
    }

    public static double change(ItemStack stack, double amount, boolean simulate) {
        double charge = charge(stack);
        double next = Mth.clamp(charge + amount, 0, capacity());
        if (!simulate) {
            setCharge(stack, next);
        }
        return amount - (next - charge);
    }

    @Override
    public boolean canCharge(ItemStack stack) {
        return true;
    }

    @Override
    public long charge(ItemStack stack, long amount, boolean simulate) {
        return (long) Math.ceil(change(stack, amount, simulate));
    }

    @Override
    public @Nullable ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new Energy(stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13 * charge(stack) / capacity());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb((float) (charge(stack) / capacity()) / 3f, 1, 1);
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        ItemStack charged = new ItemStack(this);
        setCharge(charged, capacity());
        return List.of(new ItemStack(this), charged);
    }

    // ----------------------------------------------------------------------- //

    public static boolean hasColor(ItemStack stack) {
        CompoundTag display = stack.getTagElement(TAG_DISPLAY);
        return display != null && display.contains(TAG_COLOR, Tag.TAG_ANY_NUMERIC);
    }

    public static int color(ItemStack stack) {
        CompoundTag display = stack.getTagElement(TAG_DISPLAY);
        return display != null && display.contains(TAG_COLOR, Tag.TAG_ANY_NUMERIC) ? display.getInt(TAG_COLOR) :
                DEFAULT_LIGHT_COLOR;
    }

    public static void setColor(ItemStack stack, int color) {
        stack.getOrCreateTagElement(TAG_DISPLAY).putInt(TAG_COLOR, color & 0xFFFFFF);
    }

    public static void removeColor(ItemStack stack) {
        CompoundTag display = stack.getTagElement(TAG_DISPLAY);
        if (display != null) {
            display.remove(TAG_COLOR);
            if (display.isEmpty()) {
                stack.removeTagKey(TAG_DISPLAY);
            }
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return false;
    }

    @Override
    public boolean canWalkOnPowderedSnow(ItemStack stack, net.minecraft.world.entity.LivingEntity wearer) {
        return isPowered(stack);
    }

    @Override
    public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return Constants.resource("textures/entity/drone.png").toString();
    }

    @Override
    public void initializeClient(Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {

            @Override
            public @NotNull net.minecraft.client.model.HumanoidModel<?> getHumanoidArmorModel(
                                                                                              net.minecraft.world.entity.LivingEntity entity,
                                                                                              ItemStack stack,
                                                                                              EquipmentSlot slot,
                                                                                              net.minecraft.client.model.HumanoidModel<?> original) {
                return io.pengudev.opencomputers.client.render.HoverBootsLayer.emptyArmorModel();
            }
        });
    }

    // ----------------------------------------------------------------------- //

    private enum Material implements ArmorMaterial {

        INSTANCE;

        @Override
        public int getDurabilityForType(Type type) {
            return 0;
        }

        @Override
        public int getDefenseForType(Type type) {
            return 3;
        }

        @Override
        public int getEnchantmentValue() {
            return 10;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_DIAMOND;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }

        @Override
        public String getName() {
            return Constants.MOD_ID + ":hover_boots";
        }

        @Override
        public float getToughness() {
            return 2;
        }

        @Override
        public float getKnockbackResistance() {
            return 0;
        }
    }

    private static final class Energy implements IEnergyStorage, ICapabilityProvider {

        private final ItemStack stack;
        private final LazyOptional<IEnergyStorage> holder = LazyOptional.of(() -> this);

        Energy(ItemStack stack) {
            this.stack = stack;
        }

        private static double rfPerEnergy() {
            return config().rfPerEnergy;
        }

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                          @Nullable Direction side) {
            return ForgeCapabilities.ENERGY.orEmpty(capability, holder);
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            double rfPerEnergy = rfPerEnergy();
            if (rfPerEnergy <= 0 || maxReceive <= 0) {
                return 0;
            }
            int room = (int) Math.min(Integer.MAX_VALUE, Math.floor((capacity() - charge(stack)) * rfPerEnergy));
            int received = Math.min(maxReceive, room);
            if (!simulate && received > 0) {
                setCharge(stack, charge(stack) + received / rfPerEnergy);
            }
            return Math.max(0, received);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, charge(stack) * rfPerEnergy());
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, capacity() * rfPerEnergy());
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return rfPerEnergy() > 0;
        }
    }
}
