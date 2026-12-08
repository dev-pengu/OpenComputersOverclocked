package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.ComputerUsersPacket;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The users of a computer block (case or robot) as known on clients, so clients can make the same ownership checks
 * as the server, like whether a player may break the block. The server sends the initial list in the block
 * entity's update tag and changes in a {@link ComputerUsersPacket}.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ComputerUsers {

    private static final String TAG_USERS = "oc:users";

    /** A machine host told when its machine's users changed, at most once a second, to sync them to clients. */
    public interface Host {

        void onUsersChanged();
    }

    /** A block entity hosting a computer whose users are synced to clients. */
    public interface Holder {

        /** The client's copy of the users. */
        ComputerUsers users();

        /** The computer, on the server. */
        @Nullable
        Machine machine();

        /** Whether the player may use the computer: the machine decides on the server, the synced list on clients. */
        default boolean canInteract(Level level, Player player) {
            if (level.isClientSide()) {
                return users().allows(player);
            }
            Machine machine = machine();
            return machine == null || machine.canInteract(player.getName().getString());
        }
    }

    private List<String> users = List.of();

    public void set(List<String> users) {
        this.users = List.copyOf(users);
    }

    /**
     * Mirrors {@link Machine#canInteract} on clients. Clients can't tell whether the server treats the player as an
     * operator, so their own permission level stands in for that.
     */
    public boolean allows(Player player) {
        return users.isEmpty() || users.contains(player.getName().getString()) || player.hasPermissions(2);
    }

    public void load(CompoundTag tag) {
        ListTag list = tag.getList(TAG_USERS, Tag.TAG_STRING);
        List<String> loaded = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            loaded.add(list.getString(i));
        }
        set(loaded);
    }

    /** Writes the machine's users, as clients should see them, into an update tag. */
    public static void save(CompoundTag tag, @Nullable Machine machine) {
        ListTag list = new ListTag();
        for (String user : forClients(machine)) {
            list.add(StringTag.valueOf(user));
        }
        tag.put(TAG_USERS, list);
    }

    /** The users clients should know of: none when computers can't be owned, so clients allow everyone. */
    public static List<String> forClients(@Nullable Machine machine) {
        if (machine == null || !ConfigModules.get(ComputerConfig.class).canComputersBeOwned) {
            return List.of();
        }
        return List.of(machine.users());
    }

    /** Tells the players tracking the block about the machine's changed users. */
    public static void send(Level level, BlockPos pos, Machine machine) {
        if (level != null && !level.isClientSide() && level.isLoaded(pos)) {
            NetworkService.sendToAllPlayersTrackingChunk(
                    level.getChunkAt(pos), new ComputerUsersPacket(pos.immutable(), forClients(machine)));
        }
    }

    // ----------------------------------------------------------------------- //

    /**
     * Whether the player may break the computer block: only users may break cases, and only users in creative mode
     * may break creative cases and robots. Checked on both sides, so clients don't predict a break the server
     * refuses.
     */
    public static boolean canBreak(Level level, @Nullable BlockEntity blockEntity, Player player) {
        if (blockEntity instanceof CaseBlockEntity computer) {
            return (!computer.isCreative() || player.isCreative()) && computer.canInteract(level, player);
        }
        if (blockEntity instanceof RobotBlockEntity robot && robot.robot().isCreative()) {
            return player.isCreative() && robot.canInteract(level, player);
        }
        return true;
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent e) {
        if (e.getLevel() instanceof Level level &&
                !canBreak(level, level.getBlockEntity(e.getPos()), e.getPlayer())) {
            e.setCanceled(true);
        }
    }
}
