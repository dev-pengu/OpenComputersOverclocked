package io.pengudev.opencomputers.client.model;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.block.PrintBlock;
import io.pengudev.opencomputers.common.blockentity.PrintBlockEntity;
import io.pengudev.opencomputers.common.item.PrintItem;
import io.pengudev.opencomputers.common.print.PrintData;
import io.pengudev.opencomputers.common.print.PrintShape;
import io.pengudev.opencomputers.common.print.PrintShapes;
import io.pengudev.opencomputers.common.print.PrintTextures;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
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
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The model of 3D prints, for blocks and items: model JSON with {@code "loader": "open_computers_rebooted:print"}.
 * Prints are drawn into the chunk mesh like any block, so they cost nothing per frame.
 * <ul>
 * <li>Quads are built once per distinct shape set and facing ({@link PrintShapes} are interned, so all copies of a
 * print share one {@link Mesh}) and kept on the shapes until the next resource reload.</li>
 * <li>Faces on the block's sides are culled by neighbors like any block's; faces another opaque shape of the same
 * print covers aren't built at all, and prints hide neighbor prints' faces they fully cover.</li>
 * <li>Tints are baked into the vertex colors, so there's no color handler call per quad.</li>
 * </ul>
 */
public final class PrintModel implements IDynamicBakedModel {

    public static final ResourceLocation LOADER = Constants.resource("print");

    /**
     * Bumped after every model bake (resource reload), so meshes cached on shapes from before, with sprites from the
     * old atlas, are rebuilt. Shared by the block and item models, which build the same meshes.
     */
    private static volatile int generation;
    private static final Map<ResourceLocation, Boolean> opaqueSprites = new ConcurrentHashMap<>();
    private static final FaceBakery bakery = new FaceBakery();
    private static volatile @Nullable Mesh missing;

    private final boolean ambientOcclusion;
    private final ItemTransforms transforms;
    private final ItemOverrides overrides = new Overrides();

    private PrintModel(IGeometryBakingContext context) {
        this.ambientOcclusion = context.useAmbientOcclusion();
        this.transforms = context.getTransforms();
    }

    public static void registerLoader(ModelEvent.RegisterGeometryLoaders e) {
        e.register(LOADER.getPath(), Loader.INSTANCE);
        PrintBlock.faceHider = PrintModel::hidesFace;
    }

    public static void onBakingCompleted(ModelEvent.BakingCompleted e) {
        generation++;
        opaqueSprites.clear();
        missing = null;
    }

    // ----------------------------------------------------------------------- //

    /** One shape set's quads by cull side (index 6 for none), facing one way. */
    private record Mesh(List<BakedQuad>[] bySide, int fullFaces, TextureAtlasSprite particle, int generation,
                        ItemModelHolder item) {}

    /** The item model for a mesh, made when first asked for. */
    private static final class ItemModelHolder {

        volatile @Nullable BakedModel model;
    }

    private static TextureAtlas atlas() {
        return Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
    }

    private static Mesh mesh(PrintShapes shapes, Direction facing) {
        if (shapes.isEmpty()) {
            Mesh mesh = missing;
            if (mesh == null || mesh.generation != generation) {
                mesh = build(List.of(new PrintShape(0, 0, 0, 16, 16, 16,
                        Constants.resource("block/chamelium_block").toString(), 0x80C71F)));
                missing = mesh;
            }
            return mesh;
        }
        if (shapes.renderCache(facing) instanceof Mesh mesh && mesh.generation == generation) {
            return mesh;
        }
        List<PrintShape> rotated = new ArrayList<>(shapes.size());
        for (PrintShape shape : shapes.shapes()) {
            rotated.add(shape.rotated(facing));
        }
        Mesh mesh = build(rotated);
        shapes.setRenderCache(facing, mesh);
        return mesh;
    }

    private static TextureAtlasSprite sprite(String texture) {
        ResourceLocation location = PrintTextures.resolve(texture);
        return atlas().getSprite(location == null ? MissingTextureAtlasSprite.getLocation() : location);
    }

