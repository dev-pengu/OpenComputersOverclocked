package io.pengudev.opencomputers.integration.tconstruct;

import io.pengudev.opencomputers.api.driver.Converter;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraftforge.common.TierSortingRegistry;

import slimeknights.tconstruct.library.materials.definition.IMaterial;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;
import slimeknights.tconstruct.library.tools.nbt.StatsNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;
import slimeknights.tconstruct.library.tools.stat.IToolStat;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tinkers' tools (and armor) and tool parts, under {@code tconstruct}: a tool's durability, whether it's broken, its
 * materials, modifiers with their levels, free modifier slots and stats; a part's material.
 */
public final class ConverterTool implements Converter {

    @Override
    public Map<Object, Object> convert(Object value) {
        if (!(value instanceof ItemStack stack) || stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof IModifiable) {
            return Map.of("tconstruct", tool(ToolStack.from(stack)));
        }
        if (stack.getItem() instanceof IMaterialItem part) {
            MaterialVariantId material = part.getMaterial(stack);
            if (!material.getId().equals(IMaterial.UNKNOWN_ID)) {
                return Map.of("tconstruct", Map.of("material", material.toString()));
            }
        }
        return null;
    }

    static Map<String, Object> tool(ToolStack tool) {
        Map<String, Object> table = new HashMap<>();
        table.put("broken", tool.isBroken());
        table.put("durability", tool.getCurrentDurability());
        table.put("maxDurability", tool.getStats().getInt(ToolStats.DURABILITY));
        List<String> materials = new ArrayList<>();
        for (MaterialVariant material : tool.getMaterials()) {
            materials.add(material.getVariant().toString());
        }
        table.put("materials", materials);
        table.put("modifiers", modifiers(tool.getModifiers()));
        table.put("upgrades", modifiers(tool.getUpgrades()));
        Map<String, Integer> slots = new HashMap<>();
        for (SlotType type : SlotType.getAllSlotTypes()) {
            int free = tool.getFreeSlots(type);
            if (free != 0) {
                slots.put(type.getName(), free);
            }
        }
        table.put("freeSlots", slots);
        table.put("stats", stats(tool.getStats()));
        return table;
    }

    private static Map<String, Integer> modifiers(ModifierNBT modifiers) {
        Map<String, Integer> table = new HashMap<>();
        for (ModifierEntry entry : modifiers) {
            table.put(entry.getId().toString(), entry.getLevel());
        }
        return table;
    }

    private static Map<String, Object> stats(StatsNBT stats) {
        Map<String, Object> table = new HashMap<>();
        for (IToolStat<?> stat : stats.getContainedStats()) {
            Object value = stats.get(stat);
            if (value instanceof Number || value instanceof Boolean) {
                table.put(stat.getName().toString(), value);
            } else if (value instanceof Tier tier) {
                ResourceLocation name = TierSortingRegistry.getName(tier);
                table.put(stat.getName().toString(), name != null ? name.toString() : tier.toString());
            }
        }
        return table;
    }
}
