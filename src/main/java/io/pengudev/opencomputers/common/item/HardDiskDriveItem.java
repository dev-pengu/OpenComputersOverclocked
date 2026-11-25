package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.internal.Tiered;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.FileSystemConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class HardDiskDriveItem extends Item implements Tiered, FileSystemItem {

    private final int tier;

    public HardDiskDriveItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public int tier() {
        return tier;
    }

    @Override
    public int kiloBytes() {
        return ConfigModules.get(FileSystemConfig.class).hddSize(tier);
    }

    @Override
    public int platterCount() {
        return ConfigModules.get(FileSystemConfig.class).hddPlatterCount(tier);
    }

    @Override
    public int speed() {
        return tier + 2;
    }

    @Override
    public String accessSound() {
        return Constants.MOD_ID + ":hdd_access";
    }

    @Override
    public Component getName(ItemStack stack) {
        int kiloBytes = kiloBytes();
        String size = kiloBytes >= 1024 ? kiloBytes / 1024 + "MB" : kiloBytes + "KB";
        return Component.translatable(getDescriptionId(stack)).append(" (" + size + ")");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        appendFileSystemTooltip(stack, tooltip, flag);
    }
}
