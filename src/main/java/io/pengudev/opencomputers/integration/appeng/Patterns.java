package io.pengudev.opencomputers.integration.appeng;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.GenericStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pattern providers' patterns, as tables of their inputs and outputs. */
final class Patterns {

    private Patterns() {}

    /**
     * By slot (1-based): {@code {inputs = {...}, outputs = {...}}}; an input's alternatives are under
     * {@code alternatives}.
     */
    static Map<Integer, Object> of(InternalInventory patterns, Level level) {
        Map<Integer, Object> result = new HashMap<>();
        for (int slot = 0; slot < patterns.size(); slot++) {
            ItemStack stack = patterns.getStackInSlot(slot);
            IPatternDetails details = stack.isEmpty() ? null : PatternDetailsHelper.decodePattern(stack, level);
            if (details == null) {
                continue;
            }
            List<Object> inputs = new ArrayList<>();
            for (IPatternDetails.IInput input : details.getInputs()) {
                GenericStack[] possible = input.getPossibleInputs();
                if (possible.length == 0) {
                    continue;
                }
                Map<Object, Object> converted = AEUtil.convert(possible[0].what(),
                        possible[0].amount() * input.getMultiplier());
                if (possible.length > 1) {
                    List<Object> alternatives = new ArrayList<>();
                    for (int i = 1; i < possible.length; i++) {
                        alternatives
                                .add(AEUtil.convert(possible[i].what(), possible[i].amount() * input.getMultiplier()));
                    }
                    converted.put("alternatives", alternatives);
                }
                inputs.add(converted);
            }
            List<Object> outputs = new ArrayList<>();
            for (GenericStack output : details.getOutputs()) {
                if (output != null) {
                    outputs.add(AEUtil.convert(output));
                }
            }
            result.put(slot + 1, Map.of("inputs", inputs, "outputs", outputs));
        }
        return result;
    }
}
