package io.pengudev.opencomputers.common.robot;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.event.RobotAttackEntityEvent;
import io.pengudev.opencomputers.api.event.RobotBreakBlockEvent;
import io.pengudev.opencomputers.api.event.RobotExhaustionEvent;
import io.pengudev.opencomputers.api.event.RobotPlaceBlockEvent;
import io.pengudev.opencomputers.api.event.RobotUsedToolEvent;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.config.module.RobotConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;

import com.mojang.authlib.GameProfile;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

/**
 * The player a robot acts as: it's at the robot's center, looks the way it acts,
 * and holds the robot's tool, or the selected item when placing. Items it ends up with, and those it drops while
 * acting, go into the robot's inventory. Its exhaustion costs the robot energy.
 */
public final class RobotPlayer extends FakePlayer {

    public enum Activation {
        NONE,
        BLOCK_ACTIVATED,
        ITEM_PLACED,
        ITEM_USED
    }

    private final Robot robot;
    private Direction facing = Direction.SOUTH;
    private Direction side = Direction.SOUTH;

    RobotPlayer(ServerLevel level, Robot robot) {
        super(level, profile(robot));
        this.robot = robot;
    }

    private static GameProfile profile(Robot robot) {
        RobotConfig config = ConfigModules.get(RobotConfig.class);
        String name = config.nameFormat.replace("$player$", robot.ownerName())
                .replace("$random$", String.valueOf(ThreadLocalRandom.current().nextInt(0xFFFFFF) + 1));
        UUID uuid;
        try {
            uuid = UUID.fromString(config.uuidFormat.replace("$random$", UUID.randomUUID().toString())
                    .replace("$player$", robot.ownerUUID().toString()));
        } catch (IllegalArgumentException e) {
            OpenComputers.log().warn("Failed determining robot UUID, check the uuidFormat config entry!", e);
            uuid = UUID.randomUUID();
        }
        return new GameProfile(uuid, name.length() > 16 ? name.substring(0, 16) : name);
    }

    public Robot robot() {
        return robot;
    }

    public Direction facing() {
        return facing;
    }

    public Direction side() {
        return side;
    }

    public void updatePosition(Direction facing, Direction side) {
        this.facing = facing;
        this.side = side;
        Vec3 direction = new Vec3(facing.getStepX() + side.getStepX(), facing.getStepY() + side.getStepY(),
                facing.getStepZ() + side.getStepZ()).normalize();
        float yaw = (float) Math.toDegrees(-Math.atan2(direction.x, direction.z));
        float pitch = (float) Math.toDegrees(-Math.atan2(direction.y,
                Math.sqrt(direction.x * direction.x + direction.z * direction.z))) * 0.99f;
        moveTo(robot.xPosition(), robot.yPosition(), robot.zPosition(), yaw, pitch);
        setYHeadRot(yaw);
        xRotO = pitch;
        yRotO = yaw;
        setLevel((ServerLevel) robot.level());
    }

    // ----------------------------------------------------------------------- //
    // Acting with an item

    private <T> T withItem(boolean tool, int slot, Function<ItemStack, T> action, boolean repair) {
        Set<ItemEntity> itemsBefore = new HashSet<>(nearbyItems());
        ItemStack stack = tool ? robot.equipment().get(0) : robot.main().get(slot);
        ItemStack before = stack.copy();
        getInventory().clearContent();
        getInventory().selected = 0;
        getInventory().items.set(0, stack);
        try {
            return action.apply(stack);
        } finally {
            ItemStack after = getInventory().items.get(0);
            getInventory().items.set(0, ItemStack.EMPTY);
            if (after.isEmpty() || after.getCount() <= 0) {
                after = ItemStack.EMPTY;
                if (repair && !before.isEmpty()) {
                    ForgeEventFactory.onPlayerDestroyItem(this, before, InteractionHand.MAIN_HAND);
                }
            } else if (repair) {
                applyDamageRate(before, after);
            }
            if (tool) {
                robot.setItem(0, after);
            } else {
                robot.setItem(Robot.EQUIPMENT_SLOTS + slot, after);
            }
            for (int i = 0; i < getInventory().getContainerSize(); i++) {
                ItemStack other = getInventory().getItem(i);
                if (!other.isEmpty()) {
                    robot.spawnStack(robot.insert(other), null);
                }
            }
            getInventory().clearContent();
            collectDroppedItems(itemsBefore);
        }
    }

    private List<ItemEntity> nearbyItems() {
        return level().getEntitiesOfClass(ItemEntity.class, new AABB(robot.pos()).inflate(2));
    }

    private void collectDroppedItems(Set<ItemEntity> before) {
        for (ItemEntity item : nearbyItems()) {
            if (!before.contains(item) && item.isAlive()) {
                ItemStack rest = robot.insert(item.getItem().copy());
                if (rest.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(rest);
                }
            }
        }
    }

