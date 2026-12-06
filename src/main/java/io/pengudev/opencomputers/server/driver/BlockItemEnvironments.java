package io.pengudev.opencomputers.server.driver;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.common.block.CaseBlock;
import io.pengudev.opencomputers.common.blockentity.AssemblerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.common.blockentity.HologramBlockEntity;
import io.pengudev.opencomputers.common.blockentity.NetSplitterBlockEntity;
import io.pengudev.opencomputers.common.blockentity.PrinterBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RelayBlockEntity;
import io.pengudev.opencomputers.common.blockentity.WaypointBlockEntity;
import io.pengudev.opencomputers.common.redstone.BundledRedstone;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.AdvancedRedstoneCard;
import io.pengudev.opencomputers.server.component.DroneComponent;
import io.pengudev.opencomputers.server.component.RedstoneCard;
import io.pengudev.opencomputers.server.component.RobotComponent;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;
import io.pengudev.opencomputers.server.machine.MachineImpl;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import org.jetbrains.annotations.Nullable;

/**
 * The environments of the mod's blocks (and drones), for the items they're placed from: what a computer sees of them
 * once placed. Only used to document them, e.g. listing their methods in recipe viewers, never to create one, as
 * they're not components as items. Item components have their drivers' providers.
 */
public final class BlockItemEnvironments implements EnvironmentProvider {

    public static final BlockItemEnvironments INSTANCE = new BlockItemEnvironments();

    private BlockItemEnvironments() {}

    @Override
    public @Nullable Class<?> getEnvironment(ItemStack stack) {
        if (stack.is(OCItems.DRONE.get())) {
            return DroneComponent.class;
        }
        if (!(stack.getItem() instanceof BlockItem item)) {
            return null;
        }
        Block block = item.getBlock();
        if (block instanceof CaseBlock || block == OCBlocks.MICROCONTROLLER.get()) {
            return MachineImpl.class;
        }
        if (block == OCBlocks.ROBOT.get()) {
            return RobotComponent.class;
        }
        if (block == OCBlocks.SCREEN_1.get() || block == OCBlocks.SCREEN_2.get()) {
            return ScreenTextBuffer.class;
        }
        if (block == OCBlocks.REDSTONE_IO.get()) {
            return BundledRedstone.isAvailable() ? AdvancedRedstoneCard.class : RedstoneCard.class;
        }
        if (block == OCBlocks.HOLOGRAM_0.get() || block == OCBlocks.HOLOGRAM_1.get()) {
            return HologramBlockEntity.class;
        }
        if (block == OCBlocks.ASSEMBLER.get()) {
            return AssemblerBlockEntity.class;
        }
        if (block == OCBlocks.PRINTER.get()) {
            return PrinterBlockEntity.class;
        }
        if (block == OCBlocks.WAYPOINT.get()) {
            return WaypointBlockEntity.class;
        }
        if (block == OCBlocks.RELAY.get()) {
            return RelayBlockEntity.class;
        }
        if (block == OCBlocks.NET_SPLITTER.get()) {
            return NetSplitterBlockEntity.class;
        }
        if (block == OCBlocks.DISK_DRIVE.get()) {
            return DiskDriveBlockEntity.class;
        }
        return null;
    }
}