    private static boolean isOpaque(TextureAtlasSprite sprite) {
        return opaqueSprites.computeIfAbsent(sprite.contents().name(), name -> {
            var contents = sprite.contents();
            for (int y = 0; y < contents.height(); y++) {
                for (int x = 0; x < contents.width(); x++) {
                    if (contents.isTransparent(0, x, y)) {
                        return false;
                    }
                }
            }
            return true;
        });
    }

    @SuppressWarnings("unchecked")
    private static Mesh build(List<PrintShape> shapes) {
        List<BakedQuad>[] bySide = new List[7];
        for (int i = 0; i < bySide.length; i++) {
            bySide[i] = new ArrayList<>();
        }
        List<TextureAtlasSprite> sprites = new ArrayList<>(shapes.size());
        boolean[] opaque = new boolean[shapes.size()];
        for (int i = 0; i < shapes.size(); i++) {
            TextureAtlasSprite sprite = shapes.get(i).isVisible() ? sprite(shapes.get(i).texture()) : null;
            sprites.add(sprite);
            opaque[i] = sprite != null && isOpaque(sprite);
        }
        int fullFaces = 0;
        TextureAtlasSprite particle = null;
        for (int i = 0; i < shapes.size(); i++) {
            TextureAtlasSprite sprite = sprites.get(i);
            if (sprite == null) {
                continue;
            }
            if (particle == null) {
                particle = sprite;
            }
            PrintShape shape = shapes.get(i);
            for (Direction side : Direction.values()) {
                if (isHidden(shapes, opaque, i, side)) {
                    continue;
                }
                boolean onBoundary = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ?
                        shape.max(side.getAxis()) == 16 : shape.min(side.getAxis()) == 0;
                if (onBoundary && opaque[i] && coversFace(shape, side)) {
                    fullFaces |= 1 << side.get3DDataValue();
                }
                BakedQuad quad = bake(shape, side, sprite, onBoundary ? side : null);
                bySide[onBoundary ? side.get3DDataValue() : 6].add(quad);
            }
        }
        for (int i = 0; i < bySide.length; i++) {
            bySide[i] = List.copyOf(bySide[i]);
        }
        return new Mesh(bySide, fullFaces, particle == null ? sprite("") : particle, generation,
                new ItemModelHolder());
    }

