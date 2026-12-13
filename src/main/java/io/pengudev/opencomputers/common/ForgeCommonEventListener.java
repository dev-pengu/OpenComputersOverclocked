package io.pengudev.opencomputers.common;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.event.FileSystemAccessEvent;
import io.pengudev.opencomputers.api.event.NetworkActivityEvent;
import io.pengudev.opencomputers.common.blockentity.CableBlockEntity;
import io.pengudev.opencomputers.common.blockentity.ComputerUsers;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.facade.Facades;
import io.pengudev.opencomputers.common.item.AnalyzerItem;
import io.pengudev.opencomputers.common.item.FloppyDiskItem;
import io.pengudev.opencomputers.common.loot.LootDisks;
import io.pengudev.opencomputers.common.registry.OCCommands;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.server.SaveHandler;
import io.pengudev.opencomputers.server.chunkloading.ChunkloaderTickets;
import io.pengudev.opencomputers.server.component.DiskDriveMountable;
import io.pengudev.opencomputers.server.component.RackServer;
import io.pengudev.opencomputers.server.component.TerminalServer;
import io.pengudev.opencomputers.server.fs.BufferedFileSystem;
import io.pengudev.opencomputers.server.internet.InternetFilter;
import io.pengudev.opencomputers.server.machine.Callbacks;
import io.pengudev.opencomputers.server.navigation.Waypoints;
import io.pengudev.opencomputers.server.network.QuantumNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ForgeCommonEventListener {

    @SubscribeEvent
    public static void registerCommand(RegisterCommandsEvent event) {
        OCCommands.register(event.getDispatcher(), event.getBuildContext());
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        InternetFilter.warnOnServerStart(event.getServer().isDedicatedServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        // Hard drives and external state save in the background; make sure everything is on disk before the server
        // is gone.
        BufferedFileSystem.awaitPendingSaves();
        SaveHandler.INSTANCE.awaitPendingSaves();
        // Config changes may influence which callbacks are enabled, so re-scan them for the next server.
        Callbacks.clear();
        LootDisks.clearCache();
        TerminalServer.clear();
        QuantumNetwork.clear();
        Waypoints.clear();
        ChunkloaderTickets.clear();
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener((ResourceManagerReloadListener) manager -> LootDisks.clearCache());
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        AnalyzerItem.onEntityInteract(event);
    }

    @SubscribeEvent
    public static void onRackRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().getBlockEntity(e.getPos()) instanceof RackBlockEntity rack) {
            int slot = rack.slotAt(e.getHitVec().getDirection(), e.getHitVec().getLocation());
            if (slot >= 0 && !rack.getItem(slot).isEmpty()) {
                e.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.ALLOW);
            }
        }
    }

    @SubscribeEvent
    public static void onDiskDriveRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        if (e.getEntity().isShiftKeyDown() && !(e.getItemStack().getItem() instanceof FloppyDiskItem) &&
                e.getLevel().getBlockEntity(e.getPos()) instanceof DiskDriveBlockEntity drive &&
                drive.canPlaceItem(0, e.getItemStack())) {
            e.setUseBlock(Event.Result.ALLOW);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        Facades.Held held = Facades.held(event.getItemStack());
        if (held != null && held.ae2() && event.getFace() != null) {
            InteractionResult result = Facades.place(level, pos, event.getFace(), player, event.getItemStack(), held);
            if (result != InteractionResult.PASS) {
                event.setCanceled(true);
                event.setCancellationResult(result);
            }
            return;
        }
        if (!player.isShiftKeyDown() || !Wrenches.isWrench(event.getItemStack()) ||
                !(level.getBlockEntity(pos) instanceof CableBlockEntity cable)) {
            return;
        }
        BlockHitResult hit = event.getHitVec();
        Direction side = Facades.hitSide(cable.facades(), hit.getLocation().subtract(Vec3.atLowerCornerOf(pos)),
                hit.getDirection());
        if (side == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        if (level.isClientSide() || !level.mayInteract(player, pos)) {
            return;
        }
        BlockState facade = cable.facades().get(side);
        ItemStack stack = Facades.stack(cable.facades(), side);
        cable.setFacade(side, null);
        if (!player.getInventory().add(stack)) {
            Block.popResourceFromFace(level, pos, side, stack);
        }
        SoundType sound = facade.getSoundType(level, pos, player);
        level.playSound(null, pos, sound.getBreakSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2,
                sound.getPitch() * 0.8f);
        Wrenches.used(player, event.getItemStack(), pos);
    }

    @SubscribeEvent
    public static void onBlockBreakProtectOwnership(BlockEvent.BreakEvent e) {
        if (e.getLevel() instanceof Level level &&
                !ComputerUsers.canBreak(level, level.getBlockEntity(e.getPos()), e.getPlayer())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRackFileSystemAccess(FileSystemAccessEvent.Server e) {
        if (e.getBlockEntity() instanceof RackBlockEntity rack && e.getNode() != null) {
            for (int slot = 0; slot < RackBlockEntity.SLOTS; slot++) {
                if (rack.getMountable(slot) instanceof RackServer server &&
                        server.componentSlot(e.getNode().address()) >= 0) {
                    server.lastFileSystemAccess = System.currentTimeMillis();
                    rack.markChanged(slot);
                } else if (rack.getMountable(slot) instanceof DiskDriveMountable drive && drive.isFloppy(e.getNode())) {
                    drive.lastAccess = System.currentTimeMillis();
                    rack.markChanged(slot);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRackNetworkActivity(NetworkActivityEvent.Server e) {
        if (e.getBlockEntity() instanceof RackBlockEntity rack && e.getNode() != null) {
            for (int slot = 0; slot < RackBlockEntity.SLOTS; slot++) {
                if (rack.getMountable(slot) instanceof RackServer server &&
                        server.componentSlot(e.getNode().address()) >= 0) {
                    server.lastNetworkActivity = System.currentTimeMillis();
                    rack.markChanged(slot);
                }
            }
        }
    }
}
