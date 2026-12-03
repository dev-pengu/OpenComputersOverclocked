package io.pengudev.opencomputers.client.model;

import io.pengudev.opencomputers.common.block.CableBlock;
import io.pengudev.opencomputers.common.blockentity.CableBlockEntity;
import io.pengudev.opencomputers.common.facade.FacadeSet;
import io.pengudev.opencomputers.common.registry.OCBlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The cable's block model with its facades: the cable as usual, its arms reaching out to every facade (so a facade
 * on an end is held by the cable), and each facade's block clipped to its slab ({@link FacadeQuads}). Glass and other
 * cutout or translucent blocks are drawn in their own render layer. Without facades, it's just the cable.
 */
public final class FacadedCableModel extends BakedModelWrapper<BakedModel> {

    /** Tint colors of the facades' blocks at the cable, by side and tint index; see {@link #getModelData}. */
    private static final ModelProperty<int[][]> TINTS = new ModelProperty<>();
    private static final int TINT_INDICES = 4;

    private FacadedCableModel(BakedModel cable) {
        super(cable);
    }

    /** Wraps the cable's block models. */
    public static void install(ModelEvent.ModifyBakingResult event) {
        Map<ResourceLocation, BakedModel> models = event.getModels();
        Map<BakedModel, BakedModel> wrapped = new IdentityHashMap<>();
        for (BlockState state : OCBlocks.CABLE.get().getStateDefinition().getPossibleStates()) {
            ResourceLocation location = BlockModelShaper.stateToModelLocation(state);
            BakedModel model = models.get(location);
            if (model != null && !(model instanceof FacadedCableModel)) {
                models.put(location, wrapped.computeIfAbsent(model, FacadedCableModel::new));
            }
        }
    }

    /** Forgets cached facade quads. After every model bake. */
    public static void onBakingCompleted(ModelEvent.BakingCompleted event) {
        FacadeQuads.clear();
    }

    @Override
    public @NotNull ModelData getModelData(@NotNull BlockAndTintGetter level, @NotNull BlockPos pos,
                                           @NotNull BlockState state, @NotNull ModelData data) {
        data = super.getModelData(level, pos, state, data);
        FacadeSet facades = data.get(CableBlockEntity.FACADES);
        if (facades == null || facades.isEmpty()) {
            return data;
        }
        var colors = Minecraft.getInstance().getBlockColors();
        int[][] tints = new int[6][];
        for (Direction side : Direction.values()) {
            BlockState facade = facades.get(side);
            if (facade != null) {
                int[] tint = new int[TINT_INDICES];
                for (int index = 0; index < tint.length; index++) {
                    tint[index] = colors.getColor(facade, level, pos, index);
                }
                tints[side.get3DDataValue()] = tint;
            }
        }
        return data.derive().with(TINTS, tints).build();
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                             @NotNull RandomSource rand, @NotNull ModelData data,
                                             @Nullable RenderType renderType) {
        FacadeSet facades = data.get(CableBlockEntity.FACADES);
        if (state == null || facades == null || facades.isEmpty() || !state.hasProperty(CableBlock.COLOR)) {
            return super.getQuads(state, side, rand, data, renderType);
        }
        List<BakedQuad> quads = new ArrayList<>();
        if (renderType == null || super.getRenderTypes(state, rand, data).contains(renderType)) {
            BlockState reaching = state;
            for (Direction facadeSide : Direction.values()) {
                if (facades.get(facadeSide) != null) {
                    reaching = reaching.setValue(CableBlock.CONNECTIONS.get(facadeSide), true);
                }
            }
            for (BakedQuad quad : super.getQuads(reaching, side, rand, ModelData.EMPTY, renderType)) {
                // The ends of arms are flush with the facade's front: it hides them, and they'd z-fight.
                Direction facing = quad.getDirection();
                if (facades.get(facing) == null || !FacadeQuads.onBoundary(quad, facing)) {
                    quads.add(quad);
                }
            }
        }
        int[][] tints = data.get(TINTS);
        int cull = side == null ? FacadeQuads.NO_CULL : side.get3DDataValue();
        for (Direction facadeSide : Direction.values()) {
            BlockState facade = facades.get(facadeSide);
            if (facade == null || renderType != null && !FacadeQuads.model(facade)
                    .getRenderTypes(facade, FacadeQuads.random(), ModelData.EMPTY).contains(renderType)) {
                continue;
            }
            int[] tint = tints == null ? null : tints[facadeSide.get3DDataValue()];
            for (BakedQuad quad : FacadeQuads.get(facade, facadeSide, FacadeQuads.trim(facadeSide, facades.mask()),
                    renderType)[cull]) {
                int index = quad.getTintIndex();
                quads.add(index < 0 ? quad : FacadeQuads.tinted(quad,
                        tint != null && index < tint.length ? tint[index] : -1));
            }
        }
        return quads;
    }

    @Override
    public @NotNull ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand,
                                                      @NotNull ModelData data) {
        ChunkRenderTypeSet types = super.getRenderTypes(state, rand, data);
        FacadeSet facades = data.get(CableBlockEntity.FACADES);
        if (facades == null || facades.isEmpty()) {
            return types;
        }
        for (Direction side : Direction.values()) {
            BlockState facade = facades.get(side);
            if (facade != null) {
                types = ChunkRenderTypeSet.union(types, FacadeQuads.model(facade)
                        .getRenderTypes(facade, FacadeQuads.random(), ModelData.EMPTY));
            }
        }
        return types;
    }
}
