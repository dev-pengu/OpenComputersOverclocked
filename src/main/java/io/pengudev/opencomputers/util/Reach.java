package io.pengudev.opencomputers.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Reach {

    /** How far beyond their reach players may be while a GUI stays open. */
    public static final double PADDING = 3;

    public static boolean canReach(Player player, BlockPos pos) {
        return canReach(player, new AABB(pos));
    }

    public static boolean canReach(Player player, Entity entity) {
        return canReach(player, entity.getBoundingBox());
    }

    public static boolean canReach(Player player, AABB box) {
        double reach = player.getBlockReach() + PADDING;
        return box.distanceToSqr(player.getEyePosition()) <= reach * reach;
    }
}
