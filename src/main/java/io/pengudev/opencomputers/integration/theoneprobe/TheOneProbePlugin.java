package io.pengudev.opencomputers.integration.theoneprobe;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.integration.probe.BlockProbe;
import io.pengudev.opencomputers.integration.probe.BlockProbe.Line;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import mcjty.theoneprobe.api.IProbeHitData;
import mcjty.theoneprobe.api.IProbeInfo;
import mcjty.theoneprobe.api.IProbeInfoProvider;
import mcjty.theoneprobe.api.ITheOneProbe;
import mcjty.theoneprobe.api.ProbeMode;

import java.util.function.Function;

/**
 * The One Probe integration, see {@link BlockProbe}. Handed to TOP through its {@code getTheOneProbe} IMC message;
 * TOP calls providers on the server, so the lines are gathered right there.
 */
public class TheOneProbePlugin implements Function<ITheOneProbe, Void> {

    public static final String IMC_METHOD = "getTheOneProbe";

    @Override
    public Void apply(ITheOneProbe probe) {
        probe.registerProvider(new Provider());
        return null;
    }

    private static final class Provider implements IProbeInfoProvider {

        private static final ResourceLocation ID = Constants.resource("block_info");

        @Override
        public ResourceLocation getID() {
            return ID;
        }

        @Override
        public void addProbeInfo(ProbeMode mode, IProbeInfo info, Player player, Level level, BlockState state,
                                 IProbeHitData data) {
            for (Line line : BlockProbe.lines(level, data.getPos(), data.getSideHit(), data.getHitVec())) {
                if (line.isProgress()) {
                    info.progress(Math.round(line.progress() * 100), 100,
                            info.defaultProgressStyle().showText(false));
                }
                info.text(line.text());
            }
        }
    }
}
