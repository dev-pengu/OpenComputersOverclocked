package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.item.AnalyzerItem;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.integration.probe.BlockProbe;
import io.pengudev.opencomputers.integration.probe.BlockProbe.Kind;
import io.pengudev.opencomputers.integration.probe.BlockProbe.Line;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** The probe overlay lines (Jade, The One Probe), here the rack's: per slot looked at, like the analyzer. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BlockProbeGameTests {

    private BlockProbeGameTests() {}

    private static boolean has(List<Line> lines, String key) {
        return lines.stream().anyMatch(line -> line.text().getContents() instanceof TranslatableContents t &&
                t.getKey().equals(key));
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void rackShowsSlotLookedAt(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, OCBlocks.RACK.get());
        BlockPos pos = helper.absolutePos(relative);
        RackBlockEntity rack = (RackBlockEntity) helper.getLevel().getBlockEntity(pos);
        rack.setItem(0, new ItemStack(OCItems.SERVER_0.get()));
        helper.runAfterDelay(5, () -> {
            Direction front = rack.facing();
            Vec3 face = Vec3.atCenterOf(pos).relative(front, 0.5);
            // Slot 0 is the top one, slot 3 the bottom one, which is empty.
            List<Line> top = BlockProbe.lines(helper.getLevel(), pos, front,
                    new Vec3(face.x, pos.getY() + 13.5 / 16, face.z));
            List<Line> bottom = BlockProbe.lines(helper.getLevel(), pos, front,
                    new Vec3(face.x, pos.getY() + 2.5 / 16, face.z));
            helper.assertTrue(has(top, BlockProbe.RACK_SLOT), "no slot line: " + top);
            helper.assertTrue(top.stream().anyMatch(line -> line.kind() == Kind.ADDRESS), "no server address: " + top);
            helper.assertTrue(!has(bottom, BlockProbe.RACK_SLOT), "empty slot shown: " + bottom);
            helper.assertTrue(!has(bottom, AnalyzerItem.ADDRESS), "address for empty slot: " + bottom);
            helper.succeed();
        });
    }
}
