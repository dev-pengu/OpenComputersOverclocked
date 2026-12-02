package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.world.level.ItemLike;

import java.util.List;

/**
 * What the manual needs to know about {@link RecipeSet#GREGTECH}: the items it makes in GregTech's assembler
 * instead of a crafting grid, which have no crafting recipe there. The datagen checks it writes exactly these.
 */
public final class GregTechRecipeSet {

    public static final List<ItemLike> ASSEMBLED = List.of(
            OCItems.TRANSISTOR,
            OCItems.MICROCHIP_0,
            OCItems.MICROCHIP_1,
            OCItems.MICROCHIP_2,
            OCItems.ALU,
            OCItems.CONTROL_UNIT,
            OCItems.MEMORY_0,
            OCBlocks.CABLE,
            OCBlocks.KEYBOARD);

    private GregTechRecipeSet() {}

    public static boolean isAssembled(ItemLike item) {
        return ASSEMBLED.stream().anyMatch(assembled -> assembled.asItem() == item.asItem());
    }
}
