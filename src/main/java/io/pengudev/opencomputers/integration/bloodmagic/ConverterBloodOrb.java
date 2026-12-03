package io.pengudev.opencomputers.integration.bloodmagic;

import io.pengudev.opencomputers.api.driver.Converter;

import net.minecraft.world.item.ItemStack;

import wayoftime.bloodmagic.common.item.BloodOrb;
import wayoftime.bloodmagic.common.item.IBloodOrb;
import wayoftime.bloodmagic.core.data.Binding;
import wayoftime.bloodmagic.core.data.SoulNetwork;
import wayoftime.bloodmagic.util.helper.NetworkHelper;

import java.util.HashMap;
import java.util.Map;

/** Blood orbs: their tier and capacity and, when bound, their owner's soul network. */
public final class ConverterBloodOrb implements Converter {

    @Override
    public Map<Object, Object> convert(Object value) {
        if (!(value instanceof ItemStack stack) || !(stack.getItem() instanceof IBloodOrb item)) {
            return null;
        }
        BloodOrb orb = item.getOrb(stack);
        if (orb == null) {
            return null;
        }
        Map<Object, Object> output = new HashMap<>();
        output.put("orbTier", orb.getTier());
        output.put("maxEssence", orb.getCapacity());
        Binding binding = Binding.fromStack(stack);
        if (binding != null) {
            output.put("ownerName", binding.getOwnerName());
            SoulNetwork network = NetworkHelper.getSoulNetwork(binding);
            if (network != null) {
                int networkTier = NetworkHelper.getCurrentMaxOrb(network);
                output.put("networkOrbTier", networkTier);
                output.put("networkEssence", network.getCurrentEssence());
                output.put("maxNetworkEssence", NetworkHelper.getMaximumForTier(networkTier));
            }
        }
        return output;
    }
}
