package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.api.driver.Converter;
import io.pengudev.opencomputers.common.nanomachines.NanomachineController;
import io.pengudev.opencomputers.common.nanomachines.NanomachineEnergy;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ICapabilityProvider;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Nanomachines, eaten to install them, replacing any the player had. Fresh ones are wired at random; ones a player's
 * nanomachines saved their wiring to (see the {@code saveConfiguration} command) get that wiring, and their
 * identity.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class NanomachinesItem extends Item {

    /** Item stacks of saved nanomachines show which nanomachines they are, as {@code nanomachines}. */
    public static final Converter CONVERTER = value -> value instanceof ItemStack stack &&
            stack.getItem() instanceof NanomachinesItem && !uuid(stack).isEmpty() ?
                    Map.of("nanomachines", uuid(stack)) : null;

    private static final String TAG_UUID = "oc:uuid";
    private static final String TAG_CONFIGURATION = "oc:configuration";

    public NanomachinesItem(Properties properties) {
        super(properties);
    }

    public static boolean hasConfiguration(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains(TAG_CONFIGURATION, Tag.TAG_COMPOUND);
    }

    public static void setConfiguration(ItemStack stack, String uuid, CompoundTag configuration) {
        stack.getOrCreateTag().putString(TAG_UUID, uuid);
        stack.getOrCreateTag().put(TAG_CONFIGURATION, configuration);
    }

    public static String uuid(ItemStack stack) {
        return stack.getTag() == null ? "" : stack.getTag().getString(TAG_UUID);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof Player player) {
            NanomachinesAPIImpl api = NanomachinesAPIImpl.INSTANCE;
            api.uninstallController(player);
            api.installController(player);
            NanomachineController controller = api.getController(player);
            if (controller != null) {
                if (hasConfiguration(stack)) {
                    controller.loadSaved(uuid(stack), stack.getTag().getCompound(TAG_CONFIGURATION));
                } else {
                    controller.reconfigure();
                }
            }
        }
        if (!(entity instanceof Player player && player.getAbilities().instabuild)) {
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    public @Nullable ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return NanomachineEnergy.provider(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String uuid = uuid(stack);
        if (uuid.length() > 13) {
            tooltip.add(Component.literal(uuid.substring(0, 13) + "...").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
