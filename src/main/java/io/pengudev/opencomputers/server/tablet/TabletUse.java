package io.pengudev.opencomputers.server.tablet;

import io.pengudev.opencomputers.api.internal.Tablet;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Message;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

/**
 * A player held a tablet's use button on a block: the {@code tablet.use} message its computer sends its components,
 * which add what they learn about the block to {@link #data}. If anything was added, the computer gets a
 * {@code tablet_use} signal with it.
 */
public record TabletUse(CompoundTag data, ItemStack stack, Player player, BlockHitResult hit) {

    public static final String MESSAGE = "tablet.use";

    public BlockPos pos() {
        return hit.getBlockPos();
    }

    public Direction side() {
        return hit.getDirection();
    }

    public static @Nullable TabletUse of(Message message) {
        if (!MESSAGE.equals(message.name()) || message.source() == null ||
                !(message.source().host() instanceof Machine machine) || !(machine.host() instanceof Tablet) ||
                message.data().length != 1 || !(message.data()[0] instanceof TabletUse use)) {
            return null;
        }
        return use;
    }
}
