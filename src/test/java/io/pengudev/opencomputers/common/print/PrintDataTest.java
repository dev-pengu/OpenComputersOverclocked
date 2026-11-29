package io.pengudev.opencomputers.common.print;

import io.pengudev.opencomputers.config.module.PrinterConfig;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class PrintDataTest {

    private static PrintShape box(int x0, int y0, int z0, int x1, int y1, int z1) {
        return new PrintShape(x0, y0, z0, x1, y1, z1, "stone", null);
    }

    @Test
    void rotatingTurnsTheSouthSideTowardsTheFacing() {
        // A slab along the south side.
        PrintShape south = box(0, 0, 12, 16, 4, 16);

        assertEquals(south, south.rotated(Direction.SOUTH));
        assertEquals(box(12, 0, 0, 16, 4, 16), south.rotated(Direction.EAST));
        assertEquals(box(0, 0, 0, 16, 4, 4), south.rotated(Direction.NORTH));
        assertEquals(box(0, 0, 0, 4, 4, 16), south.rotated(Direction.WEST));
    }

    @Test
    void identicalShapeSetsAreTheSameInstanceWhateverTheirOrder() {
        PrintShapes a = PrintShapes.of(List.of(box(0, 0, 0, 8, 8, 8), box(8, 8, 8, 16, 16, 16)));
        PrintShapes b = PrintShapes.of(List.of(box(8, 8, 8, 16, 16, 16), box(0, 0, 0, 8, 8, 8)));

        assertSame(a, b);
    }

    @Test
    void savedTagsAreCanonicalSoIdenticalPrintsStack() {
        PrintData first = PrintData.EMPTY.withShape(box(0, 0, 0, 8, 8, 8), false)
                .withShape(box(8, 8, 8, 16, 16, 16), false).withLabel("Thing");
        PrintData second = PrintData.EMPTY.withLabel("Thing").withShape(box(8, 8, 8, 16, 16, 16), false)
                .withShape(box(0, 0, 0, 8, 8, 8), false);

        assertEquals(first.save(), second.save());
        assertTrue(PrintData.EMPTY.save().isEmpty(), "defaults are left out");
    }

    @Test
    void dataSurvivesSavingAndLoading() {
        PrintData data = PrintData.EMPTY.withShape(box(0, 0, 0, 16, 8, 16), false)
                .withShape(new PrintShape(2, 8, 2, 14, 16, 14, "", 0xFF8800), true)
                .withLabel("Lamp").withTooltip("Bright\nidea").withLightLevel(7).withRedstoneLevel(9)
                .withButtonMode(true).withBeaconBase(true).withCollision(true, false);

        PrintData loaded = PrintData.load(data.save());

        assertEquals(data, loaded);
        assertSame(data.off(), loaded.off(), "shapes are interned when loaded");
    }

    @Test
    void invalidShapesInTagsAreDropped() {
        CompoundTag empty = new CompoundTag();
        empty.putByteArray("b", new byte[] { 4, 4, 4, 4, 8, 8 });
        CompoundTag tooShort = new CompoundTag();
        tooShort.putByteArray("b", new byte[] { 0, 0, 0 });

        assertNull(PrintShape.load(empty), "no width");
        assertNull(PrintShape.load(tooShort));
    }

    @Test
    void redstoneOnlyComesFromTheActiveStateIfThereIsOne() {
        PrintData plain = PrintData.EMPTY.withShape(box(0, 0, 0, 16, 16, 16), false).withRedstoneLevel(15);
        PrintData toggled = plain.withShape(box(0, 0, 0, 16, 8, 16), true);

        assertEquals(15, plain.redstoneOutput(false), "no active state: always on");
        assertEquals(0, toggled.redstoneOutput(false));
        assertEquals(15, toggled.redstoneOutput(true));
    }

    @Test
    void costsFollowVolumeSurfaceAndOptions() {
        PrinterConfig config = ServerSideExtension.config(PrinterConfig.class);
        PrintData cube = PrintData.EMPTY.withShape(box(0, 0, 0, 16, 16, 16), false);

        assertEquals(16 * 16 * 16 / 2, cube.materialCost());
        assertEquals(6 * 16 * 16 / 6, cube.inkCost());
        assertEquals(16 * 16 * 16 / 2 + config.customRedstoneCost, cube.withRedstoneLevel(7).materialCost());
        assertEquals((int) (16 * 16 * 16 / 2 * config.noclipMultiplier),
                cube.withCollision(false, true).materialCost());
        assertEquals(0, PrintData.EMPTY.materialCost(), "nothing to print");
    }

    @Test
    void onlyModelsWithAnOffStateWithinTheLimitArePrintable() {
        PrinterConfig config = ServerSideExtension.config(PrinterConfig.class);
        config.maxShapes = 1;
        PrintData one = PrintData.EMPTY.withShape(box(0, 0, 0, 8, 8, 8), false);

        assertFalse(PrintData.EMPTY.isPrintable());
        assertTrue(one.isPrintable());
        assertFalse(one.withShape(box(8, 8, 8, 16, 16, 16), false).isPrintable());
        assertFalse(PrintData.EMPTY.withShape(box(0, 0, 0, 8, 8, 8), true).isPrintable(), "no off state");
    }

    @Test
    void collisionShapesAreTurnedAndShared() {
        PrintShapes shapes = PrintShapes.of(List.of(box(0, 0, 12, 16, 4, 16)));

        VoxelShape east = shapes.voxelShape(Direction.EAST);

        assertSame(east, shapes.voxelShape(Direction.EAST), "computed once");
        assertEquals(new AABB(12 / 16.0, 0, 0, 1, 4 / 16.0, 1), east.bounds());
        assertEquals(new AABB(0, 0, 0, 1, 1, 1), PrintShapes.EMPTY.voxelShape(Direction.SOUTH).bounds(),
                "no shapes: a full block");
    }

    @Test
    void textureNamesResolveToBlockAtlasLocations() {
        assertEquals("minecraft:block/stone", String.valueOf(PrintTextures.resolve("stone")));
        assertEquals("minecraft:block/stone", String.valueOf(PrintTextures.resolve("minecraft:stone")));
        assertEquals("minecraft:block/stone", String.valueOf(PrintTextures.resolve("minecraft:blocks/stone")));
        assertEquals("mod:block/thing", String.valueOf(PrintTextures.resolve("mod:block/thing")));
        assertNull(PrintTextures.resolve(""));
        assertNull(PrintTextures.resolve("bad name!"));

        assertEquals("stone", PrintTextures.shortName(PrintTextures.resolve("stone")));
        assertEquals("mod:thing", PrintTextures.shortName(PrintTextures.resolve("mod:block/thing")));
    }
}
