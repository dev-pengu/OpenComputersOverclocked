package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.event.GeolyzerEvent;
import io.pengudev.opencomputers.api.internal.Database;
import io.pengudev.opencomputers.api.internal.Rotatable;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.IntegrationConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.server.tablet.TabletUse;
import io.pengudev.opencomputers.util.DatabaseAccess;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.level.BlockEvent;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/**
 * The {@code geolyzer} component: scans the hardness of the blocks around it, with noise growing with the
 * distance, and analyzes and detects the blocks next to it. The scanning and analyzing is done by event handlers
 * (see {@link GeolyzerEvent}), so other mods can add to it. In a tablet, it also analyzes the block the tablet is
 * used on.
 */
public class Geolyzer extends ManagedEnvironment implements DeviceInfo {

    /** Posts the events; replaced in tests, which have no event bus. */
    static java.util.function.Consumer<GeolyzerEvent> eventPoster = MinecraftForge.EVENT_BUS::post;

    private final EnvironmentHost host;
    private Map<String, String> deviceInfo;

    public Geolyzer(EnvironmentHost host) {
        this.host = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("geolyzer")
                .withConnector()
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            deviceInfo = Map.of(
                    DeviceAttribute.Class, DeviceClass.Generic,
                    DeviceAttribute.Description, "Geolyzer",
                    DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product, "Terrain Analyzer MkII",
                    DeviceAttribute.Capacity, String.valueOf(ConfigModules.get(ComputerConfig.class).geolyzerRange));
        }
        return deviceInfo;
    }

    private BlockPos position() {
        return BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition());
    }

    private Level level() throws Exception {
        Level level = host.level();
        if (level == null) {
            throw new Exception("not in a world");
        }
        return level;
    }

    private Direction checkSide(Arguments args, int index) {
        int side = args.checkInteger(index);
        if (side < 0 || side > 5) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SIDE);
        }
        Direction direction = Direction.from3DDataValue(side);
        return host instanceof Rotatable rotatable ? rotatable.toGlobal(direction) : direction;
    }

    /** A tablet held on a block: the block's analysis, like {@code analyze}. */
    @Override
    public void onMessage(io.pengudev.opencomputers.api.network.Message message) {
        super.onMessage(message);
        TabletUse use = TabletUse.of(message);
        if (use == null || !consumeEnergy()) {
            return;
        }
        GeolyzerEvent.Analyze event = new GeolyzerEvent.Analyze(host, Map.of(), use.pos());
        eventPoster.accept(event);
        if (event.isCanceled()) {
            return;
        }
        for (Map.Entry<?, ?> entry : event.data.entrySet()) {
            String key = String.valueOf(entry.getKey());
            if (entry.getValue() instanceof Number number) {
                use.data().putDouble(key, number.doubleValue());
            } else if (entry.getValue() instanceof String string && !string.isEmpty()) {
                use.data().putString(key, string);
            }
        }
    }

    private boolean consumeEnergy() {
        return ((Connector) node()).tryChangeBuffer(-ConfigModules.get(PowerConfig.class).geolyzerScanCost);
    }

    // ----------------------------------------------------------------------- //

    private boolean canSeeSky(Level level) {
        return level.dimensionType().hasSkyLight() && level.canSeeSky(position().above());
    }

    @Callback(doc = "function():boolean -- Returns whether there is a clear line of sight to the sky directly above.")
    public Object[] canSeeSky(Context context, Arguments args) throws Exception {
        return new Object[] { canSeeSky(level()) };
    }

    @Callback(doc = "function():boolean -- Return whether the sun is currently visible directly above.")
    public Object[] isSunVisible(Context context, Arguments args) throws Exception {
        Level level = level();
        BlockPos above = position().above();
        // Rain doesn't hide the sun where it doesn't rain, like in deserts.
        boolean clear = !level.isRaining() && !level.isThundering() ||
                !level.getBiome(above).value().hasPrecipitation();
        return new Object[] { level.isDay() && canSeeSky(level) && clear };
    }

    @Callback(doc = "function(x:number, z:number[, y:number, w:number, d:number, h:number][, ignoreReplaceable:boolean|options:table]):table -- Analyzes the density of the column at the specified relative coordinates.")
    public Object[] scan(Context context, Arguments args) {
        int minX = args.checkInteger(0);
        int minZ = args.checkInteger(1);
        int minY;
        int maxX;
        int maxY;
        int maxZ;
        int optionsIndex;
        if (args.isInteger(2) && args.isInteger(3) && args.isInteger(4) && args.isInteger(5)) {
            int y = args.checkInteger(2);
            int w = args.checkInteger(3);
            int d = args.checkInteger(4);
            int h = args.checkInteger(5);
            int x2 = minX + w - 1;
            int y2 = y + h - 1;
            int z2 = minZ + d - 1;
            maxX = Math.max(minX, x2);
            maxY = Math.max(y, y2);
            maxZ = Math.max(minZ, z2);
            minX = Math.min(minX, x2);
            minY = Math.min(y, y2);
            minZ = Math.min(minZ, z2);
            optionsIndex = 6;
        } else {
            maxX = minX;
            maxZ = minZ;
            minY = -32;
            maxY = 31;
            optionsIndex = 2;
        }
        long volume = (long) (maxX - minX + 1) * (maxZ - minZ + 1) * (maxY - minY + 1);
        if (volume > 64) {
            throw new IllegalArgumentException(ErrorMessage.VOLUME_TOO_LARGE);
        }
        Map<?, ?> options = args.isBoolean(optionsIndex) ?
                Map.of("includeReplaceable", !args.checkBoolean(optionsIndex)) :
                args.optTable(optionsIndex, Map.of());
        int range = ConfigModules.get(ComputerConfig.class).geolyzerRange;
        for (int value : new int[] { minX, maxX, minY, maxY, minZ, maxZ }) {
            if (Math.abs(value) > range) {
                throw new IllegalArgumentException(ErrorMessage.LOCATION_OUT_OF_BOUNDS);
            }
        }
        if (!consumeEnergy()) {
            return new Object[] { null, ErrorMessage.NOT_ENOUGH_ENERGY };
        }
        GeolyzerEvent.Scan event = new GeolyzerEvent.Scan(host, options, minX, minY, minZ, maxX, maxY, maxZ);
        eventPoster.accept(event);
        return event.isCanceled() ? new Object[] { null, ErrorMessage.SCAN_CANCELED } : new Object[] { event.data };
    }

    @Callback(doc = "function(side:number[,options:table]):table -- Get some information on a directly adjacent block.")
    public Object[] analyze(Context context, Arguments args) {
        if (!ConfigModules.get(IntegrationConfig.class).allowItemStackInspection) {
            return new Object[] { null, ErrorMessage.NOT_ENABLED_IN_CONFIG };
        }
        Direction side = checkSide(args, 0);
        Map<?, ?> options = args.optTable(1, Map.of());
        if (!consumeEnergy()) {
            return new Object[] { null, ErrorMessage.NOT_ENOUGH_ENERGY };
        }
        GeolyzerEvent.Analyze event = new GeolyzerEvent.Analyze(host, options, position().relative(side));
        eventPoster.accept(event);
        return event.isCanceled() ? new Object[] { null, ErrorMessage.SCAN_CANCELED } :
                new Object[] { new HashMap<>(event.data) };
    }

    @Callback(doc = "function(side:number, dbAddress:string, dbSlot:number):boolean -- Store an item stack representation of the block on the specified side in a database component.")
    public Object[] store(Context context, Arguments args) throws Exception {
        Direction side = checkSide(args, 0);
        Level level = level();
        if (!consumeEnergy()) {
            return new Object[] { null, ErrorMessage.NOT_ENOUGH_ENERGY };
        }
        BlockPos pos = position().relative(side);
        BlockState state = level.getBlockState(pos);
        ItemStack stack = state.isAir() ? ItemStack.EMPTY : state.getCloneItemStack(
                new BlockHitResult(Vec3.atCenterOf(pos), side.getOpposite(), pos, false), level, pos, null);
        if (stack.isEmpty()) {
            return new Object[] { null, ErrorMessage.NO_ITEM_REPRESENTATION };
        }
        Database database = DatabaseAccess.database(node(), args.checkString(1));
        int slot = args.checkInteger(2) - 1;
        if (slot < 0 || slot >= database.size()) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
        }
        boolean nonEmpty = !database.getStackInSlot(slot).isEmpty();
        database.setStackInSlot(slot, stack.copyWithCount(1));
        return new Object[] { nonEmpty };
    }

    @Callback(doc = "function(side:number):boolean, string -- Checks the contents of the block on the specified sides and returns the findings.")
    public Object[] detect(Context context, Arguments args) throws Exception {
        Direction side = checkSide(args, 0);
        Level level = level();
        BlockPos pos = position().relative(side);
        Vec3 center = Vec3.atCenterOf(pos);
        Entity entity = level.getEntitiesOfClass(Entity.class, new AABB(pos)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(center)))
                .orElse(null);
        if (entity instanceof LivingEntity || entity instanceof AbstractMinecart) {
            return new Object[] { true, "entity" };
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return new Object[] { false, "air" };
        }
        boolean liquid = !state.getFluidState().isEmpty() && state.getFluidState().isSource();
        if (liquid || state.canBeReplaced()) {
            // Whether something may break it, as protection mods decide.
            boolean canceled = false;
            if (level instanceof ServerLevel serverLevel) {
                FakePlayer player = FakePlayerFactory.get(serverLevel,
                        ConfigModules.get(IntegrationConfig.class).fakePlayerProfile());
                player.setPos(Vec3.atCenterOf(position()));
                BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, player);
                MinecraftForge.EVENT_BUS.post(event);
                canceled = event.isCanceled();
            }
            return new Object[] { canceled, liquid ? "liquid" : "replaceable" };
        }
        if (state.getCollisionShape(level, pos).isEmpty()) {
            return new Object[] { true, "passable" };
        }
        return new Object[] { true, "solid" };
    }
}
