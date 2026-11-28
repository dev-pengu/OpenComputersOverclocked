package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.Constants;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public class ChameliumBlock extends Block {

    public static final TagKey<Block> BLOCKS = BlockTags.create(Constants.resource("chamelium_blocks"));
    public static final TagKey<Item> ITEMS = ItemTags.create(Constants.resource("chamelium_blocks"));

    private final DyeColor color;

    public ChameliumBlock(Properties properties, DyeColor color) {
        super(properties);
        this.color = color;
    }

    public DyeColor color() {
        return color;
    }

    public int tint() {
        return switch (color) {
            case BLACK -> 0x444444;
            case RED -> 0xB3312C;
            case GREEN -> 0x339911;
            case BROWN -> 0x51301A;
            case BLUE -> 0x6666FF;
            case PURPLE -> 0x7B2FBE;
            case CYAN -> 0x66FFFF;
            case LIGHT_GRAY -> 0xABABAB;
            case GRAY -> 0x666666;
            case PINK -> 0xD88198;
            case LIME -> 0x66FF66;
            case YELLOW -> 0xFFFF66;
            case LIGHT_BLUE -> 0xAAAAFF;
            case MAGENTA -> 0xC354CD;
            case ORANGE -> 0xEB8844;
            case WHITE -> 0xF0F0F0;
        };
    }
}