    private void applyDamageRate(ItemStack before, ItemStack after) {
        if (!after.isDamageableItem() || before.getItem() != after.getItem()) {
            return;
        }
        var event = new RobotUsedToolEvent.ComputeDamageRate(robot, before, after,
                ConfigModules.get(RobotConfig.class).itemDamageRate);
        MinecraftForge.EVENT_BUS.post(event);
        double rate = event.getDamageRate();
        if (rate >= 1) {
            return;
        }
        int damage = after.getDamageValue() - before.getDamageValue();
        if (damage > 0) {
            double actual = damage * rate;
            int repaired = random.nextDouble() > 0.5 ? damage - (int) Math.floor(actual) :
                    damage - (int) Math.ceil(actual);
            after.setDamageValue(after.getDamageValue() - repaired);
        }
    }

    private static boolean isCanceled(PlayerInteractEvent.RightClickBlock event) {
        return event.isCanceled() ||
                event.getUseBlock() == Event.Result.DENY && event.getUseItem() == Event.Result.DENY;
    }

    // ----------------------------------------------------------------------- //
    // Actions

    public double clickBlock(BlockPos pos, Direction face) {
        return withItem(true, 0, stack -> {
            ServerLevel level = serverLevel();
            if (ForgeHooks.onLeftClickBlock(this, pos, face).isCanceled() || !level.mayInteract(this, pos)) {
                return 0.0;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getShape(level, pos).isEmpty()) {
                return 0.0;
            }
            if (ForgeHooks.onBlockBreakEvent(level, GameType.SURVIVAL, this, pos) < 0) {
                return 0.0;
            }
            state.attack(level, pos, this);
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness < 0) {
                return 0.0;
            }
            RobotConfig config = ConfigModules.get(RobotConfig.class);
            boolean cobweb = state.is(Blocks.COBWEB) && config.notAfraidOfSpiders;
            if (!cobweb && state.requiresCorrectToolForDrops() && !hasCorrectToolForDrops(state)) {
                return 0.0;
            }
            float strength = getDestroySpeed(state);
            double breakTime = cobweb ? RobotConfig.delay(config.swingDelay) : hardness * 1.5 / strength;
            if (Double.isInfinite(breakTime) || Double.isNaN(breakTime)) {
                return 0.0;
            }
            RobotBreakBlockEvent.Pre event = new RobotBreakBlockEvent.Pre(robot, level, pos,
                    breakTime * config.harvestRatio);
            if (MinecraftForge.EVENT_BUS.post(event)) {
                return 0.0;
            }
            if (!stack.isEmpty() && stack.getItem().onBlockStartBreak(stack, pos, this)) {
                return 0.0;
            }
            double time = Math.max(0.05, event.getBreakTime());
            robot.startBreaking(pos, (int) (time * 20));
            return time;
        }, false);
    }

    public boolean breakBlock(BlockPos pos) {
        return withItem(true, 0, stack -> {
            ServerLevel level = serverLevel();
            BlockState state = level.getBlockState(pos);
            boolean canHarvest = !state.requiresCorrectToolForDrops() || hasCorrectToolForDrops(state);
            int fortune = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack);
            int silkTouch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, stack);
            int experience = canHarvest ? state.getExpDrop(level, level.random, pos, fortune, silkTouch) : 0;
            boolean broke = gameMode.destroyBlock(pos);
            if (broke) {
                MinecraftForge.EVENT_BUS.post(new RobotBreakBlockEvent.Post(robot, experience));
            }
            return broke;
        }, true);
    }

    public boolean attackWithTool(Entity entity) {
        return withItem(true, 0, stack -> {
            if (entity instanceof Player target && !canHarmPlayer(target)) {
                return false;
            }
            if (MinecraftForge.EVENT_BUS.post(new RobotAttackEntityEvent.Pre(robot, entity))) {
                return false;
            }
            attack(entity);
            if (entity instanceof AbstractMinecart) {
                for (int i = 0; i < 10 && entity.isAlive(); i++) {
                    attack(entity);
                }
            }
            MinecraftForge.EVENT_BUS.post(new RobotAttackEntityEvent.Post(robot, entity));
            return true;
        }, true);
    }

    public boolean interactWith(Entity entity) {
        return withItem(true, 0, stack -> {
            if (!isItemUseAllowed(stack)) {
                return false;
            }
            InteractionResult result = ForgeHooks.onInteractEntity(this, entity, InteractionHand.MAIN_HAND);
            if (result != null) {
                return result.consumesAction();
            }
            return interactOn(entity, InteractionHand.MAIN_HAND).consumesAction();
        }, true);
    }

    public Activation activateBlockOrUseItem(BlockHitResult hit, double duration) {
        return withItem(true, 0, stack -> {
            ServerLevel level = serverLevel();
            PlayerInteractEvent.RightClickBlock event = ForgeHooks.onRightClickBlock(this, InteractionHand.MAIN_HAND,
                    hit.getBlockPos(), hit);
            if (isCanceled(event)) {
                return Activation.NONE;
            }
            UseOnContext context = new UseOnContext(this, InteractionHand.MAIN_HAND, hit);
            if (!stack.isEmpty() && event.getUseItem() != Event.Result.DENY &&
                    stack.onItemUseFirst(context).consumesAction()) {
                return Activation.ITEM_USED;
            }
            BlockState state = level.getBlockState(hit.getBlockPos());
            boolean bypass = stack.isEmpty() || stack.doesSneakBypassUse(level, hit.getBlockPos(), this);
            if (ConfigModules.get(RobotConfig.class).allowActivateBlocks && event.getUseBlock() != Event.Result.DENY &&
                    (!isShiftKeyDown() || bypass) &&
                    state.use(level, this, InteractionHand.MAIN_HAND, hit).consumesAction()) {
                return Activation.BLOCK_ACTIVATED;
            }
            if (isItemUseAllowed(stack) && event.getUseItem() != Event.Result.DENY && !stack.isEmpty()) {
                boolean isBlock = stack.getItem() instanceof BlockItem;
                if (stack.useOn(context).consumesAction()) {
                    return isBlock ? Activation.ITEM_PLACED : Activation.ITEM_USED;
                }
            }
            return tryUseItem(stack, duration) ? Activation.ITEM_USED : Activation.NONE;
        }, true);
    }

    public boolean useEquippedItem(double duration) {
        return withItem(true, 0, stack -> {
            if (ForgeHooks.onItemRightClick(this, InteractionHand.MAIN_HAND) != null) {
                return false;
            }
            return tryUseItem(stack, duration);
        }, true);
    }

    private boolean tryUseItem(ItemStack stack, double duration) {
        stopUsingItem();
        if (stack.isEmpty() || !isItemUseAllowed(stack)) {
            return false;
        }
        ItemStack before = stack.copy();
        int heldTicks = Math.max(0, Math.min(stack.getUseDuration(), (int) (duration * 20)));
        Vec3 position = position();
        setPos(position.add(facing.getStepX() * 0.6, facing.getStepY() * 0.6, facing.getStepZ() * 0.6));
        InteractionResultHolder<ItemStack> result = stack.use(level(), this, InteractionHand.MAIN_HAND);
        ItemStack after = result.getObject();
        if (isUsingItem()) {
            ItemStack using = getUseItem();
            if (heldTicks >= using.getUseDuration()) {
                after = using.finishUsingItem(level(), this);
            } else {
                using.releaseUsing(level(), this, using.getUseDuration() - heldTicks);
            }
            stopUsingItem();
        }
        setPos(position);
        if (robot.machine() != null && heldTicks > 0) {
            robot.machine().pause(heldTicks / 20.0);
        }
        getInventory().items.set(0, after);
        return result.getResult().consumesAction() || !ItemStack.matches(before, after);
    }

    public boolean placeBlock(int slot, BlockHitResult hit) {
        return withItem(false, slot, stack -> {
            ServerLevel level = serverLevel();
            if (stack.isEmpty() || isCanceled(ForgeHooks.onRightClickBlock(this, InteractionHand.MAIN_HAND,
                    hit.getBlockPos(), hit))) {
                return false;
            }
            BlockPos target = hit.getBlockPos().relative(hit.getDirection());
            if (MinecraftForge.EVENT_BUS.post(new RobotPlaceBlockEvent.Pre(robot, stack, level, target))) {
                return false;
            }
            boolean placed = stack.useOn(new UseOnContext(this, InteractionHand.MAIN_HAND, hit)).consumesAction();
            if (placed) {
                MinecraftForge.EVENT_BUS.post(new RobotPlaceBlockEvent.Post(robot, stack, level, target));
            }
            return placed;
        }, false);
    }

    private static boolean isItemUseAllowed(ItemStack stack) {
        return stack.isEmpty() || (ConfigModules.get(RobotConfig.class).allowUseItemsWithDuration ||
                stack.getUseDuration() <= 0) && !stack.is(net.minecraft.world.item.Items.LEAD);
    }

    // ----------------------------------------------------------------------- //
    // Not a real player

    @Override
    public float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return 0;
    }

    @Override
    public boolean canHarmPlayer(Player player) {
        return ConfigModules.get(RobotConfig.class).canAttackPlayers;
    }

    @Override
    public void causeFoodExhaustion(float amount) {
        MinecraftForge.EVENT_BUS.post(new RobotExhaustionEvent(robot, amount));
        double cost = ConfigModules.get(PowerConfig.class).robotExhaustionCost;
        if (cost > 0 && robot.machine() != null && robot.machine().node() instanceof Connector connector) {
            connector.changeBuffer(-cost * amount);
        }
    }

    @Override
    public OptionalInt openMenu(@Nullable MenuProvider provider) {
        return OptionalInt.empty();
    }

    @Override
    public void openHorseInventory(AbstractHorse horse, Container inventory) {}

    @Override
    public void swing(InteractionHand hand) {}

    @Override
    public ItemEntity drop(ItemStack stack, boolean inPlace, boolean trace) {
        robot.spawnStack(stack, inPlace ? null : facing);
        return null;
    }
}
