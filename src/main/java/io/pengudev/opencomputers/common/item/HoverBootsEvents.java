package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * What hover boots do for the player wearing them. They're active while worn, charged (or power is ignored) and the
 * player isn't sneaking: sneaking switches them off.
 * <ul>
 * <li>Step assist: steps up full blocks, through a transient attribute modifier added and removed as they switch on
 * and off.</li>
 * <li>Slow fall: falling speed is damped for the first few blocks of a fall.</li>
 * <li>Jump boost, sprint jumps also forward, for {@code hoverBootJump} energy.</li>
 * <li>Falls of more than three blocks hurt as if a third as high, for {@code hoverBootAbsorb} energy.</li>
 * <li>Walking costs {@code hoverBootMove} energy per {@code tickFrequency} ticks, to pay for the step assist.</li>
 * <li>Empty boots slow the wearer down. Damage armor would take drains energy instead.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HoverBootsEvents {

    private static final UUID STEP_ASSIST = UUID.fromString("5d5c8f2a-6c86-4b6f-9a4e-2f7d0f7b1c31");
    private static final double STEP_ASSIST_HEIGHT = 0.4;
    private static final double MOVE_THRESHOLD = Math.sqrt(0.015);

    private static final Map<Player, Float> lastMoveDist = new WeakHashMap<>();

    private HoverBootsEvents() {}

    private static PowerConfig config() {
        return ConfigModules.get(PowerConfig.class);
    }

    private static ItemStack boots(Player player) {
        ItemStack stack = player.getItemBySlot(EquipmentSlot.FEET);
        return stack.getItem() instanceof HoverBootsItem ? stack : ItemStack.EMPTY;
    }

    private static boolean freeEnergy(Player player) {
        return config().ignorePower || player.getAbilities().instabuild;
    }

    private static ItemStack activeBoots(Player player) {
        if (player instanceof FakePlayer || player.isShiftKeyDown()) {
            return ItemStack.EMPTY;
        }
        ItemStack boots = boots(player);
        if (boots.isEmpty() || !(config().ignorePower || HoverBootsItem.charge(boots) > 0)) {
            return ItemStack.EMPTY;
        }
        return boots;
    }

    // ----------------------------------------------------------------------- //

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.START || e.player instanceof FakePlayer) {
            return;
        }
        Player player = e.player;
        ItemStack boots = boots(player);
        if (boots.isEmpty()) {
            setStepAssist(player, false);
            return;
        }
        PowerConfig config = config();
        if (!player.level().isClientSide()) {
            if (!config.ignorePower && HoverBootsItem.charge(boots) <= 0 &&
                    player.getEffect(MobEffects.MOVEMENT_SLOWDOWN) == null) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1));
            }
            chargeForWalking(player, boots, config);
        }

        boolean active = !activeBoots(player).isEmpty();
        setStepAssist(player, active);
        if (active && !player.onGround() && player.fallDistance < 5) {
            Vec3 motion = player.getDeltaMovement();
            if (motion.y < 0) {
                player.setDeltaMovement(motion.x, motion.y * 0.9, motion.z);
            }
        }
    }

    private static void chargeForWalking(Player player, ItemStack boots, PowerConfig config) {
        int interval = Math.max(1, (int) config.tickFrequency);
        if ((player.level().getGameTime() + player.getId()) % interval != 0) {
            return;
        }
        Float last = lastMoveDist.put(player, player.moveDist);
        if (last == null || freeEnergy(player) || !player.onGround() || player.isShiftKeyDown()) {
            return;
        }
        double speed = (player.moveDist - last) / 0.6 / interval;
        if (speed > MOVE_THRESHOLD) {
            HoverBootsItem.change(boots, -config.hoverBootMove, false);
        }
    }

    private static void setStepAssist(Player player, boolean active) {
        AttributeInstance stepHeight = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (stepHeight == null || (stepHeight.getModifier(STEP_ASSIST) != null) == active) {
            return;
        }
        if (active) {
            stepHeight.addTransientModifier(new AttributeModifier(STEP_ASSIST, "Hover boots step assist",
                    STEP_ASSIST_HEIGHT, AttributeModifier.Operation.ADDITION));
        } else {
            stepHeight.removeModifier(STEP_ASSIST);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent e) {
        if (!(e.getEntity() instanceof Player player)) {
            return;
        }
        ItemStack boots = activeBoots(player);
        if (boots.isEmpty()) {
            return;
        }
        double cost = config().hoverBootJump;
        boolean free = freeEnergy(player);
        if (!free && HoverBootsItem.charge(boots) < cost) {
            return;
        }
        if (!free && !player.level().isClientSide()) {
            HoverBootsItem.consume(boots, cost);
        }
        Vec3 motion = player.getDeltaMovement();
        if (player.isSprinting()) {
            player.setDeltaMovement(motion.add(motion.x * 0.5, 0.4, motion.z * 0.5));
        } else {
            player.setDeltaMovement(motion.add(0, 0.4, 0));
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (e.getDistance() <= 3 || !(e.getEntity() instanceof Player player) || player instanceof FakePlayer) {
            return;
        }
        ItemStack boots = boots(player);
        if (boots.isEmpty()) {
            return;
        }
        if (freeEnergy(player) || HoverBootsItem.consume(boots, config().hoverBootAbsorb)) {
            e.setDistance(e.getDistance() * 0.3f);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof Player player) || player.level().isClientSide() ||
                e.getSource().is(DamageTypeTags.BYPASSES_ARMOR) || player.getAbilities().instabuild) {
            return;
        }
        ItemStack boots = boots(player);
        if (!boots.isEmpty() && !config().ignorePower) {
            HoverBootsItem.change(boots, -Math.max(1, e.getAmount() / 4), false);
        }
    }

    // ----------------------------------------------------------------------- //

    public static void registerCauldronWashing(Item boots) {
        CauldronInteraction.WATER.put(boots, (state, level, pos, player, hand, stack) -> {
            if (!HoverBootsItem.hasColor(stack)) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                HoverBootsItem.removeColor(stack);
                player.awardStat(Stats.CLEAN_ARMOR);
                LayeredCauldronBlock.lowerFillLevel(state, level, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        });
    }
}
