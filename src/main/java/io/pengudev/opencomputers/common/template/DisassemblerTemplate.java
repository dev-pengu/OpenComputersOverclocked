package io.pengudev.opencomputers.common.template;

import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Predicate;

/**
 * How the disassembler takes apart stacks matching {@link #input}. When several templates match a stack, the one with
 * the highest {@link #priority} wins (ties go to the lowest registry key), so an addon can take over a subset of
 * another template's stacks, such as robots with a particular NBT tag, by registering a narrower predicate with a
 * higher priority.
 */
public record DisassemblerTemplate(int priority, Predicate<ItemStack> input,
                                   BiFunction<ItemStack, List<ItemStack>, Result> disassemble) {

    public static final int DEFAULT_PRIORITY = 0;

    public DisassemblerTemplate(Predicate<ItemStack> input,
                                BiFunction<ItemStack, List<ItemStack>, Result> disassemble) {
        this(DEFAULT_PRIORITY, input, disassemble);
    }

    public record Result(List<ItemStack> parts, List<ItemStack> drops) {

        public static Result of(List<ItemStack> parts) {
            return new Result(parts, List.of());
        }
    }
}
