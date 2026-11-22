package io.pengudev.opencomputers.datagen.models;

import io.pengudev.opencomputers.common.block.CableBlock;
import io.pengudev.opencomputers.common.block.CaseBlock;
import io.pengudev.opencomputers.common.block.DiskDriveBlock;
import io.pengudev.opencomputers.common.block.KeyboardBlock;
import io.pengudev.opencomputers.common.block.ScreenBlock;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.generators.BlockModelBuilder;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.client.model.generators.MultiPartBlockStateBuilder;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;

import java.util.Map;
import java.util.function.Function;

public final class BlockModels {

    private BlockModels() {}

    private static BlockModelBuilder cube(RegistrateBlockstateProvider prov, String name,
                                          Function<Direction, String> textures) {
        BlockModelBuilder model = prov.models().withExistingParent(name, prov.mcLoc("block/block"))
                .texture("particle", prov.modLoc("block/" + textures.apply(Direction.EAST)));
        model.element().allFaces((side, face) -> face
                .texture("#" + side.getName())
                .cullface(side)
                .tintindex(0)).end();
        for (Direction side : Direction.values()) {
            model.texture(side.getName(), prov.modLoc("block/" + textures.apply(side)));
        }
        return model;
    }

    /** The y rotation turning a model with its front on the north side to face the direction. */
    private static int yRotation(Direction facing) {
        return ((int) facing.toYRot() + 180) % 360;
    }

    // ----------------------------------------------------------------------- //

    public static void computerCase(DataGenContext<Block, CaseBlock> ctx, RegistrateBlockstateProvider prov) {
        String name = ctx.getName();
        ModelFile off = cube(prov, name, side -> switch (side) {
            case UP, DOWN -> "case_top";
            case NORTH -> "case_front";
            case SOUTH -> "case_back";
            default -> "case_side";
        });
        BlockModelBuilder on = cube(prov, name + "_on", side -> switch (side) {
            case UP, DOWN -> "case_top";
            case NORTH -> "case_front";
            case SOUTH -> "case_back_on";
            default -> "case_side_on";
        });
        // The status lights, untinted, over the front.
        on.texture("lights", prov.modLoc("block/case_front_on"))
                .element().face(Direction.NORTH).texture("#lights").cullface(Direction.NORTH).end().end()
                .renderType("cutout");
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(CaseBlock.RUNNING) ? on : off)
                .rotationY(yRotation(state.getValue(CaseBlock.FACING)))
                .build());
    }

    public static void diskDrive(DataGenContext<Block, DiskDriveBlock> ctx, RegistrateBlockstateProvider prov) {
        ModelFile model = cube(prov, ctx.getName(), side -> switch (side) {
            case UP, DOWN -> "generic_top";
            case NORTH -> "disk_drive_front";
            default -> "disk_drive_side";
        });
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(DiskDriveBlock.FACING)))
                .build());
    }

    public static void screen(DataGenContext<Block, ScreenBlock> ctx, RegistrateBlockstateProvider prov) {
        // TODO The original used different textures for screens facing up or down, and for multi-block screens.
        ModelFile model = cube(prov, ctx.getName(), side -> switch (side) {
            case NORTH -> "screen/f2";
            case UP, DOWN -> "screen/b";
            default -> "screen/b2";
        });
        prov.getVariantBuilder(ctx.get()).forAllStates(state -> {
            Direction facing = state.getValue(ScreenBlock.FACING);
            ConfiguredModel.Builder<?> builder = ConfiguredModel.builder().modelFile(model);
            return switch (facing) {
                case UP -> builder.rotationX(270).build();
                case DOWN -> builder.rotationX(90).build();
                default -> builder.rotationY(yRotation(facing)).build();
            };
        });
    }

    // ----------------------------------------------------------------------- //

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
        return model;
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
