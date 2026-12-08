package io.pengudev.opencomputers.client;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.event.FileSystemAccessEvent;
import io.pengudev.opencomputers.common.block.CaseBlock;
import io.pengudev.opencomputers.common.block.DiskDriveBlock;
import io.pengudev.opencomputers.common.block.ScreenBlock;
import io.pengudev.opencomputers.common.blockentity.CaseBlockEntity;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.common.blockentity.RaidBlockEntity;
import io.pengudev.opencomputers.common.item.ItemDescriptions;
import io.pengudev.opencomputers.common.item.ItemTooltips;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ClientConfig;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.integration.ModIntegration;
import io.pengudev.opencomputers.util.PackedColor;
import io.pengudev.opencomputers.util.ScreenTiers;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Client side game event handlers, on the Forge event bus. */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {

    private ClientEvents() {}

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent e) {
        ItemStack stack = e.getItemStack();
        ResourceLocation name = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (name == null || !name.getNamespace().equals(Constants.MOD_ID)) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        String key = ItemDescriptions.key(name.getPath());
        if (Language.getInstance().has(key)) {
            lines.addAll(ItemTooltips.description(key));
        }
        if (stack.getItem() instanceof BlockItem item) {
            if (item.getBlock() instanceof CaseBlock computerCase) {
                String slots = switch (computerCase.tier()) {
                    case 0 -> "2/1/1";
                    case 1 -> "2/2/2";
                    default -> "3/2/3";
                };
                lines.add(ItemTooltips.line(ItemTooltips.CASE_SLOTS, slots));
            } else if (item.getBlock() instanceof DiskDriveBlock && ModIntegration.COMPUTERCRAFT.isEnabled()) {
                lines.add(ItemTooltips.line(ItemTooltips.DISK_DRIVE_CC));
            } else
                if (item.getBlock() instanceof ScreenBlock screen) {
                    lines.add(
                            ItemTooltips.line(
                                    ItemTooltips.GPU_RESOLUTION,
                                    ScreenTiers.maxWidth(screen.tier()),
                                    ScreenTiers.maxHeight(screen.tier())));
                    lines.add(
                            ItemTooltips.line(
                                    ItemTooltips.GPU_DEPTH, PackedColor.bits(ScreenTiers.maxDepth(screen.tier()))));
                }
        } else if (name.getPath().startsWith("component_bus_")) {
            int tier = name.getPath().charAt(name.getPath().length() - 1) - '0';
            lines.add(
                    ItemTooltips.line(
                            ItemTooltips.CPU_COMPONENTS,
                            ConfigModules.get(ComputerConfig.class).cpuComponentCount(tier)));
        }
        e.getToolTip().addAll(Math.min(1, e.getToolTip().size()), lines);
    }

    /** Plays the sound of disk activity. Canceling the event (at a higher priority) mutes it. */
    @SubscribeEvent
    public static void onFileSystemAccess(FileSystemAccessEvent.Client e) {
        float volume = (float) ConfigModules.get(ClientConfig.class).soundVolume;
        if (e.getLevel() == null || volume <= 0) {
            return;
        }
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT
                .getOptional(e.getSound())
                .orElseGet(() -> SoundEvent.createVariableRangeEvent(e.getSound()));
        e.getLevel()
                .playLocalSound(e.getX(), e.getY(), e.getZ(), sound, SoundSource.BLOCKS, volume, 1, false);
        // Flash the activity lights.
        if (e.getBlockEntity() instanceof CaseBlockEntity computer) {
            computer.lastFileSystemAccess = System.currentTimeMillis();
        } else if (e.getBlockEntity() instanceof DiskDriveBlockEntity drive) {
            drive.lastAccess = System.currentTimeMillis();
        } else if (e.getBlockEntity() instanceof RaidBlockEntity raid) {
            raid.lastAccess = System.currentTimeMillis();
        }
    }
}
