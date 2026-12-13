package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.internal.Agent;
import io.pengudev.opencomputers.api.internal.Robot;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.RobotConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Map;

/**
 * An experience upgrade: robots gain experience from what they do (see {@link RobotUpgradeHandlers}) or by consuming
 * enchanted items and bottles o' enchanting. Each level adds to their energy buffer, makes them break blocks faster
 * and wear their tools less, up to level 30.
 */
public class UpgradeExperience extends ManagedEnvironment implements DeviceInfo {

    public static final int MAX_LEVEL = 30;
    public static final String TAG_XP = "oc:xp";

    private final Agent host;
    private double experience;
    private int level;

    public UpgradeExperience(Agent host) {
        this.host = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withComponent("experience")
                .withConnector(MAX_LEVEL * config().xpBufferPerLevel).create());
    }

    private static RobotConfig config() {
        return ConfigModules.get(RobotConfig.class);
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Knowledge database",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "ERSO (Event Recorder and Self-Optimizer)",
                DeviceAttribute.Capacity, "30");
    }

    public static double xpForLevel(int level) {
        RobotConfig config = config();
        return level == 0 ? 0 :
                config.xpBaseValue + Math.pow(level * config.xpConstantGrowth, config.xpExponentialGrowth);
    }

    public static int levelFor(double experience) {
        RobotConfig config = config();
        if (experience < config.xpBaseValue) {
            return 0;
        }
        return Math.min((int) (Math.pow(experience - config.xpBaseValue, 1 / config.xpExponentialGrowth) /
                config.xpConstantGrowth), MAX_LEVEL);
    }

    public int level() {
        return level;
    }

    public double experience() {
        return experience;
    }

    public void addExperience(double value) {
        if (level < MAX_LEVEL && value > 0) {
            experience += value;
            if (experience >= xpForLevel(level + 1)) {
                updateXpInfo();
            }
        }
    }

    private void updateXpInfo() {
        int previous = level;
        level = levelFor(experience);
        if (node() instanceof Connector connector) {
            connector.setLocalBufferSize(config().xpBufferPerLevel * level);
        }
        if (level != previous && host instanceof Robot robot && node() != null) {
            robot.synchronizeSlot(robot.componentSlot(node().address()));
        }
    }

    @Callback(direct = true,
              doc = "function():number -- The current level of experience stored in this experience upgrade.")
    public Object[] level(Context context, Arguments args) {
        double needed = xpForLevel(level + 1) - xpForLevel(level);
        double progress = Math.max(0, experience - xpForLevel(level));
        return new Object[] { level + (level >= MAX_LEVEL ? 0 : progress / needed) };
    }

    @Callback(doc = "function():boolean -- Tries to consume an enchanted item to add experience to the upgrade.")
    public Object[] consume(Context context, Arguments args) {
        if (level >= MAX_LEVEL) {
            return new Object[] { null, ErrorMessage.MAX_LEVEL };
        }
        int slot = host.selectedSlot();
        ItemStack stack = host.mainInventory().getItem(slot);
        if (stack.isEmpty()) {
            return new Object[] { null, ErrorMessage.NO_ITEM };
        }
        int xp = 0;
        if (stack.is(Items.EXPERIENCE_BOTTLE)) {
            xp += 3 + host.level().random.nextInt(5) + host.level().random.nextInt(5);
        } else {
            for (var entry : EnchantmentHelper.getEnchantments(stack).entrySet()) {
                xp += entry.getKey().getMinCost(entry.getValue());
            }
            if (xp <= 0) {
                return new Object[] { null, ErrorMessage.CANNOT_EXTRACT_EXPERIENCE };
            }
        }
        ItemStack consumed = host.mainInventory().removeItem(slot, 1);
        if (consumed.isEmpty()) {
            return new Object[] { null, ErrorMessage.CANNOT_CONSUME_ITEM };
        }
        addExperience(xp * config().xpConstantGrowth);
        return new Object[] { true };
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        experience = Math.max(0, nbt.getDouble(TAG_XP));
        updateXpInfo();
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        nbt.putDouble(TAG_XP, experience);
    }
}
