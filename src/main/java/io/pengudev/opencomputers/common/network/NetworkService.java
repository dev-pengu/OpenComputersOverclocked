package io.pengudev.opencomputers.common.network;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.network.packet.AnalyzePacket;
import io.pengudev.opencomputers.common.network.packet.BeepPacket;
import io.pengudev.opencomputers.common.network.packet.BlockActivityPacket;
import io.pengudev.opencomputers.common.network.packet.ClipboardPacket;
import io.pengudev.opencomputers.common.network.packet.ComputerPowerPacket;
import io.pengudev.opencomputers.common.network.packet.ComputerUsersPacket;
import io.pengudev.opencomputers.common.network.packet.FileSystemActivityPacket;
import io.pengudev.opencomputers.common.network.packet.HologramStatePacket;
import io.pengudev.opencomputers.common.network.packet.HologramVolumePacket;
import io.pengudev.opencomputers.common.network.packet.NanomachinesInputsPacket;
import io.pengudev.opencomputers.common.network.packet.NanomachinesPowerPacket;
import io.pengudev.opencomputers.common.network.packet.NanomachinesSyncPacket;
import io.pengudev.opencomputers.common.network.packet.NetworkActivityPacket;
import io.pengudev.opencomputers.common.network.packet.OpenManualPacket;
import io.pengudev.opencomputers.common.network.packet.OwnPetVisibilityPacket;
import io.pengudev.opencomputers.common.network.packet.PetVisibilityPacket;
import io.pengudev.opencomputers.common.network.packet.RackMappingPacket;
import io.pengudev.opencomputers.common.network.packet.RackRelayPacket;
import io.pengudev.opencomputers.common.network.packet.RecipeSetPacket;
import io.pengudev.opencomputers.common.network.packet.ScreenInputPacket;
import io.pengudev.opencomputers.common.network.packet.ServerPowerPacket;
import io.pengudev.opencomputers.common.network.packet.TerminalClosePacket;
import io.pengudev.opencomputers.common.network.packet.TerminalOpenPacket;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;
import io.pengudev.opencomputers.common.network.packet.WaypointLabelPacket;
import io.pengudev.opencomputers.common.network.packet.WirelessNetworkDebugPacket;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import io.netty.buffer.Unpooled;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Optional;
import java.util.function.Function;

public class NetworkService {

    private static final String PROTOCOL_VERSION = "1.0.0";
    private static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(Constants.resource("network"),
            () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);

    private static int nextPacketId = 0;

    private static final Logger PROFILING_LOG = LogManager.getLogger(Constants.MOD_ID + "-Packets");

    /** Whether sent packets are logged with their size ({@code /oc_profileNetwork}). */
    private static volatile boolean profiling;

    public static boolean isProfiling() {
        return profiling;
    }

    public static void setProfiling(boolean enabled) {
        profiling = enabled;
    }

    /** Logs the packet and its encoded size (before Minecraft's compression), if profiling is on. */
    private static void profile(NetPacket packet, String target) {
        if (!profiling) {
            return;
        }
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.encode(buffer);
            PROFILING_LOG.info("Sending: {} @ {} bytes to {}.", packet.getClass().getSimpleName(),
                    buffer.readableBytes(), target);
        } finally {
            buffer.release();
        }
    }

    public static void sendToServer(NetPacket packet) {
        profile(packet, "server");
        INSTANCE.sendToServer(packet);
    }

    public static void sendToPlayersInLevel(ResourceKey<Level> level, NetPacket packet) {
        profile(packet, "players in " + level.location());
        INSTANCE.send(PacketDistributor.DIMENSION.with(() -> level), packet);
    }

    public static void sendToPlayersNearPoint(PacketDistributor.TargetPoint point, NetPacket packet) {
        profile(packet, "players near a point");
        INSTANCE.send(PacketDistributor.NEAR.with(() -> point), packet);
    }

    public static void sendToAllPlayersTrackingEntity(Entity entity, boolean includeSelf, NetPacket packet) {
        profile(packet, "players tracking " + entity);
        INSTANCE.send(includeSelf ? PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity) :
                PacketDistributor.TRACKING_ENTITY.with(() -> entity), packet);
    }

    public static void sendToAllPlayersTrackingChunk(LevelChunk chunk, NetPacket packet) {
        profile(packet, "players tracking chunk " + chunk.getPos() + " in " + chunk.getLevel().dimension().location());
        INSTANCE.send(PacketDistributor.TRACKING_CHUNK.with(() -> chunk), packet);
    }

    public static void sendToAll(NetPacket packet) {
        profile(packet, "all players");
        INSTANCE.send(PacketDistributor.ALL.noArg(), packet);
    }

    public static void sendToPlayer(ServerPlayer player, NetPacket packet) {
        profile(packet, player.getScoreboardName());
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void reply(NetworkEvent.Context context, NetPacket packet) {
        profile(packet, "reply");
        INSTANCE.reply(packet, context);
    }

    public interface NetPacket {

        void encode(FriendlyByteBuf buffer);

        void execute(NetworkEvent.Context context);
    }

    public static <T extends NetPacket> void register(Class<T> clazz, Function<FriendlyByteBuf, T> decode,
                                                      NetworkDirection direction) {
        INSTANCE.registerMessage(nextPacketId++, clazz, NetPacket::encode, decode, (msg, ctx) -> {
            ctx.get().enqueueWork(() -> msg.execute(ctx.get()));
            ctx.get().setPacketHandled(true);
        }, Optional.ofNullable(direction));
    }

    public static void init() {
        register(FileSystemActivityPacket.class, FileSystemActivityPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(TextBufferPacket.class, TextBufferPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(NetworkActivityPacket.class, NetworkActivityPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(ScreenInputPacket.class, ScreenInputPacket::decode, NetworkDirection.PLAY_TO_SERVER);
        register(ComputerPowerPacket.class, ComputerPowerPacket::decode, NetworkDirection.PLAY_TO_SERVER);
        register(ClipboardPacket.class, ClipboardPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(AnalyzePacket.class, AnalyzePacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(BlockActivityPacket.class, BlockActivityPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(RackMappingPacket.class, RackMappingPacket::decode, NetworkDirection.PLAY_TO_SERVER);
        register(RackRelayPacket.class, RackRelayPacket::decode, NetworkDirection.PLAY_TO_SERVER);
        register(ServerPowerPacket.class, ServerPowerPacket::decode, NetworkDirection.PLAY_TO_SERVER);
        register(WaypointLabelPacket.class, WaypointLabelPacket::decode, NetworkDirection.PLAY_TO_SERVER);
        register(TerminalOpenPacket.class, TerminalOpenPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(TerminalClosePacket.class, TerminalClosePacket::decode, null);
        register(HologramVolumePacket.class, HologramVolumePacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(HologramStatePacket.class, HologramStatePacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(NanomachinesSyncPacket.class, NanomachinesSyncPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(NanomachinesInputsPacket.class, NanomachinesInputsPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(NanomachinesPowerPacket.class, NanomachinesPowerPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(RecipeSetPacket.class, RecipeSetPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(OpenManualPacket.class, OpenManualPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(WirelessNetworkDebugPacket.class, WirelessNetworkDebugPacket::decode,
                NetworkDirection.PLAY_TO_CLIENT);
        register(PetVisibilityPacket.class, PetVisibilityPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(OwnPetVisibilityPacket.class, OwnPetVisibilityPacket::decode, NetworkDirection.PLAY_TO_SERVER);
        register(BeepPacket.class, BeepPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
        register(ComputerUsersPacket.class, ComputerUsersPacket::decode, NetworkDirection.PLAY_TO_CLIENT);
    }
}
