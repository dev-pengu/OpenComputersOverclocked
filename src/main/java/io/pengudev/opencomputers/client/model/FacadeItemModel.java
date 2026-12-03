package io.pengudev.opencomputers.client.model;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.item.FacadeItem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.IDynamicBakedModel;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The facade item's model ({@code "loader": "open_computers_rebooted:facade"}): its block cut down to a north facade
 * slab, like AE2's. One model per block, made when first drawn, until the next resource reload.
 */
public final class FacadeItemModel {

    public static final ResourceLocation LOADER = Constants.resource("facade");
    private static final BlockState FALLBACK = Blocks.GLASS.defaultBlockState();

    private static final Map<BlockState, BakedModel> MODELS = new ConcurrentHashMap<>();

    private FacadeItemModel() {}

    public static void registerLoader(ModelEvent.RegisterGeometryLoaders e) {
        e.register(LOADER.getPath(), Loader.INSTANCE);
    }

    public static void onBakingCompleted(ModelEvent.BakingCompleted e) {
        MODELS.clear();
    }

    private static final class Dispatcher implements IDynamicBakedModel {

        private final boolean ambientOcclusion;
        private final ItemTransforms transforms;
        private final ItemOverrides overrides = new ItemOverrides() {

            @Override
            public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level,
                                      @Nullable LivingEntity entity, int seed) {
                BlockState facade = FacadeItem.facade(stack);
                return MODELS.computeIfAbsent(facade == null ? FALLBACK : facade, Slab::new);
            }
        };

        Dispatcher(IGeometryBakingContext context) {
            this.ambientOcclusion = context.useAmbientOcclusion();
            this.transforms = context.getTransforms();
        }

        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                                 @NotNull RandomSource rand, @NotNull ModelData data,
                                                 @Nullable RenderType renderType) {
            return List.of();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return ambientOcclusion;
        }

        @Override
        public boolean isGui3d() {
            return true;
        }

        @Override
        public boolean usesBlockLight() {
            return true;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return FacadeQuads.model(FALLBACK).getParticleIcon(ModelData.EMPTY);
        }

        @Override
        public ItemTransforms getTransforms() {
            return transforms;
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }

        private final class Slab implements IDynamicBakedModel {

            private final BlockState facade;
            private final List<BakedQuad>[] quads;
            private final List<RenderType> renderTypes;
            private final List<RenderType> fabulousRenderTypes;

            @SuppressWarnings("unchecked")
            Slab(BlockState facade) {
                this.facade = facade;
                List<BakedQuad>[] source = FacadeQuads.get(facade, Direction.NORTH, 0, null);
                var colors = Minecraft.getInstance().getItemColors();
                ItemStack block = new ItemStack(facade.getBlock());
                this.quads = new List[source.length];
                for (int i = 0; i < source.length; i++) {
                    List<BakedQuad> tinted = new ArrayList<>(source[i].size());
                    for (BakedQuad quad : source[i]) {
                        tinted.add(quad.getTintIndex() < 0 ? quad :
                                FacadeQuads.tinted(quad, colors.getColor(block, quad.getTintIndex())));
                    }
                    quads[i] = List.copyOf(tinted);
                }
                ChunkRenderTypeSet chunkTypes = FacadeQuads.model(facade)
                        .getRenderTypes(facade, FacadeQuads.random(), ModelData.EMPTY);
                RenderType chunkType = chunkTypes.contains(RenderType.translucent()) ? RenderType.translucent() :
                        RenderType.cutout();
                this.renderTypes = List.of(RenderTypeHelper.getEntityRenderType(chunkType, false));
                this.fabulousRenderTypes = List.of(RenderTypeHelper.getEntityRenderType(chunkType, true));
            }

            @Override
            public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                                     @NotNull RandomSource rand, @NotNull ModelData data,
                                                     @Nullable RenderType renderType) {
                return quads[side == null ? FacadeQuads.NO_CULL : side.get3DDataValue()];
            }

            @Override
            public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
                return fabulous ? fabulousRenderTypes : renderTypes;
            }

            @Override
            public boolean useAmbientOcclusion() {
                return ambientOcclusion;
            }

            @Override
            public boolean isGui3d() {
                return true;
            }

            @Override
            public boolean usesBlockLight() {
                return true;
            }

            @Override
            public boolean isCustomRenderer() {
                return false;
            }

            @Override
            public TextureAtlasSprite getParticleIcon() {
                return FacadeQuads.model(facade).getParticleIcon(ModelData.EMPTY);
            }

            @Override
            public ItemTransforms getTransforms() {
                return transforms;
            }

            @Override
            public ItemOverrides getOverrides() {
                return ItemOverrides.EMPTY;
            }
        }
    }

    private enum Loader implements IGeometryLoader<Geometry> {

        INSTANCE;

        @Override
        public Geometry read(JsonObject json, JsonDeserializationContext context) {
            return Geometry.INSTANCE;
        }
    }

    private enum Geometry implements IUnbakedGeometry<Geometry> {

        INSTANCE;

        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                               Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState,
                               ItemOverrides overrides, ResourceLocation modelLocation) {
            return new Dispatcher(context);
        }
    }
}
