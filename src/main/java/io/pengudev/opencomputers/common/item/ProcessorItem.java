package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.api.driver.item.MutableProcessor;
import io.pengudev.opencomputers.api.internal.Tiered;
import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.driver.item.DriverCPU;
import io.pengudev.opencomputers.server.machine.MachineAPIImpl;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public abstract class ProcessorItem extends Item implements Tiered {

    protected ProcessorItem(Properties properties) {
        super(properties);
    }

    public abstract int cpuTier();

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide() && DriverRegistry.INSTANCE.driverFor(stack) instanceof MutableProcessor driver) {
            List<Class<? extends Architecture>> architectures = new ArrayList<>(driver.allArchitectures());
            if (!architectures.isEmpty()) {
                int current = architectures.indexOf(driver.architecture(stack));
                Class<? extends Architecture> next = architectures.get((current + 1) % architectures.size());
                driver.setArchitecture(stack, next);
                player.displayClientMessage(ItemTooltips.line(ItemTooltips.CPU_ARCHITECTURE,
                        MachineAPIImpl.INSTANCE.getArchitectureName(next)), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ItemTooltips.line(ItemTooltips.CPU_COMPONENTS,
                ConfigModules.get(ComputerConfig.class).cpuComponentCount(cpuTier())));
        // The name stored with the architecture, so this works on clients, which don't know the architectures.
        String architecture = DriverCPU.architectureName(stack);
        if (architecture != null) {
            tooltip.add(ItemTooltips.line(ItemTooltips.CPU_ARCHITECTURE, architecture));
        }
        if (this instanceof APUItem apu) {
            ItemTooltips.graphics(apu.gpuTier(), tooltip);
        }
    }
}
