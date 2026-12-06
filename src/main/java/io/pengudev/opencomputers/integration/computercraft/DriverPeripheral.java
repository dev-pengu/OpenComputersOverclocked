package io.pengudev.opencomputers.integration.computercraft;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.network.BlacklistedPeripheral;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.registries.ForgeRegistries;

import dan200.computercraft.api.peripheral.IPeripheral;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * Makes the ComputerCraft peripherals next to adapters components, unless the block is an OC component already
 * or driven by another integration ({@link PeripheralExclusions}; no duplicates), is blacklisted, or the peripheral is
 * one of CC's generic ones and those aren't allowed.
 */
final class DriverPeripheral implements SidedBlock {

    static final DriverPeripheral INSTANCE = new DriverPeripheral();

    private DriverPeripheral() {}

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        return find(level, pos, side) != null;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        IPeripheral peripheral = find(level, pos, side);
        return peripheral == null ? null : new PeripheralEnvironment(peripheral, (ServerLevel) level, pos);
    }

    private static @Nullable IPeripheral find(Level level, BlockPos pos, Direction side) {
        if (!(level instanceof ServerLevel server)) {
            return null;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null || blockEntity instanceof Environment || blockEntity instanceof SidedEnvironment ||
                isBlacklisted(blockEntity) || isBlacklisted(level, pos) ||
                PeripheralExclusions.isExcluded(blockEntity)) {
            return null;
        }
        try {
            IPeripheral peripheral = CCInternals.peripheralAt(server, pos, side);
            if (peripheral == null || isBlacklisted(peripheral) || CCInternals.isGeneric(peripheral) &&
                    !ConfigModules.get(IntegrationConfig.class).allowGenericPeripherals) {
                return null;
            }
            return peripheral;
        } catch (RuntimeException e) {
            OpenComputers.log().warn("Error accessing ComputerCraft peripheral at {}.", pos, e);
            return null;
        }
    }

    private static boolean isBlacklisted(Object thing) {
        return thing instanceof BlacklistedPeripheral blacklisted && blacklisted.isPeripheralBlacklisted();
    }

    private static boolean isBlacklisted(Level level, BlockPos pos) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos).getBlock());
        return id != null && Arrays.asList(ConfigModules.get(IntegrationConfig.class).peripheralBlacklist)
                .contains(id.toString());
    }
}
