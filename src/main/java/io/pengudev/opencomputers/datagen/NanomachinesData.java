package io.pengudev.opencomputers.datagen;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.nanomachines.NanomachineDamage;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageScaling;
import net.minecraft.world.damagesource.DamageType;
import net.minecraftforge.common.data.ExistingFileHelper;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public final class NanomachinesData {

    private static final List<String> OVERLOAD_MESSAGES = List.of("%s got too greedy.",
            "%s had a nervous breakdown.", "The nanomachines of %s went out of control.");
    private static final List<String> HUNGRY_MESSAGES = List.of("%s was eaten by nanomachines.",
            "%s didn't keep their nanomachines fed.", "%s has been digested.");

    private NanomachinesData() {}

    public static void bootstrap(BootstapContext<DamageType> context) {
        context.register(NanomachineDamage.OVERLOAD, new DamageType(
                NanomachineDamage.messageId(NanomachineDamage.OVERLOAD), DamageScaling.NEVER, 0));
        context.register(NanomachineDamage.HUNGRY, new DamageType(
                NanomachineDamage.messageId(NanomachineDamage.HUNGRY), DamageScaling.NEVER, 0));
    }

    public static void names(BiConsumer<String, String> lang) {
        for (int i = 0; i < NanomachineDamage.CAUSES; i++) {
            lang.accept("death.attack." + NanomachineDamage.messageId(NanomachineDamage.OVERLOAD) + "." + (i + 1),
                    OVERLOAD_MESSAGES.get(i));
            lang.accept("death.attack." + NanomachineDamage.messageId(NanomachineDamage.HUNGRY) + "." + (i + 1),
                    HUNGRY_MESSAGES.get(i));
        }
    }

    public static TagsProvider<DamageType> damageTags(PackOutput output,
                                                      CompletableFuture<HolderLookup.Provider> lookup,
                                                      @Nullable ExistingFileHelper files) {
        return new TagsProvider<>(output, Registries.DAMAGE_TYPE, lookup, Constants.MOD_ID, files) {

            @Override
            protected void addTags(HolderLookup.Provider provider) {
                for (var tag : List.of(DamageTypeTags.BYPASSES_ARMOR, DamageTypeTags.BYPASSES_RESISTANCE,
                        DamageTypeTags.BYPASSES_ENCHANTMENTS)) {
                    tag(tag).add(NanomachineDamage.OVERLOAD, NanomachineDamage.HUNGRY);
                }
            }
        };
    }
}
