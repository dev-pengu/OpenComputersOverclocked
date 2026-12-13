package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.util.Reach;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Objects;
import java.util.UUID;

/**
 * The range check every GUI and server-bound packet that targets a block uses: the player's block reach plus some
 * padding, to the nearest point of the target.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ReachGameTests {

    private ReachGameTests() {}

    /** A small box whose nearest face is the distance in front of the player's eyes. */
    private static AABB boxAt(Player player, double distance) {
        Vec3 eye = player.getEyePosition();
        return new AABB(eye.x + distance, eye.y - 0.25, eye.z - 0.25, eye.x + distance + 0.5, eye.y + 0.25,
                eye.z + 0.25);
    }

    @GameTest(template = "empty")
    public static void reachesUpToReachPlusPadding(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        double range = player.getBlockReach() + Reach.PADDING;

        helper.assertTrue(Reach.canReach(player, boxAt(player, range - 0.1)), "just inside the range");
        helper.assertFalse(Reach.canReach(player, boxAt(player, range + 0.1)), "just outside the range");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reachGearExtendsTheRange(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        AABB box = boxAt(player, player.getBlockReach() + Reach.PADDING + 2);
        helper.assertFalse(Reach.canReach(player, box), "out of reach without gear");

        Objects.requireNonNull(player.getAttribute(ForgeMod.BLOCK_REACH.get())).addTransientModifier(
                new AttributeModifier(UUID.randomUUID(), "test reach", 4, AttributeModifier.Operation.ADDITION));
        helper.assertTrue(Reach.canReach(player, box), "in reach with gear");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void multiblocksAreMeasuredFromTheirNearestBlock(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        double range = player.getBlockReach() + Reach.PADDING;
        // Like a wide screen whose origin is out of range while its near end is right in front of the player.
        AABB near = boxAt(player, 1);
        AABB wide = near.minmax(boxAt(player, range + 5));

        helper.assertFalse(Reach.canReach(player, boxAt(player, range + 5)), "the far end alone is out of range");
        helper.assertTrue(Reach.canReach(player, wide), "the whole multiblock is in range");
        helper.succeed();
    }
}
