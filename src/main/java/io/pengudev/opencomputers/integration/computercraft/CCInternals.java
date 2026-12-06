package io.pengudev.opencomputers.integration.computercraft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import dan200.computercraft.api.media.IMedia;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.core.asm.LuaMethodSupplier;
import dan200.computercraft.core.methods.LuaMethod;
import dan200.computercraft.core.methods.MethodSupplier;
import dan200.computercraft.core.methods.PeripheralMethod;
import dan200.computercraft.impl.MediaProviders;
import dan200.computercraft.impl.Peripherals;
import dan200.computercraft.shared.computer.core.ServerContext;
import dan200.computercraft.shared.peripheral.generic.GenericPeripheral;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * The parts of CC: Tweaked that aren't in its API: finding the peripheral at a position, the media an item is, and
 * the methods of peripherals and of the objects their methods return. These are what CC's own {@code peripheral} API
 * uses. Kept here, so a change in CC only needs fixing in one place.
 */
final class CCInternals {

    private CCInternals() {}

    private static @Nullable MethodSupplier<LuaMethod> luaMethods;

    /**
     * The media the stack is, through CC's media providers
     */
    static @Nullable IMedia media(ItemStack stack) {
        return MediaProviders.get(stack);
    }

    /** The peripheral the block offers on the side, if any. */
    static @Nullable IPeripheral peripheralAt(ServerLevel level, BlockPos pos, Direction side) {
        return Peripherals.getPeripheral(level, pos, side, () -> {});
    }

    /**
     * Whether it's one of CC's generic peripherals, which it makes for any block with an inventory, tank or energy
     * storage, instead of one the block itself offers.
     */
    static boolean isGeneric(IPeripheral peripheral) {
        return peripheral instanceof GenericPeripheral;
    }

    /** The methods of the peripheral, including the generic ones (inventory, tank, ...), by name. */
    static Map<String, PeripheralMethod> peripheralMethods(MinecraftServer server, IPeripheral peripheral) {
        return ServerContext.get(server).peripheralMethods().getSelfMethods(peripheral);
    }

    /** The methods of an object a method returned, like a file handle, by name. Empty if it's just data. */
    static Map<String, LuaMethod> luaMethods(Object value) {
        MethodSupplier<LuaMethod> supplier = luaMethods;
        if (supplier == null) {
            supplier = luaMethods = LuaMethodSupplier.create(List.of());
        }
        return supplier.getSelfMethods(value);
    }
}
