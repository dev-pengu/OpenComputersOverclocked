package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.common.loot.LootDisks;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.FileSystemConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class FloppyDiskItem extends Item implements CreativeTabVariants, FileSystemItem {

    public static final String TAG_COLOR = "oc:color";

    public static final DyeColor DEFAULT_COLOR = DyeColor.GRAY;

    /**
     * The item property models use to pick the texture: the dye's id divided by 16, see
     * {@link #colorProperty(DyeColor)}.
     */
    public static final String COLOR_PROPERTY = "color";

    public FloppyDiskItem(Properties properties) {
        super(properties);
    }

    @Override
    public int kiloBytes() {
        return ConfigModules.get(FileSystemConfig.class).floppySize;
    }

    @Override
    public int platterCount() {
        return 1;
    }

    @Override
    public int speed() {
        return 1;
    }

    @Override
    public String accessSound() {
        return Constants.MOD_ID + ":floppy_access";
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        appendFileSystemTooltip(stack, tooltip, flag);
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        return Arrays.stream(DyeColor.values()).map(color -> setColor(new ItemStack(this), color)).toList();
    }

    @Override
    public List<ItemStack> creativeTabStacks(HolderLookup.Provider holders) {
        List<ItemStack> stacks = new ArrayList<>(creativeTabStacks());
        stacks.addAll(LootDisks.all(holders, this));
        return stacks;
    }

    public static DyeColor getColor(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_COLOR, Tag.TAG_STRING)) {
            return DEFAULT_COLOR;
        }
        return DyeColor.byName(tag.getString(TAG_COLOR), DEFAULT_COLOR);
    }

    /** Sets the color; null resets it to the default. */
    public static ItemStack setColor(ItemStack stack, @Nullable DyeColor color) {
        if (color == null || color == DEFAULT_COLOR) {
            CompoundTag tag = stack.getTag();
            if (tag != null) {
                tag.remove(TAG_COLOR);
                if (tag.isEmpty()) {
                    stack.setTag(null);
                }
            }
        } else {
            stack.getOrCreateTag().putString(TAG_COLOR, color.getSerializedName());
        }
        return stack;
    }

    /** The value of the color item property for the color, as used in the model's overrides. */
    public static float colorProperty(DyeColor color) {
        return color.getId() / 16f;
    }

    /** Sneak-using a disk drive with a floppy swaps it in (see {@code DiskDriveBlock}), so the block gets the use. */
    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        return level.getBlockEntity(pos) instanceof DiskDriveBlockEntity;
    }
}
