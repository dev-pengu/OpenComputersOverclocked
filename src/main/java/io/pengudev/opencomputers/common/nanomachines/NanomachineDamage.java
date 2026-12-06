package io.pengudev.opencomputers.common.nanomachines;

import io.pengudev.opencomputers.Constants;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.NotNull;

public final class NanomachineDamage {

    public static final ResourceKey<DamageType> OVERLOAD = ResourceKey.create(Registries.DAMAGE_TYPE,
            Constants.resource("nanomachines_overload"));
    public static final ResourceKey<DamageType> HUNGRY = ResourceKey.create(Registries.DAMAGE_TYPE,
            Constants.resource("nanomachines_hungry"));

    public static final int CAUSES = 3;

    private NanomachineDamage() {}

    public static String messageId(ResourceKey<DamageType> type) {
        return Constants.MOD_ID + "." + type.location().getPath();
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> type) {
        Holder<DamageType> holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(type);
        return new DamageSource(holder) {

            @Override
            public @NotNull Component getLocalizedDeathMessage(@NotNull LivingEntity victim) {
                int cause = victim.getRandom().nextInt(CAUSES) + 1;
                return Component.translatable("death.attack." + getMsgId() + "." + cause, victim.getDisplayName());
            }
        };
    }
}
