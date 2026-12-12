package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.AbstractValue;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.ClipboardPacket;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;
import io.pengudev.opencomputers.server.debug.DebugCardAccess;
import io.pengudev.opencomputers.server.network.DebugNetwork;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The {@code debug} component of the creative debug card: lets computers change the world, players and the network
 * they're in, run commands and message other debug cards. Access can be limited with the {@code debugCardAccess}
 * setting; with the whitelist, cards are bound to their player by sneak-using them.
 * <p>
 * World and player methods are on the values {@link DebugValues.WorldValue} and {@link DebugValues.PlayerValue}.
 */
public class DebugCard extends ManagedEnvironment implements DebugNetwork.DebugNode {

    public static final String TAG_PLAYER = "oc:player";
    public static final String TAG_NONCE = "oc:accessNonce";
    private static final String TAG_REMOTE_X = "oc:remoteX";
    private static final String TAG_REMOTE_Y = "oc:remoteY";
    private static final String TAG_REMOTE_Z = "oc:remoteZ";

    private final EnvironmentHost host;

    private @Nullable DebugCardAccess.Context access;

    private @Nullable Node remoteNode;
    private @Nullable BlockPos remotePosition;

    public DebugCard(EnvironmentHost host) {
        this.host = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Neighbors)
                .withComponent("debug")
                .withConnector()
                .create());
    }

    public @Nullable DebugCardAccess.Context access() {
        return access;
    }

    static void checkAccess(@Nullable DebugCardAccess.Context access) throws Exception {
        String error = DebugCardAccess.check(access);
        if (error != null) {
            throw new Exception(error);
        }
    }

    static MinecraftServer server() throws Exception {
        MinecraftServer server = OpenComputers.getMinecraftServer();
        if (server == null) {
            throw new Exception("no server");
        }
        return server;
    }

    private ServerLevel level() throws Exception {
        if (host.level() instanceof ServerLevel level) {
            return level;
        }
        throw new Exception("not in a world");
    }

    // ----------------------------------------------------------------------- //

    @Callback(doc = "function(value:number):number -- Changes the component network's energy buffer by the specified delta.")
    public Object[] changeBuffer(Context context, Arguments args) throws Exception {
        checkAccess(access);
        return new Object[] { ((Connector) node()).changeBuffer(args.checkDouble(0)) };
    }

    @Callback(doc = "function():number -- Get the container's X position in the world.")
    public Object[] getX(Context context, Arguments args) throws Exception {
        checkAccess(access);
        return new Object[] { host.xPosition() };
    }

    @Callback(doc = "function():number -- Get the container's Y position in the world.")
    public Object[] getY(Context context, Arguments args) throws Exception {
        checkAccess(access);
        return new Object[] { host.yPosition() };
    }

    @Callback(doc = "function():number -- Get the container's Z position in the world.")
    public Object[] getZ(Context context, Arguments args) throws Exception {
        checkAccess(access);
        return new Object[] { host.zPosition() };
    }

    @Callback(doc = "function([id:string]):userdata -- Get the world object for the specified dimension ID (e.g. minecraft:the_nether), or the container's.")
    public Object[] getWorld(Context context, Arguments args) throws Exception {
        checkAccess(access);
        ServerLevel level = args.count() > 0 ? findLevel(args, 0) : level();
        return new Object[] { new DebugValues.WorldValue(level, access) };
    }

    @Callback(doc = "function():table -- Get a list of all world IDs.")
    public Object[] getWorlds(Context context, Arguments args) throws Exception {
        checkAccess(access);
        List<String> ids = new ArrayList<>();
        for (ResourceKey<Level> key : server().levelKeys()) {
            ids.add(key.location().toString());
        }
        return new Object[] { ids };
    }

    static ServerLevel findLevel(Arguments args, int index) throws Exception {
        ResourceLocation id;
        if (args.isInteger(index)) {
            id = switch (args.checkInteger(index)) {
                case 0 -> Level.OVERWORLD.location();
                case -1 -> Level.NETHER.location();
                case 1 -> Level.END.location();
                default -> throw new IllegalArgumentException(ErrorMessage.NO_SUCH_WORLD);
            };
        } else {
            id = ResourceLocation.tryParse(args.checkString(index));
        }
        ServerLevel level = id == null ? null : server().getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level == null) {
            throw new IllegalArgumentException(ErrorMessage.NO_SUCH_WORLD);
        }
        return level;
    }

    @Callback(doc = "function(name:string):userdata -- Get the entity of a player.")
    public Object[] getPlayer(Context context, Arguments args) throws Exception {
        checkAccess(access);
        return new Object[] { new DebugValues.PlayerValue(args.checkString(0), access) };
    }

    @Callback(doc = "function():table -- Get a list of currently logged-in players.")
    public Object[] getPlayers(Context context, Arguments args) throws Exception {
        checkAccess(access);
        return new Object[] { Arrays.asList(server().getPlayerNames()) };
    }

    @Callback(doc = "function(x:number, y:number, z:number[, worldId:string]):boolean, string, string -- returns contents at the location in world by id (default host world)")
    public Object[] scanContentsAt(Context context, Arguments args) throws Exception {
        checkAccess(access);
        BlockPos pos = new BlockPos(args.checkInteger(0), args.checkInteger(1), args.checkInteger(2));
        ServerLevel level = args.count() > 3 ? findLevel(args, 3) : level();
        Vec3 center = Vec3.atCenterOf(pos);
        Entity entity = level.getEntitiesOfClass(Entity.class, new AABB(pos)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(center)))
                .orElse(null);
        if (entity instanceof LivingEntity) {
            return new Object[] { true, "EntityLivingBase", entityName(entity) };
        }
        if (entity instanceof AbstractMinecart) {
            return new Object[] { true, "EntityMinecart", entityName(entity) };
        }
        BlockState state = level.getBlockState(pos);
        String block = String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock()));
        if (state.isAir()) {
            return new Object[] { false, "air", block };
        }
        if (!state.getFluidState().isEmpty() && state.getFluidState().isSource() || state.canBeReplaced()) {
            FakePlayer player = FakePlayerFactory.get(level,
                    ConfigModules.get(IntegrationConfig.class).fakePlayerProfile());
            player.setPos(center);
            BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, player);
            MinecraftForge.EVENT_BUS.post(event);
            return new Object[] { event.isCanceled(), state.getFluidState().isEmpty() ? "replaceable" : "liquid",
                    block };
        }
        if (state.getCollisionShape(level, pos).isEmpty()) {
            return new Object[] { true, "passable", block };
        }
        return new Object[] { true, "solid", block };
    }

    private static String entityName(Entity entity) {
        return String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()));
    }

    @Callback(doc = "function(name:string):boolean -- Get whether a mod is loaded.")
    public Object[] isModLoaded(Context context, Arguments args) throws Exception {
        checkAccess(access);
        return new Object[] { ModList.get().isLoaded(args.checkString(0)) };
    }

    @Callback(doc = "function(command:string or table):number, string -- Runs an arbitrary command (or several) as the card's player, or a fake player.")
    public Object[] runCommand(Context context, Arguments args) throws Exception {
        checkAccess(access);
        List<String> commands = new ArrayList<>();
        if (args.isTable(0)) {
            for (Object command : args.checkTable(0).values()) {
                commands.add(command instanceof byte[] bytes ? new String(bytes) : String.valueOf(command));
            }
        } else {
            commands.add(args.checkString(0));
        }
        MinecraftServer server = server();
        StringBuilder messages = new StringBuilder();
        CommandSource output = new CommandSource() {

            @Override
            public void sendSystemMessage(Component message) {
                if (!messages.isEmpty()) {
                    messages.append('\n');
                }
                messages.append(message.getString());
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        ServerPlayer player = access == null ? null : server.getPlayerList().getPlayerByName(access.player());
        com.mojang.authlib.GameProfile profile = player != null ? player.getGameProfile() :
                ConfigModules.get(IntegrationConfig.class).fakePlayerProfile();
        int permission = server.isSingleplayer() ? 4 : server.getProfilePermissions(profile);
        CommandSourceStack source = new CommandSourceStack(output,
                new Vec3(host.xPosition(), host.yPosition(), host.zPosition()), Vec2.ZERO, level(), permission,
                profile.getName(), Component.literal(profile.getName()), server, null);
        int value = 0;
        for (String command : commands) {
            value = server.getCommands().performPrefixedCommand(source, command);
        }
        return new Object[] { value, messages.isEmpty() ? null : messages.toString() };
    }

    @Callback(doc = "function(x:number, y:number, z:number):boolean -- Add a component block at the specified coordinates to the computer network.")
    public Object[] connectToBlock(Context context, Arguments args) throws Exception {
        checkAccess(access);
        BlockPos pos = new BlockPos(args.checkInteger(0), args.checkInteger(1), args.checkInteger(2));
        Node other = findNode(pos);
        if (other == null) {
            return new Object[] { null, ErrorMessage.NO_NODE_FOUND };
        }
        if (remoteNode != null) {
            node().disconnect(remoteNode);
        }
        remoteNode = other;
        remotePosition = pos;
        node().connect(other);
        return new Object[] { true };
    }

    private @Nullable Node findNode(BlockPos pos) {
        Level level = host.level();
        if (level == null || !level.isLoaded(pos)) {
            return null;
        }
        var blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof SidedEnvironment sided) {
            for (Direction side : Direction.values()) {
                Node node = sided.sidedNode(side);
                if (node != null) {
                    return node;
                }
            }
            return null;
        }
        return blockEntity instanceof Environment environment ? environment.node() : null;
    }

    @Callback(doc = "function():userdata -- Test method for user-data and general value conversion.")
    public Object[] test(Context context, Arguments args) throws Exception {
        checkAccess(access);
        Map<Object, Object> v1 = new HashMap<>();
        v1.put("a", true);
        v1.put("b", "test");
        Map<Object, Object> v2 = new HashMap<>();
        v2.put(10, "zxc");
        v2.put(false, v1);
        v1.put("c", v2);
        return new Object[] { v2, new TestValue(), new DebugValues.WorldValue(level(), access) };
    }

    @Callback(doc = "function(player:string, text:string):boolean -- Sends text to the specified player's clipboard if possible.")
    public Object[] sendToClipboard(Context context, Arguments args) throws Exception {
        checkAccess(access);
        ServerPlayer player = server().getPlayerList().getPlayerByName(args.checkString(0));
        if (player == null) {
            return new Object[] { false, "no such player" };
        }
        NetworkService.sendToPlayer(player, new ClipboardPacket(args.checkString(1)));
        return new Object[] { true };
    }

    @Callback(doc = "function(address:string, data...) -- Sends data to the debug card with the specified address.")
    public Object[] sendToDebugCard(Context context, Arguments args) throws Exception {
        checkAccess(access);
        String destination = args.checkString(0);
        DebugNetwork.getEndpoint(destination).filter(endpoint -> endpoint != this).ifPresent(
                endpoint -> endpoint.receivePacket(NetworkAPIImpl.INSTANCE.newPacket(node().address(), destination, 0,
                        WakeMessageAware.rest(args, 1))));
        return new Object[0];
    }

    @Override
    public void receivePacket(Packet packet) {
        Node node = node();
        if (node == null) {
            return;
        }
        List<Object> signal = new ArrayList<>(List.of("debug_message", packet.source(), packet.port(), 0.0));
        signal.addAll(Arrays.asList(packet.data()));
        node.sendToReachable("computer.signal", signal.toArray());
    }

    @Override
    public String address() {
        Node node = node();
        return node != null && node.address() != null ? node.address() : "debug";
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node == node()) {
            DebugNetwork.add(this);
            if (remotePosition != null) {
                remoteNode = findNode(remotePosition);
                if (remoteNode != null) {
                    node.connect(remoteNode);
                } else {
                    remotePosition = null;
                }
            }
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node()) {
            DebugNetwork.remove(this);
            if (remoteNode != null) {
                remoteNode.disconnect(node);
            }
        } else if (node == remoteNode) {
            remoteNode = null;
            remotePosition = null;
        }
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        access = loadAccess(nbt);
        if (nbt.contains(TAG_REMOTE_X)) {
            remotePosition = new BlockPos(nbt.getInt(TAG_REMOTE_X), nbt.getInt(TAG_REMOTE_Y),
                    nbt.getInt(TAG_REMOTE_Z));
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        saveAccess(access, nbt);
        if (remotePosition != null) {
            nbt.putInt(TAG_REMOTE_X, remotePosition.getX());
            nbt.putInt(TAG_REMOTE_Y, remotePosition.getY());
            nbt.putInt(TAG_REMOTE_Z, remotePosition.getZ());
        }
    }

    public static @Nullable DebugCardAccess.Context loadAccess(CompoundTag nbt) {
        return nbt.contains(TAG_PLAYER) ?
                new DebugCardAccess.Context(nbt.getString(TAG_PLAYER), nbt.getString(TAG_NONCE)) : null;
    }

    public static void saveAccess(@Nullable DebugCardAccess.Context access, CompoundTag nbt) {
        if (access != null) {
            nbt.putString(TAG_PLAYER, access.player());
            nbt.putString(TAG_NONCE, access.nonce());
        } else {
            nbt.remove(TAG_PLAYER);
            nbt.remove(TAG_NONCE);
        }
    }

    // ----------------------------------------------------------------------- //

    public static class TestValue extends AbstractValue {

        private String value = "hello";

        @Override
        public Object apply(Context context, Arguments arguments) {
            OpenComputers.log().info("TestValue.apply({})", Arrays.toString(arguments.toArray()));
            return value;
        }

        @Override
        public void unapply(Context context, Arguments arguments) {
            OpenComputers.log().info("TestValue.unapply({})", Arrays.toString(arguments.toArray()));
            value = arguments.checkString(1);
        }

        @Override
        public Object[] call(Context context, Arguments arguments) {
            OpenComputers.log().info("TestValue.call({})", Arrays.toString(arguments.toArray()));
            return arguments.toArray();
        }

        @Override
        public void dispose(Context context) {
            super.dispose(context);
            OpenComputers.log().info("TestValue.dispose()");
        }

        @Override
        public void load(CompoundTag nbt) {
            super.load(nbt);
            value = nbt.getString("value");
        }

        @Override
        public void save(CompoundTag nbt) {
            super.save(nbt);
            nbt.putString("value", value);
        }
    }
}
