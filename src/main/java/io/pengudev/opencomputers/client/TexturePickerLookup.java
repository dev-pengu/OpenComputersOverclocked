package io.pengudev.opencomputers.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Finds the texture of the face of a block the texture picker was used on: of the first quad of its model facing
 * that way, else its particle texture.
 */
public final class TexturePickerLookup {

    private TexturePickerLookup() {}

    public static @Nullable ResourceLocation find(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return null;
        }
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        ModelData data = level.getModelDataManager() == null ? ModelData.EMPTY :
                level.getModelDataManager().getAt(pos);
        if (data == null) {
            data = ModelData.EMPTY;
        }
        data = model.getModelData(level, pos, state, data);
        RandomSource random = RandomSource.create(state.getSeed(pos));
        List<BakedQuad> quads = model.getQuads(state, face, random, data, null);
        if (quads.isEmpty()) {
            random.setSeed(state.getSeed(pos));
            quads = model.getQuads(state, null, random, data, null).stream()
                    .filter(quad -> quad.getDirection() == face).toList();
        }
        if (!quads.isEmpty()) {
            return quads.get(0).getSprite().contents().name();
        }
        var particle = model.getParticleIcon(data);
        return particle == null ? null : particle.contents().name();
    }
}
