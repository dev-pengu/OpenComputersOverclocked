package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.event.RobotAttackEntityEvent;
import io.pengudev.opencomputers.api.event.RobotBreakBlockEvent;
import io.pengudev.opencomputers.api.event.RobotExhaustionEvent;
import io.pengudev.opencomputers.api.event.RobotMoveEvent;
import io.pengudev.opencomputers.api.event.RobotPlaceBlockEvent;
import io.pengudev.opencomputers.api.event.RobotPlaceInAirEvent;
import io.pengudev.opencomputers.api.event.RobotUsedToolEvent;
import io.pengudev.opencomputers.api.internal.Agent;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.common.item.HoverUpgradeItem;
import io.pengudev.opencomputers.common.robot.Robot;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.RobotConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.Consumer;

/**
 * What robot upgrades do without being called: angel upgrades let robots place blocks in the air, experience
 * upgrades gain experience and speed robots up, hover upgrades raise how high robots can fly.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RobotUpgradeHandlers {

    private RobotUpgradeHandlers() {}

    private static void forEachComponent(Agent agent, Consumer<Object> action) {
        Node machineNode = agent.machine() == null ? null : agent.machine().node();
        if (machineNode == null || machineNode.network() == null) {
            return;
        }
        for (Node node : machineNode.reachableNodes()) {
            if (node.canBeReachedFrom(machineNode)) {
                action.accept(node.host());
            }
        }
    }

    // ----------------------------------------------------------------------- //
    // Angel

    @SubscribeEvent
    public static void onPlaceInAir(RobotPlaceInAirEvent e) {
        boolean[] angel = { false };
        forEachComponent(e.agent, host -> angel[0] |= host instanceof UpgradeAngel);
        if (angel[0]) {
            e.setAllowed(true);
        }
    }

    // ----------------------------------------------------------------------- //
    // Experience

    private static int level(Agent agent) {
        int[] level = { 0 };
        forEachComponent(agent, host -> {
            if (host instanceof UpgradeExperience upgrade) {
                level[0] += upgrade.level();
            }
        });
        return level[0];
    }

    private static void addExperience(Agent agent, double amount) {
        forEachComponent(agent, host -> {
            if (host instanceof UpgradeExperience upgrade) {
                upgrade.addExperience(amount);
            }
        });
    }

    private static RobotConfig config() {
        return ConfigModules.get(RobotConfig.class);
    }

    @SubscribeEvent
    public static void onAnalyze(io.pengudev.opencomputers.api.event.RobotAnalyzeEvent e) {
        double[] experience = { 0 };
        int[] level = { 0 };
        boolean[] any = { false };
        forEachComponent(e.agent, host -> {
            if (host instanceof UpgradeExperience upgrade) {
                any[0] = true;
                experience[0] += upgrade.experience();
                level[0] += upgrade.level();
            }
        });
        if (any[0]) {
            e.player.sendSystemMessage(io.pengudev.opencomputers.common.item.AnalyzerItem.line(
                    io.pengudev.opencomputers.common.item.AnalyzerItem.ROBOT_XP,
                    String.format(java.util.Locale.ROOT, "%.2f", experience[0]), level[0]));
        }
    }

    @SubscribeEvent
    public static void onComputeDamageRate(RobotUsedToolEvent.ComputeDamageRate e) {
        e.setDamageRate(e.getDamageRate() * Math.max(0, 1 - level(e.agent) * config().xpToolEfficiencyPerLevel));
    }

    @SubscribeEvent
    public static void onBreakBlockPre(RobotBreakBlockEvent.Pre e) {
        e.setBreakTime(e.getBreakTime() * Math.max(0, 1 - level(e.agent) * config().xpHarvestSpeedBoostPerLevel));
    }

    @SubscribeEvent
    public static void onBreakBlockPost(RobotBreakBlockEvent.Post e) {
        addExperience(e.agent, e.experience * config().xpOreXpRate + config().xpActionXp);
    }

    @SubscribeEvent
    public static void onAttackEntityPost(RobotAttackEntityEvent.Post e) {
        if (!e.agent.equipmentInventory().getItem(0).isEmpty() && !e.target.isAlive()) {
            addExperience(e.agent, config().xpActionXp);
        }
    }

    @SubscribeEvent
    public static void onPlaceBlockPost(RobotPlaceBlockEvent.Post e) {
        addExperience(e.agent, config().xpActionXp);
    }

    @SubscribeEvent
    public static void onMovePost(RobotMoveEvent.Post e) {
        addExperience(e.agent, config().xpExhaustionXpRate * 0.01);
    }

    @SubscribeEvent
    public static void onExhaustion(RobotExhaustionEvent e) {
        addExperience(e.agent, config().xpExhaustionXpRate * e.exhaustion);
    }

    // ----------------------------------------------------------------------- //
    // Hover: how high robots can fly

    @SubscribeEvent
    public static void onMovePre(RobotMoveEvent.Pre e) {
        RobotConfig config = config();
        if (config.limitFlightHeight < 0 || !(e.agent instanceof Robot robot)) {
            return;
        }
        int maxHeight = config.limitFlightHeight;
        for (ItemStack stack : robot.upgradeStacks()) {
            if (stack.getItem() instanceof HoverUpgradeItem hover) {
                maxHeight = Math.max(maxHeight, config.hoverFlightHeight(hover.tier()));
            }
        }
        Level level = robot.level();
        if (e.direction == Direction.DOWN || maxHeight >= level.getHeight()) {
            return;
        }
        BlockPos start = robot.pos();
        BlockPos target = start.relative(e.direction);
        if (!hasAdjacentBlock(level, start) && !hasAdjacentBlock(level, target) &&
                !isWithinFlyingHeight(level, start, maxHeight)) {
            e.setCanceled(true);
        }
    }

    private static boolean hasAdjacentBlock(Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos neighbor = pos.relative(side);
            if (level.getBlockState(neighbor).isFaceSturdy(level, neighbor, side.getOpposite())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isWithinFlyingHeight(Level level, BlockPos pos, int maxHeight) {
        for (int n = 1; n <= maxHeight; n++) {
            BlockPos below = pos.below(n);
            if (below.getY() < level.getMinBuildHeight()) {
                return false;
            }
            if (!level.isEmptyBlock(below)) {
                return true;
            }
        }
        return false;
    }
}
