package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.api.driver.Converter;

import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IElectricItem;

import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** GregTech's electric items (batteries, electric tools, ...): their charge. */
public final class ConverterElectricItem implements Converter {

    @Override
    public Map<Object, Object> convert(Object value) {
        if (!(value instanceof ItemStack stack) || stack.isEmpty()) {
            return null;
        }
        IElectricItem item = GTCapabilityHelper.getElectricItem(stack);
        if (item == null) {
            return null;
        }
        Map<Object, Object> output = new HashMap<>();
        output.put("canProvideEnergy", item.canProvideChargeExternally());
        output.put("charge", item.getCharge());
        output.put("maxCharge", item.getMaxCharge());
        output.put("tier", item.getTier());
        output.put("transferLimit", item.getTransferLimit());
        return output;
    }
}
