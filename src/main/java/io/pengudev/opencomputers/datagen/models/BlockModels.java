package io.pengudev.opencomputers.datagen.models;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.Model;
import io.pengudev.opencomputers.common.block.AdapterBlock;
import io.pengudev.opencomputers.common.block.AssemblerBlock;
import io.pengudev.opencomputers.common.block.CableBlock;
import io.pengudev.opencomputers.common.block.CapacitorBlock;
import io.pengudev.opencomputers.common.block.CarpetedCapacitorBlock;
import io.pengudev.opencomputers.common.block.CaseBlock;
import io.pengudev.opencomputers.common.block.ChameliumBlock;
import io.pengudev.opencomputers.common.block.ChargerBlock;
import io.pengudev.opencomputers.common.block.DisassemblerBlock;
import io.pengudev.opencomputers.common.block.DiskDriveBlock;
import io.pengudev.opencomputers.common.block.GeolyzerBlock;
import io.pengudev.opencomputers.common.block.HologramBlock;
import io.pengudev.opencomputers.common.block.KeyboardBlock;
import io.pengudev.opencomputers.common.block.MicrocontrollerBlock;
import io.pengudev.opencomputers.common.block.NetSplitterBlock;
import io.pengudev.opencomputers.common.block.PowerAcceptorBlock;
import io.pengudev.opencomputers.common.block.PowerDistributorBlock;
import io.pengudev.opencomputers.common.block.PrintBlock;
import io.pengudev.opencomputers.common.block.PrinterBlock;
import io.pengudev.opencomputers.common.block.RackBlock;
import io.pengudev.opencomputers.common.block.RaidBlock;
import io.pengudev.opencomputers.common.block.RedstoneIOBlock;
import io.pengudev.opencomputers.common.block.RelayBlock;
import io.pengudev.opencomputers.common.block.ScreenBlock;
import io.pengudev.opencomputers.common.block.ScreenPart;
import io.pengudev.opencomputers.common.block.TransposerBlock;
import io.pengudev.opencomputers.common.block.WaypointBlock;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.generators.BlockModelBuilder;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.client.model.generators.CustomLoaderBuilder;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ModelBuilder;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.client.model.generators.MultiPartBlockStateBuilder;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class BlockModels {

    private BlockModels() {}

    private static BlockModelBuilder cube(RegistrateBlockstateProvider prov, String name,
                                          Function<Direction, String> textures) {
        return cube(prov, name, textures, false);
    }

    /** A full cube with a texture per side; tinted cubes take their whole colour from the block colour handler. */
    private static BlockModelBuilder cube(RegistrateBlockstateProvider prov, String name,
                                          Function<Direction, String> textures, boolean tinted) {
        BlockModelBuilder model = prov.models().withExistingParent(name, prov.mcLoc("block/block"))
                .texture("particle", prov.modLoc("block/" + textures.apply(Direction.EAST)));
        model.element().allFaces((side, face) -> {
            face.texture("#" + side.getName()).cullface(side);
            if (tinted) {
                face.tintindex(0);
            }
        }).end();
        for (Direction side : Direction.values()) {
            model.texture(side.getName(), prov.modLoc("block/" + textures.apply(side)));
        }
        return model;
    }

    /**
     * An untinted cube with a trim layer over some sides, tinted with the tier colour by the block colour handler.
     * The trim textures are the side's texture name plus {@code _trim}; sides that map to null have none.
     */
    private static BlockModelBuilder trimmedCube(RegistrateBlockstateProvider prov, String name,
                                                 Function<Direction, String> textures,
                                                 Function<Direction, String> trims) {
        return withTrim(prov, cube(prov, name, textures), trims);
    }

    private static BlockModelBuilder withTrim(RegistrateBlockstateProvider prov, BlockModelBuilder model,
                                              Function<Direction, String> trims) {
        model.renderType("cutout");
        var trim = model.element().from(-Model.TRIM_OFFSET, -Model.TRIM_OFFSET, -Model.TRIM_OFFSET)
                .to(16 + Model.TRIM_OFFSET, 16 + Model.TRIM_OFFSET, 16 + Model.TRIM_OFFSET);
        for (Direction side : Direction.values()) {
            String texture = trims.apply(side);
            if (texture != null) {
                model.texture(side.getName() + "_trim", prov.modLoc("block/" + texture + "_trim"));
                trim.face(side).texture("#" + side.getName() + "_trim").cullface(side).tintindex(0).end();
            }
        }
        trim.end();
        return model;
    }

    /**
     * A full cube whose front (north) texture has a rectangle sunk {@link Model#RECESS_DEPTH} into the block: the front
     * around it, the recessed plate and its four walls. The hole is in texture pixels, {u0, v0, u1, v1}, with
     * exclusive ends; the walls show the plate's edge pixels. The block stays a full, solid cube.
     */
    private static BlockModelBuilder recessedCube(RegistrateBlockstateProvider prov, String name,
                                                  Function<Direction, String> textures, int[] hole) {
        BlockModelBuilder model = prov.models().withExistingParent(name, prov.mcLoc("block/block"))
                .texture("particle", prov.modLoc("block/" + textures.apply(Direction.EAST)));
        for (Direction side : Direction.values()) {
            model.texture(side.getName(), prov.modLoc("block/" + textures.apply(side)));
        }
        var body = model.element();
        for (Direction side : Direction.values()) {
            if (side != Direction.NORTH) {
                body.face(side).texture("#" + side.getName()).cullface(side).end();
            }
        }
        body.end();
        int u0 = hole[0], v0 = hole[1], u1 = hole[2], v1 = hole[3];
        float d = Model.RECESS_DEPTH;
        // On the north face, texture u runs from x = 16 to 0 and v from y = 16 to 0.
        recessFace(model, Direction.NORTH, 0, v0, 16, 0, 0, 16 - v0, 16, 16, 0); // above
        recessFace(model, Direction.NORTH, 0, 16, 16, v1, 0, 0, 16, 16 - v1, 0); // below
        recessFace(model, Direction.NORTH, 0, v1, u0, v0, 16 - u0, 16 - v1, 16, 16 - v0, 0); // left
        recessFace(model, Direction.NORTH, u1, v1, 16, v0, 0, 16 - v1, 16 - u1, 16 - v0, 0); // right
        // The plate, then the walls: the top wall faces down, the left (in the texture) faces west. Down and up
        // faces run u along +x, the opposite of the front, hence their flipped u.
        recessFace(model, Direction.NORTH, u0, v1, u1, v0, 16 - u1, 16 - v1, 16 - u0, 16 - v0, d);
        model.element().from(16 - u1, 16 - v0, 0).to(16 - u0, 16 - v0, d)
                .face(Direction.DOWN).texture("#north").uvs(u1, v0, u0, v0 + 1).cullface(Direction.NORTH).end()
                .end();
        model.element().from(16 - u1, 16 - v1, 0).to(16 - u0, 16 - v1, d)
                .face(Direction.UP).texture("#north").uvs(u1, v1 - 1, u0, v1).cullface(Direction.NORTH).end()
                .end();
        model.element().from(16 - u0, 16 - v1, 0).to(16 - u0, 16 - v0, d)
                .face(Direction.WEST).texture("#north").uvs(u0, v0, u0 + 1, v1).cullface(Direction.NORTH).end()
                .end();
        model.element().from(16 - u1, 16 - v1, 0).to(16 - u1, 16 - v0, d)
                .face(Direction.EAST).texture("#north").uvs(u1 - 1, v0, u1, v1).cullface(Direction.NORTH).end()
                .end();
        return model;
    }

    /**
     * A flat north-facing piece of a recessed front: the texture rectangle (uLeft, vBottom)-(uRight, vTop) as seen
     * from the front, on the model rectangle (x0, y0)-(x1, y1) at depth z. Empty pieces are left out.
     */
    private static void recessFace(BlockModelBuilder model, Direction side, int uLeft, int vBottom, int uRight,
                                   int vTop, float x0, float y0, float x1, float y1, float z) {
        if (x0 >= x1 || y0 >= y1) {
            return;
        }
        model.element().from(x0, y0, z).to(x1, y1, z)
                .face(side).texture("#north").uvs(uLeft, vTop, uRight, vBottom).cullface(Direction.NORTH).end()
                .end();
    }

    /** The y rotation turning a model with its front on the north side to face the direction. */
    private static int yRotation(Direction facing) {
        return ((int) facing.toYRot() + 180) % 360;
    }

    public static <T extends Block> void particleOnly(DataGenContext<Block, T> ctx, RegistrateBlockstateProvider prov) {
        ModelFile model = prov.models().getBuilder(ctx.getName())
                .texture("particle", prov.modLoc("block/generic_top"));
        prov.simpleBlock(ctx.get(), model);
    }

    public static void rendererItem(DataGenContext<net.minecraft.world.item.Item, ? extends net.minecraft.world.item.Item> ctx,
                                    RegistrateItemModelProvider prov) {
        prov.getBuilder(ctx.getName()).parent(new ModelFile.UncheckedModelFile("builtin/entity"))
                .transforms()
                .transform(ItemDisplayContext.GUI).rotation(30, 225, 0).translation(0, 0, 0)
                .scale(0.625f).end()
                .transform(ItemDisplayContext.GROUND).translation(0, 3, 0).scale(0.25f).end()
                .transform(ItemDisplayContext.FIXED).scale(0.5f).end()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0)
                .translation(0, 2.5f, 0).scale(0.375f).end()
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0)
                .scale(0.4f).end()
                .end();
    }

    // ----------------------------------------------------------------------- //

    public static void computerCase(DataGenContext<Block, CaseBlock> ctx, RegistrateBlockstateProvider prov) {
        String name = ctx.getName();
        Function<Direction, String> trims = side -> switch (side) {
            case UP, DOWN -> null;
            case NORTH -> "case_front";
            case SOUTH -> "case_back";
            default -> "case_side";
        };
        ModelFile off = withTrim(prov, recessedCube(prov, name, side -> switch (side) {
            case UP, DOWN -> "case_top";
            case NORTH -> "case_front";
            case SOUTH -> "case_back";
            default -> "case_side";
        }, Model.CASE_FRONT_RECESS), trims);
        // Running: the same faces, with the back and side lights (overlays) on top, unaffected by light.
        BlockModelBuilder on = withTrim(prov, recessedCube(prov, name + "_on", side -> switch (side) {
            case UP, DOWN -> "case_top";
            case NORTH -> "case_front";
            case SOUTH -> "case_back";
            default -> "case_side";
        }, Model.CASE_FRONT_RECESS), trims)
                .texture("back_on", prov.modLoc("block/case_back_on"))
                .texture("side_on", prov.modLoc("block/case_side_on"));
        var lights = on.element().from(-0.01f, -0.01f, -0.01f).to(16.01f, 16.01f, 16.01f).shade(false);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (side != Direction.NORTH) {
                lights.face(side).texture(side == Direction.SOUTH ? "#back_on" : "#side_on").cullface(side)
                        .emissivity(15, 15).end();
            }
        }
        lights.end();
        // The status lights on the front are drawn by the case's renderer, unaffected by light.
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(CaseBlock.RUNNING) ? on : off)
                .rotationY(yRotation(state.getValue(CaseBlock.FACING)))
                .build());
    }

    public static void adapter(DataGenContext<Block, AdapterBlock> ctx, RegistrateBlockstateProvider prov) {
        String name = ctx.getName();
        ModelFile base = prov.models().cubeBottomTop(name, prov.modLoc("block/adapter_side"),
                prov.modLoc("block/adapter_top"), prov.modLoc("block/adapter_top"));
        MultiPartBlockStateBuilder builder = prov.getMultipartBuilder(ctx.get());
        builder.part().modelFile(base).addModel().end();
        for (Direction side : Direction.values()) {
            BlockModelBuilder overlay = prov.models()
                    .withExistingParent(name + "_open_" + side.getName(), prov.mcLoc("block/block"))
                    .texture("particle", prov.modLoc("block/adapter_side"))
                    .texture("overlay", prov.modLoc("block/adapter_on"))
                    .renderType("cutout");
            overlay.element().from(-0.01f, -0.01f, -0.01f).to(16.01f, 16.01f, 16.01f)
                    .face(side).texture("#overlay").emissivity(15, 15).end()
                    .shade(false)
                    .end();
            builder.part().modelFile(overlay).addModel().condition(AdapterBlock.open(side), true).end();
        }
    }

    public static void redstoneIO(DataGenContext<Block, RedstoneIOBlock> ctx, RegistrateBlockstateProvider prov) {
        ModelFile model = cube(prov, ctx.getName(), side -> "redstone_io_" + switch (side) {
            case UP -> "top";
            case DOWN -> "bottom";
            default -> side.getName();
        });
        prov.simpleBlock(ctx.get(), model);
    }

    public static void geolyzer(DataGenContext<Block, GeolyzerBlock> ctx, RegistrateBlockstateProvider prov) {
        BlockModelBuilder model = cube(prov, ctx.getName(), side -> switch (side) {
            case UP -> "geolyzer_top";
            case DOWN -> "generic_top";
            default -> "geolyzer_side";
        }).texture("light", prov.modLoc("block/geolyzer_top_on")).renderType("cutout");
        model.element().from(0, 16.01f, 0).to(16, 16.01f, 16)
                .face(Direction.UP).texture("#light").cullface(Direction.UP).emissivity(15, 15).end()
                .shade(false)
                .end();
        prov.simpleBlock(ctx.get(), model);
    }

    public static void transposer(DataGenContext<Block, TransposerBlock> ctx, RegistrateBlockstateProvider prov) {
        BlockModelBuilder model = prov.models().withExistingParent(ctx.getName(), prov.mcLoc("block/block"))
                .texture("particle", prov.modLoc("block/transposer_side"))
                .texture("top", prov.modLoc("block/transposer_top"))
                .texture("side", prov.modLoc("block/transposer_side"))
                .renderType("cutout");
        int[][] boxes = {
                // Corners.
                { 0, 0, 0, 7, 7, 7 }, { 0, 0, 9, 7, 7, 16 }, { 0, 9, 0, 7, 16, 7 }, { 0, 9, 9, 7, 16, 16 },
                { 9, 0, 0, 16, 7, 7 }, { 9, 0, 9, 16, 7, 16 }, { 9, 9, 0, 16, 16, 7 }, { 9, 9, 9, 16, 16, 16 },
                // Gaps.
                { 0, 0, 7, 5, 5, 9 }, { 0, 11, 7, 5, 16, 9 }, { 11, 0, 7, 16, 5, 9 }, { 11, 11, 7, 16, 16, 9 },
                { 0, 7, 0, 5, 9, 5 }, { 0, 7, 11, 5, 9, 16 }, { 11, 7, 0, 16, 9, 5 }, { 11, 7, 11, 16, 9, 16 },
                { 7, 0, 0, 9, 5, 5 }, { 7, 0, 11, 9, 5, 16 }, { 7, 11, 0, 9, 16, 5 }, { 7, 11, 11, 9, 16, 16 },
                // Core.
                { 1, 1, 1, 15, 15, 15 } };
        for (int[] box : boxes) {
            model.element().from(box[0], box[1], box[2]).to(box[3], box[4], box[5])
                    .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#top" : "#side"))
                    .end();
        }
        prov.simpleBlock(ctx.get(), model);
    }

    public static void rack(DataGenContext<Block, RackBlock> ctx, RegistrateBlockstateProvider prov) {
        BlockModelBuilder model = prov.models().withExistingParent(ctx.getName(), prov.mcLoc("block/block"))
                .texture("particle", prov.modLoc("block/rack_side"))
                .texture("front", prov.modLoc("block/rack_front"))
                .texture("side", prov.modLoc("block/rack_side"))
                .texture("top", prov.modLoc("block/generic_top"));
        int[][] boxes = { { 0, 0, 0, 16, 2, 16 }, { 0, 14, 0, 16, 16, 16 },
                { 0, 2, 0, 1, 14, 16 }, { 15, 2, 0, 16, 14, 16 }, { 1, 2, 15, 15, 14, 16 } };
        for (int[] box : boxes) {
            model.element().from(box[0], box[1], box[2]).to(box[3], box[4], box[5])
                    .allFaces((side, face) -> face.texture(switch (side) {
                        case UP, DOWN -> "#top";
                        case NORTH -> "#front";
                        default -> "#side";
                    }))
                    .end();
        }
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(RackBlock.FACING)))
                .build());
    }

    public static void relay(DataGenContext<Block, RelayBlock> ctx, RegistrateBlockstateProvider prov) {
        ModelFile model = cube(prov, ctx.getName(), side -> switch (side) {
            case UP -> "relay_top";
            case DOWN -> "generic_top";
            default -> "relay_side";
        });
        prov.simpleBlock(ctx.get(), model);
    }

    public static void netSplitter(DataGenContext<Block, NetSplitterBlock> ctx, RegistrateBlockstateProvider prov) {
        String name = ctx.getName();
        int[][] frame = {
                // Bottom.
                { 0, 0, 5, 5, 5, 11 }, { 11, 0, 5, 16, 5, 11 }, { 5, 0, 0, 11, 5, 5 }, { 5, 0, 11, 11, 5, 16 },
                // Corners.
                { 0, 0, 0, 5, 16, 5 }, { 11, 0, 0, 16, 16, 5 }, { 0, 0, 11, 5, 16, 16 }, { 11, 0, 11, 16, 16, 16 },
                // Top.
                { 0, 11, 5, 5, 16, 11 }, { 11, 11, 5, 16, 16, 11 }, { 5, 11, 0, 11, 16, 5 },
                { 5, 11, 11, 11, 16, 16 } };
        BlockModelBuilder base = splitterModel(prov, name + "_frame", frame);
        MultiPartBlockStateBuilder builder = prov.getMultipartBuilder(ctx.get());
        builder.part().modelFile(base).addModel().end();
        int[][] closed = new int[6][];
        for (Direction side : Direction.values()) {
            int[] open = plug(side, true);
            closed[side.get3DDataValue()] = plug(side, false);
            BlockModelBuilder openModel = splitterModel(prov, name + "_open_" + side.getName(), new int[][] { open })
                    .texture("light", prov.modLoc("block/net_splitter_on"));
            openModel.element().from(-0.01f, -0.01f, -0.01f).to(16.01f, 16.01f, 16.01f)
                    .face(side).texture("#light").emissivity(15, 15).end()
                    .shade(false)
                    .end();
            builder.part().modelFile(openModel).addModel().condition(NetSplitterBlock.open(side), true).end();
            builder.part().modelFile(splitterModel(prov, name + "_closed_" + side.getName(),
                    new int[][] { plug(side, false) })).addModel().condition(NetSplitterBlock.open(side), false).end();
        }
        int[][] item = new int[frame.length + 6][];
        System.arraycopy(frame, 0, item, 0, frame.length);
        System.arraycopy(closed, 0, item, frame.length, 6);
        splitterModel(prov, name + "_item", item);
    }

    private static int[] plug(Direction side, boolean open) {
        int near = open ? 0 : 2;
        int far = open ? 16 : 14;
        return switch (side) {
            case DOWN -> new int[] { 5, near, 5, 11, 5, 11 };
            case UP -> new int[] { 5, 11, 5, 11, far, 11 };
            case NORTH -> new int[] { 5, 5, near, 11, 11, 5 };
            case SOUTH -> new int[] { 5, 5, 11, 11, 11, far };
            case WEST -> new int[] { near, 5, 5, 5, 11, 11 };
            case EAST -> new int[] { 11, 5, 5, far, 11, 11 };
        };
    }

    private static BlockModelBuilder splitterModel(RegistrateBlockstateProvider prov, String name, int[][] boxes) {
        BlockModelBuilder model = prov.models().withExistingParent(name, prov.mcLoc("block/block"))
                .texture("particle", prov.modLoc("block/net_splitter_side"))
                .texture("top", prov.modLoc("block/net_splitter_top"))
                .texture("side", prov.modLoc("block/net_splitter_side"))
                .renderType("cutout");
        for (int[] box : boxes) {
            model.element().from(box[0], box[1], box[2]).to(box[3], box[4], box[5])
                    .allFaces((face, builder) -> builder.texture(face.getAxis().isVertical() ? "#top" : "#side"))
                    .end();
        }
        return model;
    }

    public static void chameliumBlock(DataGenContext<Block, ChameliumBlock> ctx, RegistrateBlockstateProvider prov) {
        prov.simpleBlock(ctx.get(), cube(prov, "chamelium_block", side -> "chamelium_block", true));
    }

    public static void capacitor(DataGenContext<Block, CapacitorBlock> ctx, RegistrateBlockstateProvider prov) {
        prov.simpleBlock(ctx.get(), cube(prov, ctx.getName(), side -> switch (side) {
            case UP -> "capacitor_top";
            case DOWN -> "generic_top";
            default -> "capacitor_side";
        }));
    }

    public static void carpetedCapacitor(DataGenContext<Block, CarpetedCapacitorBlock> ctx,
                                         RegistrateBlockstateProvider prov) {
        prov.simpleBlock(ctx.get(), cube(prov, ctx.getName(), side -> switch (side) {
            case UP -> "carpeted_capacitor_top";
            case DOWN -> "generic_top";
            default -> "capacitor_side";
        }));
    }

    public static void powerDistributor(DataGenContext<Block, PowerDistributorBlock> ctx,
                                        RegistrateBlockstateProvider prov) {
        prov.simpleBlock(ctx.get(), cube(prov, ctx.getName(), side -> switch (side) {
            case UP -> "power_distributor_top";
            case DOWN -> "generic_top";
            default -> "power_distributor_side";
        }));
    }

    public static void powerAcceptor(DataGenContext<Block, PowerAcceptorBlock> ctx,
                                     RegistrateBlockstateProvider prov) {
        prov.simpleBlock(ctx.get(), cube(prov, ctx.getName(), side -> side.getAxis().isVertical() ?
                "generic_top" : "power_acceptor_side"));
    }

    public static void waypoint(DataGenContext<Block, WaypointBlock> ctx, RegistrateBlockstateProvider prov) {
        ModelFile model = recessedCube(prov, ctx.getName(), side -> switch (side) {
            case UP -> "waypoint_top";
            case DOWN -> "generic_top";
            case NORTH -> "waypoint_front";
            case SOUTH -> "waypoint_back";
            default -> "waypoint_side";
        }, new int[] { 2, 2, 14, 14 });
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> {
            Direction facing = state.getValue(WaypointBlock.FACING);
            ConfiguredModel.Builder<?> builder = ConfiguredModel.builder().modelFile(model);
            return switch (facing) {
                case UP -> builder.rotationX(270).rotationY(180).build();
                case DOWN -> builder.rotationX(90).build();
                default -> builder.rotationY(yRotation(facing)).build();
            };
        });
    }

    public static void charger(DataGenContext<Block, ChargerBlock> ctx, RegistrateBlockstateProvider prov) {
        ModelFile model = recessedCube(prov, ctx.getName(), side -> switch (side) {
            case UP, DOWN -> "generic_top";
            case NORTH -> "charger_front";
            default -> "charger_side";
        }, new int[] { 3, 2, 13, 14 });
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(ChargerBlock.FACING)))
                .build());
    }

    public static void hologram(DataGenContext<Block, HologramBlock> ctx, RegistrateBlockstateProvider prov) {
        BlockModelBuilder model = prov.models().withExistingParent(ctx.getName(), prov.mcLoc("block/block"))
                .texture("particle", prov.modLoc("block/hologram_side"))
                .texture("side", prov.modLoc("block/hologram_side"))
                .texture("top", prov.modLoc("block/hologram_top_" + ctx.get().tier()))
                .texture("bottom", prov.modLoc("block/generic_top"));
        model.element().from(0, 0, 0).to(16, 8, 16).allFaces((side, face) -> {
            switch (side) {
                case UP -> face.texture("#top");
                case DOWN -> face.texture("#bottom").cullface(Direction.DOWN);
                default -> face.texture("#side").uvs(0, 8, 16, 16).cullface(side);
            }
        }).end();
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(HologramBlock.FACING)))
                .build());
    }

    public static void printer(DataGenContext<Block, PrinterBlock> ctx, RegistrateBlockstateProvider prov) {
        BlockModelBuilder model = prov.models().withExistingParent(ctx.getName(), prov.mcLoc("block/block"))
                .texture("particle", prov.modLoc("block/printer_side"))
                .texture("top", prov.modLoc("block/printer_top"))
                .texture("side", prov.modLoc("block/printer_side"))
                .texture("bottom", prov.modLoc("block/generic_top"));
        for (int[] box : PrinterBlock.BOXES) {
            var element = model.element().from(box[0], box[1], box[2]).to(box[3], box[4], box[5]);
            for (Direction side : Direction.values()) {
                var face = element.face(side).texture(switch (side) {
                    case UP -> "#top";
                    case DOWN -> "#bottom";
                    default -> "#side";
                });
                boolean onBoundary = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ?
                        box[side.getAxis().ordinal() + 3] == 16 : box[side.getAxis().ordinal()] == 0;
                if (onBoundary) {
                    face.cullface(side);
                }
                face.end();
            }
            element.end();
        }
        prov.simpleBlock(ctx.get(), model);
    }

    public static void print(DataGenContext<Block, PrintBlock> ctx, RegistrateBlockstateProvider prov) {
        BlockModelBuilder model = printModel(prov.models().withExistingParent("print", prov.mcLoc("block/block")));
        prov.getVariantBuilder(ctx.get()).partialState().setModels(new ConfiguredModel(model));
    }

    public static void printItem(DataGenContext<net.minecraft.world.item.Item, ? extends net.minecraft.world.item.Item> ctx,
                                 RegistrateItemModelProvider prov) {
        printModel(prov.withExistingParent(ctx.getName(), prov.mcLoc("block/block")));
    }

    public static void facadeItem(DataGenContext<net.minecraft.world.item.Item, ? extends net.minecraft.world.item.Item> ctx,
                                  RegistrateItemModelProvider prov) {
        prov.withExistingParent(ctx.getName(), prov.mcLoc("block/block"))
                .texture("particle", prov.modLoc("block/cable_part"))
                .customLoader((parent, helper) -> new CustomLoaderBuilder<ItemModelBuilder>(
                        Constants.resource("facade"), parent, helper) {})
                .end();
    }

    private static <T extends ModelBuilder<T>> T printModel(T model) {
        return model.texture("particle", "oc_overclocked:block/generic_top")
                .customLoader(
                        (parent, helper) -> new CustomLoaderBuilder<T>(Constants.resource("print"), parent, helper) {})
                .end();
    }

    public static void disassembler(DataGenContext<Block, DisassemblerBlock> ctx, RegistrateBlockstateProvider prov) {
        ModelFile idle = disassemblerModel(prov, ctx.getName(), false);
        ModelFile active = disassemblerModel(prov, ctx.getName() + "_active", true);
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(DisassemblerBlock.ACTIVE) ? active : idle)
                .build());
    }

    private static BlockModelBuilder disassemblerModel(RegistrateBlockstateProvider prov, String name,
                                                       boolean active) {
        BlockModelBuilder model = cube(prov, name, side -> switch (side) {
            case UP -> "disassembler_top";
            case DOWN -> "generic_top";
            default -> "disassembler_side";
        });
        if (active) {
            model.texture("side_on", prov.modLoc("block/disassembler_side_on"))
                    .texture("top_on", prov.modLoc("block/disassembler_top_on"))
                    .renderType("cutout");
            var lights = model.element().from(-0.01f, -0.01f, -0.01f).to(16.01f, 16.01f, 16.01f).shade(false);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                lights.face(side).texture("#side_on").emissivity(15, 15).end();
            }
            lights.face(Direction.UP).texture("#top_on").emissivity(15, 15).end();
            lights.end();
        }
        return model;
    }

    public static void assembler(DataGenContext<Block, AssemblerBlock> ctx, RegistrateBlockstateProvider prov) {
        ModelFile idle = assemblerModel(prov, ctx.getName(), false);
        ModelFile assembling = assemblerModel(prov, ctx.getName() + "_assembling", true);
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(AssemblerBlock.ASSEMBLING) ? assembling : idle)
                .build());
    }

    private static BlockModelBuilder assemblerModel(RegistrateBlockstateProvider prov, String name,
                                                    boolean assembling) {
        BlockModelBuilder model = prov.models().withExistingParent(name, prov.mcLoc("block/block"))
                .texture("particle", prov.modLoc("block/assembler_side"))
                .texture("side", prov.modLoc("block/assembler_side"))
                .texture("top", prov.modLoc("block/assembler_top"))
                .texture("bottom", prov.modLoc("block/generic_top"))
                .texture("side_on", prov.modLoc("block/assembler_side_on"))
                .texture("top_on", prov.modLoc("block/assembler_top_on"))
                .texture("assembling", prov.modLoc("block/assembler_side_assembling"))
                .renderType("cutout");
        int[][] boxes = { { 0, 0, 0, 16, 7, 16 }, { 2, 7, 2, 14, 9, 14 }, { 0, 9, 0, 16, 16, 16 } };
        for (int[] box : boxes) {
            model.element().from(box[0], box[1], box[2]).to(box[3], box[4], box[5])
                    .allFaces((side, face) -> face.texture(switch (side) {
                        case UP -> "#top";
                        case DOWN -> "#bottom";
                        default -> "#side";
                    }))
                    .end();
        }
        var lights = model.element().from(-0.01f, -0.01f, -0.01f).to(16.01f, 16.01f, 16.01f).shade(false);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            lights.face(side).texture("#side_on").emissivity(15, 15).end();
        }
        lights.face(Direction.UP).texture("#top_on").emissivity(15, 15).end();
        lights.end();
        if (assembling) {
            var middle = model.element().from(1.99f, 7, 1.99f).to(14.01f, 9, 14.01f).shade(false);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                middle.face(side).texture("#assembling").uvs(2, 7, 14, 9).emissivity(15, 15).end();
            }
            middle.end();
        }
        return model;
    }

    public static void microcontroller(DataGenContext<Block, MicrocontrollerBlock> ctx,
                                       RegistrateBlockstateProvider prov) {
        ModelFile model = cube(prov, ctx.getName(), side -> switch (side) {
            case UP, DOWN -> "microcontroller_top";
            case NORTH -> "microcontroller_front";
            default -> "microcontroller_side";
        });
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(MicrocontrollerBlock.FACING)))
                .build());
    }

    public static void diskDrive(DataGenContext<Block, DiskDriveBlock> ctx, RegistrateBlockstateProvider prov) {
        // The slot plate is recessed; the floppy is drawn sticking out of it.
        ModelFile model = recessedCube(prov, ctx.getName(), side -> switch (side) {
            case UP, DOWN -> "generic_top";
            case NORTH -> "disk_drive_front";
            default -> "disk_drive_side";
        }, new int[] { 2, 2, 14, 9 });
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(DiskDriveBlock.FACING)))
                .build());
    }

    public static void raid(DataGenContext<Block, RaidBlock> ctx, RegistrateBlockstateProvider prov) {
        // The three drive bays are recessed.
        ModelFile model = recessedCube(prov, ctx.getName(), side -> switch (side) {
            case UP, DOWN -> "generic_top";
            case NORTH -> "raid_front";
            default -> "raid_side";
        }, new int[] { 2, 2, 14, 14 });
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(RaidBlock.FACING)))
                .build());
    }

    public static void screen(DataGenContext<Block, ScreenBlock> ctx, RegistrateBlockstateProvider prov) {
        Map<String, ModelFile> models = new HashMap<>();
        for (ScreenPart horizontal : ScreenPart.values()) {
            for (ScreenPart vertical : ScreenPart.values()) {
                String name = "screen_" + horizontal.getSerializedName() + "_" + vertical.getSerializedName();
                // Generated with the first tier's block state, referenced by the others.
                models.put(name, GENERATED_SCREEN_MODELS.add(name) ?
                        screenModel(prov, name, horizontal, vertical) :
                        new ModelFile.UncheckedModelFile(prov.modLoc("block/" + name)));
            }
        }
        // For the items: a single screen with its front to the north, the side items show.
        if (GENERATED_SCREEN_MODELS.add("screen_item")) {
            trimmedCube(prov, "screen_item", side -> "screen/" + switch (side) {
                case NORTH -> "f2";
                case UP, DOWN -> "b";
                default -> "b2";
            }, side -> side == Direction.NORTH ? "screen/f2" : null);
        }
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> {
            Direction facing = state.getValue(ScreenBlock.FACING);
            Direction yaw = state.getValue(ScreenBlock.YAW);
            ModelFile model = models.get("screen_" + state.getValue(ScreenBlock.HORIZONTAL).getSerializedName() +
                    "_" + state.getValue(ScreenBlock.VERTICAL).getSerializedName());
            ConfiguredModel.Builder<?> builder = ConfiguredModel.builder().modelFile(model);
            return switch (facing) {
                // The model's front (south) up, its top towards the yaw.
                case UP -> builder.rotationX(90).rotationY(((int) yaw.toYRot() + 180) % 360).build();
                // The model's front down, its top towards the yaw.
                case DOWN -> builder.rotationX(270).rotationY((int) yaw.toYRot()).build();
                default -> builder.rotationY((int) facing.toYRot()).build();
            };
        });
    }

    private static final Set<String> GENERATED_SCREEN_MODELS = new HashSet<>();

    private static ModelFile screenModel(RegistrateBlockstateProvider prov, String name, ScreenPart horizontal,
                                         ScreenPart vertical) {
        String front = "screen/" + screenFront(horizontal, vertical);
        return trimmedCube(prov, name, side -> "screen/" + switch (side) {
            case SOUTH -> screenFront(horizontal, vertical);
            case NORTH -> screenBack(horizontal, vertical);
            case EAST, WEST -> switch (vertical) {
                case SINGLE -> "b2";
                case FIRST -> "bvb2";
                case MIDDLE -> "bvm";
                case LAST -> "bvt";
            };
            case UP, DOWN -> switch (horizontal) {
                case SINGLE -> "b";
                case FIRST -> "bht";
                case MIDDLE -> "bhm";
                case LAST -> "bhb";
            };
        }, side -> side == Direction.SOUTH ? front : null);
    }

    private static String screenFront(ScreenPart horizontal, ScreenPart vertical) {
        if (horizontal == ScreenPart.SINGLE && vertical == ScreenPart.SINGLE) {
            return "f2";
        }
        if (vertical == ScreenPart.SINGLE) {
            return switch (horizontal) {
                case FIRST -> "fht2";
                case LAST -> "fhb2";
                default -> "fhm2";
            };
        }
        if (horizontal == ScreenPart.SINGLE) {
            return switch (vertical) {
                case FIRST -> "fvb2";
                case LAST -> "fvt";
                default -> "fvm";
            };
        }
        String row = switch (vertical) {
            case FIRST -> "b";
            case LAST -> "t";
            default -> "m";
        };
        String column = switch (horizontal) {
            case FIRST -> "l";
            case LAST -> "r";
            default -> "m";
        };
        return "f" + row + column + (vertical == ScreenPart.FIRST ? "2" : "");
    }

    private static String screenBack(ScreenPart horizontal, ScreenPart vertical) {
        if (horizontal == ScreenPart.SINGLE && vertical == ScreenPart.SINGLE) {
            return "b2";
        }
        if (vertical == ScreenPart.SINGLE) {
            return switch (horizontal) {
                case FIRST -> "bhb2";
                case LAST -> "bht2";
                default -> "bhm2";
            };
        }
        if (horizontal == ScreenPart.SINGLE) {
            return switch (vertical) {
                case FIRST -> "bvb2";
                case LAST -> "bvt";
                default -> "bvm";
            };
        }
        String row = switch (vertical) {
            case FIRST -> "b";
            case LAST -> "t";
            default -> "m";
        };
        String column = switch (horizontal) {
            case FIRST -> "r";
            case LAST -> "l";
            default -> "m";
        };
        return "b" + row + column + (vertical == ScreenPart.FIRST ? "2" : "");
    }

    // ----------------------------------------------------------------------- //

    /**
     * The keyboard's raised keys: {u, v, width} of each key's top in the keyboard texture, whose plate spans (1, 4)
     * to (15, 12). Must match the key layout in tools/texgen (recipes/machines.py, KEYBOARD_KEYS).
     */
    private static final int[][] KEYBOARD_KEYS = {
            { 2, 5, 1 }, { 4, 5, 1 }, { 6, 5, 1 }, { 8, 5, 1 }, { 10, 5, 1 }, { 12, 5, 1 },
            { 3, 7, 1 }, { 5, 7, 1 }, { 7, 7, 1 }, { 9, 7, 1 }, { 12, 7, 1 },
            { 2, 9, 1 }, { 4, 9, 5 }, { 11, 9, 1 }, { 12, 9, 1 }, { 13, 9, 1 } };

    /**
     * A keyboard: the plate from (x0, y0, z0) to (x1, y1, z1) with its keys on the top side. The plate's top shows
     * the texture's (1, 4)-(15, 12), its other sides pixel (0, 0), the keys' sides pixel (0, 1).
     */
    private static BlockModelBuilder keyboardModel(RegistrateBlockstateProvider prov, String name, float x0,
                                                   float y0, float z0, float x1, float y1, float z1, Direction top) {
        BlockModelBuilder model = prov.models().withExistingParent(name, prov.mcLoc("block/block"))
                .texture("keyboard", prov.modLoc("block/keyboard"))
                .texture("particle", prov.modLoc("block/keyboard"));
        model.element().from(x0, y0, z0).to(x1, y1, z1).allFaces((side, face) -> {
            face.texture("#keyboard");
            if (side == top) {
                face.uvs(1, 4, 15, 12);
            } else {
                face.uvs(0, 0, 1, 1);
            }
        }).end();
        for (int[] key : KEYBOARD_KEYS) {
            float[] box = keyBox(top, key[0], key[1], key[0] + key[2], key[1] + 1);
            var element = model.element().from(box[0], box[1], box[2]).to(box[3], box[4], box[5]);
            for (Direction side : Direction.values()) {
                if (side == top.getOpposite()) {
                    continue; // on the plate
                }
                var face = element.face(side).texture("#keyboard");
                if (side == top) {
                    face.uvs(key[0], key[1], key[0] + key[2], key[1] + 1);
                } else {
                    face.uvs(0, 1, 1, 2);
                }
                face.end();
            }
            element.end();
        }
        return model;
    }

    /**
     * A key's box on the plate whose top faces the direction, from the key top's texture rectangle, following how
     * the top face maps its texture: up runs u along x and v along z, down v against z, north u and v against x and
     * y.
     */
    private static float[] keyBox(Direction top, int u0, int v0, int u1, int v1) {
        return switch (top) {
            case UP -> new float[] { u0, 1, v0, u1, 1 + Model.KEY_HEIGHT, v1 };
            case DOWN -> new float[] { u0, 15 - Model.KEY_HEIGHT, 16 - v1, u1, 15, 16 - v0 };
            case NORTH -> new float[] { 16 - u1, 16 - v1, 15 - Model.KEY_HEIGHT, 16 - u0, 16 - v0, 15 };
            default -> throw new IllegalArgumentException("keyboard top: " + top);
        };
    }

    public static void keyboard(DataGenContext<Block, KeyboardBlock> ctx, RegistrateBlockstateProvider prov) {
        ModelFile floor = keyboardModel(prov, "keyboard", 1, 0, 4, 15, 1, 12, Direction.UP);
        ModelFile ceiling = keyboardModel(prov, "keyboard_ceiling", 1, 15, 4, 15, 16, 12, Direction.DOWN);
        ModelFile wall = keyboardModel(prov, "keyboard_wall", 1, 4, 15, 15, 12, 16, Direction.NORTH);
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> {
            Direction facing = state.getValue(KeyboardBlock.FACING);
            Direction yaw = state.getValue(KeyboardBlock.YAW);
            return switch (facing) {
                case UP -> ConfiguredModel.builder().modelFile(floor).rotationY((int) yaw.toYRot()).build();
                case DOWN -> ConfiguredModel.builder().modelFile(ceiling).rotationY((int) yaw.toYRot()).build();
                default -> ConfiguredModel.builder().modelFile(wall).rotationY(yRotation(facing)).build();
            };
        });
    }

    // ----------------------------------------------------------------------- //

    public static void cable(DataGenContext<Block, CableBlock> ctx, RegistrateBlockstateProvider prov) {
        BlockModelBuilder core = prov.models().withExistingParent("cable_core", prov.mcLoc("block/block"))
                .texture("cap", prov.modLoc("block/cable_cap"))
                .texture("particle", prov.modLoc("block/cable_cap"));
        core.element().from(6, 6, 6).to(10, 10, 10)
                .allFaces((side, face) -> face.texture("#cap").tintindex(0)).end();
        BlockModelBuilder arm = prov.models().withExistingParent("cable_arm", prov.mcLoc("block/block"))
                .texture("part", prov.modLoc("block/cable_part"))
                .texture("cap", prov.modLoc("block/cable_cap"))
                .texture("particle", prov.modLoc("block/cable_part"));
        arm.element().from(6, 6, 0).to(10, 10, 6)
                .allFaces((side, face) -> face
                        .texture(side.getAxis() == Direction.Axis.Z ? "#cap" : "#part")
                        .tintindex(0))
                .end();

        MultiPartBlockStateBuilder builder = prov.getMultipartBuilder(ctx.get());
        builder.part().modelFile(core).addModel().end();
        for (Map.Entry<Direction, net.minecraft.world.level.block.state.properties.BooleanProperty> entry : CableBlock.CONNECTIONS
                .entrySet()) {
            Direction side = entry.getKey();
            ConfiguredModel.Builder<MultiPartBlockStateBuilder.PartBuilder> part = builder.part().modelFile(arm);
            switch (side) {
                case UP -> part.rotationX(270);
                case DOWN -> part.rotationX(90);
                default -> part.rotationY(yRotation(side));
            }
            part.addModel().condition(entry.getValue(), true).end();
        }

        BlockModelBuilder item = prov.models().withExistingParent("cable", prov.mcLoc("block/block"))
                .texture("part", prov.modLoc("block/cable_part"))
                .texture("cap", prov.modLoc("block/cable_cap"))
                .texture("particle", prov.modLoc("block/cable_part"));
        item.element().from(0, 6, 6).to(16, 10, 10)
                .allFaces((side, face) -> face
                        .texture(side.getAxis() == Direction.Axis.X ? "#cap" : "#part")
                        .tintindex(0))
                .end();
    }
}