    private static boolean coversFace(PrintShape shape, Direction side) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (axis != side.getAxis() && (shape.min(axis) != 0 || shape.max(axis) != 16)) {
                return false;
            }
        }
        return true;
    }

    /** Whether another opaque shape covers this shape's face on a side, either touching it or around it. */
    private static boolean isHidden(List<PrintShape> shapes, boolean[] opaque, int index, Direction side) {
        PrintShape shape = shapes.get(index);
        Direction.Axis axis = side.getAxis();
        boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        int plane = positive ? shape.max(axis) : shape.min(axis);
        for (int i = 0; i < shapes.size(); i++) {
            if (i == index || !opaque[i]) {
                continue;
            }
            PrintShape other = shapes.get(i);
            boolean inFront = positive ?
                    other.min(axis) <= plane && plane < other.max(axis) :
                    other.min(axis) < plane && plane <= other.max(axis);
            if (!inFront) {
                continue;
            }
            boolean covers = true;
            for (Direction.Axis across : Direction.Axis.values()) {
                if (across != axis && (other.min(across) > shape.min(across) ||
                        other.max(across) < shape.max(across))) {
                    covers = false;
                    break;
                }
            }
            if (covers) {
                return true;
            }
        }
        return false;
    }

    private static BakedQuad bake(PrintShape shape, Direction side, TextureAtlasSprite sprite,
                                  @Nullable Direction cullFace) {
        Vector3f from = new Vector3f(shape.minX(), shape.minY(), shape.minZ());
        Vector3f to = new Vector3f(shape.maxX(), shape.maxY(), shape.maxZ());
        BlockElementFace face = new BlockElementFace(cullFace, -1, "", new BlockFaceUV(uvs(shape, side), 0));
        BakedQuad quad = bakery.bakeQuad(from, to, face, sprite, side, BlockModelRotation.X0_Y0, null, true, LOADER);
        if (shape.tint() != null) {
            int rgb = shape.tint();
            int abgr = 0xFF000000 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16 & 0xFF);
            int[] vertices = quad.getVertices();
            int stride = vertices.length / 4;
            for (int v = 0; v < 4; v++) {
                vertices[v * stride + 3] = abgr;
            }
        }
        return quad;
    }

    /** Texture coordinates from the face's position in the block, as vanilla gives elements without any. */
    private static float[] uvs(PrintShape s, Direction side) {
        return switch (side) {
            case DOWN -> new float[] { s.minX(), 16 - s.maxZ(), s.maxX(), 16 - s.minZ() };
            case UP -> new float[] { s.minX(), s.minZ(), s.maxX(), s.maxZ() };
            case NORTH -> new float[] { 16 - s.maxX(), 16 - s.maxY(), 16 - s.minX(), 16 - s.minY() };
            case SOUTH -> new float[] { s.minX(), 16 - s.maxY(), s.maxX(), 16 - s.minY() };
            case WEST -> new float[] { s.minZ(), 16 - s.maxY(), s.maxZ(), 16 - s.minY() };
            case EAST -> new float[] { 16 - s.maxZ(), 16 - s.maxY(), 16 - s.minZ(), 16 - s.minY() };
        };
    }

    /** For {@link PrintBlock#faceHider}: whether the print fully covers its neighbor's face on that side. */
    private static boolean hidesFace(BlockGetter level, BlockPos pos, PrintBlockEntity print, Direction side) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(print.getBlockState());
        if (!(model instanceof PrintModel)) {
            return false;
        }
        BlockState state = print.getBlockState();
        Mesh mesh = mesh(print.data().shapes(state.getValue(PrintBlock.ACTIVE)),
                state.getValue(PrintBlock.FACING));
        return (mesh.fullFaces & 1 << side.get3DDataValue()) != 0;
    }

    // ----------------------------------------------------------------------- //

    private static Mesh mesh(@Nullable BlockState state, ModelData data) {
        PrintData print = data.get(PrintBlockEntity.DATA);
        if (print == null || state == null || !state.hasProperty(PrintBlock.FACING)) {
            return mesh(print == null ? PrintShapes.EMPTY : print.off(), Direction.SOUTH);
        }
        return mesh(print.shapes(state.getValue(PrintBlock.ACTIVE)), state.getValue(PrintBlock.FACING));
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                             @NotNull RandomSource rand, @NotNull ModelData data,
                                             @Nullable RenderType renderType) {
        return mesh(state, data).bySide[side == null ? 6 : side.get3DDataValue()];
    }

    @Override
    public @NotNull ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand,
                                                      @NotNull ModelData data) {
        return ChunkRenderTypeSet.of(RenderType.cutoutMipped());
    }

    @Override
    public TextureAtlasSprite getParticleIcon(@NotNull ModelData data) {
        PrintData print = data.get(PrintBlockEntity.DATA);
        return mesh(print == null ? PrintShapes.EMPTY : print.off(), Direction.SOUTH).particle;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return getParticleIcon(ModelData.EMPTY);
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
    public ItemTransforms getTransforms() {
        return transforms;
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }

    // ----------------------------------------------------------------------- //

    private final class Overrides extends ItemOverrides {

        @Override
        public @Nullable BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level,
                                            @Nullable LivingEntity entity, int seed) {
            PrintData data = PrintItem.data(stack);
            Mesh mesh = mesh(data.shapes(data.hasActiveState() && Screen.hasShiftDown()), Direction.SOUTH);
            BakedModel item = mesh.item.model;
            if (item == null) {
                item = new ItemModel(mesh);
                mesh.item.model = item;
            }
            return item;
        }
    }

    private final class ItemModel implements IDynamicBakedModel {

        private final Mesh mesh;
        private final List<RenderType> renderTypes = List.of(RenderTypeHelper.getEntityRenderType(
                RenderType.cutout(), false));
        private final List<RenderType> fabulousRenderTypes = List.of(RenderTypeHelper.getEntityRenderType(
                RenderType.cutout(), true));

        ItemModel(Mesh mesh) {
            this.mesh = mesh;
        }

        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                                 @NotNull RandomSource rand, @NotNull ModelData data,
                                                 @Nullable RenderType renderType) {
            return mesh.bySide[side == null ? 6 : side.get3DDataValue()];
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
            return mesh.particle;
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

    // ----------------------------------------------------------------------- //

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
            return new PrintModel(context);
        }
    }
}
