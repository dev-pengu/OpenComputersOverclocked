package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.event.GeolyzerEvent;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GeolyzerHandler {

    private GeolyzerHandler() {}

    @SubscribeEvent
    public static void onScan(GeolyzerEvent.Scan e) {
        Level level = e.host.level();
        if (level == null) {
            return;
        }
        BlockPos origin = BlockPos.containing(e.host.xPosition(), e.host.yPosition(), e.host.zPosition());
        boolean includeReplaceable = !(e.options.get("includeReplaceable") instanceof Boolean value) || value;
        double noise = ConfigModules.get(ComputerConfig.class).geolyzerNoise;
        int w = e.maxX - e.minX + 1;
        int d = e.maxZ - e.minZ + 1;
        for (int ry = e.minY; ry <= e.maxY; ry++) {
            for (int rz = e.minZ; rz <= e.maxZ; rz++) {
                for (int rx = e.minX; rx <= e.maxX; rx++) {
                    int index = (rx - e.minX) + ((rz - e.minZ) + (ry - e.minY) * d) * w;
                    BlockPos pos = origin.offset(rx, ry, rz);
                    BlockState state = level.isLoaded(pos) ? level.getBlockState(pos) : null;
                    if (state == null || state.isAir() || !includeReplaceable && state.canBeReplaced() &&
                            state.getFluidState().isEmpty()) {
                        e.data[index] = 0;
                        continue;
                    }
                    float random = (level.getRandom().nextInt(256) - 128) / 128f / 33f;
                    float distance = (float) Math.sqrt(rx * rx + ry * ry + rz * rz);
                    e.data[index] = random * distance * (float) noise + state.getDestroySpeed(level, pos);
                }
            }
        }
    }

    private static final Map<TagKey<Block>, String> TOOLS = Map.of(
            BlockTags.MINEABLE_WITH_PICKAXE, "pickaxe",
            BlockTags.MINEABLE_WITH_AXE, "axe",
            BlockTags.MINEABLE_WITH_SHOVEL, "shovel",
            BlockTags.MINEABLE_WITH_HOE, "hoe");

    private static final List<Map.Entry<TagKey<Block>, Integer>> LEVELS = List.of(
            Map.entry(BlockTags.NEEDS_DIAMOND_TOOL, 3),
            Map.entry(BlockTags.NEEDS_IRON_TOOL, 2),
            Map.entry(BlockTags.NEEDS_STONE_TOOL, 1));

    @SubscribeEvent
    public static void onAnalyze(GeolyzerEvent.Analyze e) {
        Level level = e.host.level();
        if (level == null) {
            return;
        }
        BlockState state = level.getBlockState(e.pos);
        Block block = state.getBlock();
        e.data.put("name", BuiltInRegistries.BLOCK.getKey(block).toString());
        Map<String, String> properties = new HashMap<>();
        for (Property<?> property : state.getProperties()) {
            properties.put(property.getName(), valueName(state, property));
        }
        e.data.put("properties", properties);
        e.data.put("hardness", state.getDestroySpeed(level, e.pos));
        String tool = null;
        for (Map.Entry<TagKey<Block>, String> entry : TOOLS.entrySet()) {
            if (state.is(entry.getKey())) {
                tool = entry.getValue();
            }
        }
        if (tool != null) {
            e.data.put("harvestTool", tool);
        }
        int harvestLevel = 0;
        for (Map.Entry<TagKey<Block>, Integer> entry : LEVELS) {
            if (state.is(entry.getKey())) {
                harvestLevel = entry.getValue();
                break;
            }
        }
        e.data.put("harvestLevel", harvestLevel);
        e.data.put("color", state.getMapColor(level, e.pos).col);
        if (ConfigModules.get(IntegrationConfig.class).insertIdsInConverters) {
            e.data.put("id", BuiltInRegistries.BLOCK.getId(block));
        }
        Float growth = growth(state);
        if (growth != null) {
            e.data.put("growth", growth);
        }
    }

    private static Float growth(BlockState state) {
        if (state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN) || state.is(Blocks.CACTUS) ||
                state.is(Blocks.SUGAR_CANE)) {
            return 1f;
        }
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty age && property.getName().equals("age")) {
                int max = age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
                return max <= 0 ? 1f : Math.max(0, Math.min(1, state.getValue(age) / (float) max));
            }
        }
        return null;
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }
}
