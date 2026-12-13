package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.event.RobotToolDurabilityEvent;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.robot.Robot;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.config.module.RobotConfig;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * The {@code robot} component, in the robot's own network: the robot's energy buffer, and the robot API.
 * Sides are relative to the robot: 0 below, 1 above, 2 back, 3 front. It also brings the robot's ROM, with the
 * {@code robot} library. See {@link AgentComponent} for shared functionality.
 */
public class RobotComponent extends AgentComponent implements DeviceInfo {

    private final Robot robot;
    private final @Nullable io.pengudev.opencomputers.api.network.ManagedEnvironment rom;

    public RobotComponent(Robot robot) {
        super(robot);
        this.robot = robot;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("robot")
                .withConnector(ConfigModules.get(PowerConfig.class).robotBuffer)
                .create());
        var fileSystem = FileSystemAPIImpl.INSTANCE.fromClass(OpenComputers.class, Constants.MOD_ID,
                "lua/component/robot");
        rom = fileSystem == null ? null :
                FileSystemAPIImpl.INSTANCE.asManagedEnvironment(fileSystem, "robot", robot, null, 5);
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.System,
                DeviceAttribute.Description, "Robot",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Caterpillar",
                DeviceAttribute.Capacity, String.valueOf(Robot.SIZE));
    }

    public void connectTo(Node machineNode) {
        if (node() == null) {
            return;
        }
        machineNode.connect(node());
        if (rom != null && rom.node() != null) {
            if (rom.node() instanceof Component component) {
                component.setVisibility(Visibility.Network);
            }
            node().connect(rom.node());
        }
    }

    public void disconnect() {
        if (rom != null && rom.node() != null) {
            rom.node().remove();
        }
        if (node() != null) {
            node().remove();
        }
    }

    // ----------------------------------------------------------------------- //
    // Sides

    @Override
    protected Direction checkSideForAction(Arguments args, int n) {
        return robot.toGlobal(checkSide(args, n, Direction.SOUTH, Direction.UP, Direction.DOWN));
    }

    private Direction checkSideForMovement(Arguments args, int n) {
        return robot.toGlobal(checkSide(args, n, Direction.SOUTH, Direction.NORTH, Direction.UP, Direction.DOWN));
    }

    // ----------------------------------------------------------------------- //
    // Robot

    @Callback(doc = "function():number -- Get the current color of the activity light as an integer encoded RGB value (0xRRGGBB).")
    public Object[] getLightColor(Context context, Arguments args) {
        return new Object[] { robot.data().lightColor };
    }

    @Callback(doc = "function(value:number):number -- Set the color of the activity light to the specified integer encoded RGB value (0xRRGGBB).")
    public Object[] setLightColor(Context context, Arguments args) {
        robot.setLightColor(args.checkInteger(0));
        context.pause(0.1);
        return new Object[] { robot.data().lightColor };
    }

    @Callback(doc = "function():number -- Get the durability of the currently equipped tool.")
    public Object[] durability(Context context, Arguments args) {
        ItemStack tool = robot.inventory().tool();
        if (tool.isEmpty()) {
            return new Object[] { null, ErrorMessage.NO_TOOL_EQUIPPED };
        }
        var event = new RobotToolDurabilityEvent(robot, tool, defaultDurability(tool));
        MinecraftForge.EVENT_BUS.post(event);
        if (Double.isNaN(event.getDurability())) {
            return new Object[] { null, "tool cannot be damaged" };
        }
        return new Object[] { event.getDurability() };
    }

    /** What's left of a damageable tool's durability, or else of its Forge Energy charge; NaN for neither. */
    private static double defaultDurability(ItemStack tool) {
        if (tool.isDamageableItem()) {
            return (tool.getMaxDamage() - tool.getDamageValue()) / (double) tool.getMaxDamage();
        }
        return tool.getCapability(ForgeCapabilities.ENERGY).resolve()
                .filter(storage -> storage.getMaxEnergyStored() > 0)
                .map(storage -> storage.getEnergyStored() / (double) storage.getMaxEnergyStored())
                .orElse(Double.NaN);
    }

    @Callback(doc = "function(direction:number):boolean -- Move in the specified direction.")
    public Object[] move(Context context, Arguments args) {
        Direction direction = checkSideForMovement(args, 0);
        if (robot.animation().isMoving()) {
            return new Object[] { null, ErrorMessage.ALREADY_MOVING };
        }
        Object[] content = blockContent(direction);
        if ((Boolean) content[0]) {
            context.pause(0.4);
            crit(direction);
            return new Object[] { null, content[1] };
        }
        double cost = ConfigModules.get(PowerConfig.class).robotMoveCost;
        if (!connector().tryChangeBuffer(-cost)) {
            return new Object[] { null, ErrorMessage.NOT_ENOUGH_ENERGY };
        }
        if (robot.move(direction)) {
            context.pause(RobotConfig.delay(config().moveDelay));
            return new Object[] { true };
        }
        connector().changeBuffer(cost);
        context.pause(0.4);
        crit(direction);
        return new Object[] { null, ErrorMessage.IMPOSSIBLE_MOVE };
    }

    private void crit(Direction direction) {
        if (level() instanceof ServerLevel level) {
            Vec3 at = Vec3.atCenterOf(position()).add(direction.getStepX() * 0.5, direction.getStepY() * 0.5,
                    direction.getStepZ() * 0.5);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.25, 0.25, 0.25, 0);
        }
    }

    @Callback(doc = "function(clockwise:boolean):boolean -- Rotate in the specified direction.")
    public Object[] turn(Context context, Arguments args) {
        boolean clockwise = args.checkBoolean(0);
        if (!connector().tryChangeBuffer(-ConfigModules.get(PowerConfig.class).robotTurnCost)) {
            return new Object[] { null, ErrorMessage.NOT_ENOUGH_ENERGY };
        }
        robot.turn(clockwise);
        context.pause(RobotConfig.delay(config().turnDelay));
        return new Object[] { true };
    }

    @Override
    public void onMessage(Message message) {
        super.onMessage(message);
        if (message.name().equals("network.message") && robot.machine() != null &&
                message.source() != robot.machine().node() && message.data().length == 1 &&
                message.data()[0] instanceof Packet packet && robot.proxy().node() != null) {
            robot.proxy().node().sendToReachable(message.name(), packet);
        }
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        if (rom != null) {
            rom.load(nbt.getCompound("romRobot"));
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        if (rom != null) {
            CompoundTag romTag = new CompoundTag();
            rom.save(romTag);
            nbt.put("romRobot", romTag);
        }
    }
}
