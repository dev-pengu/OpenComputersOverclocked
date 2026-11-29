package io.pengudev.opencomputers.mixins;

import io.pengudev.opencomputers.common.item.HoverBootsItem;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Charged hover boots keep their wearer from freezing in powder snow, like leather armor. Vanilla only checks an
 * item tag for that, which can't depend on the boots' charge, and Forge has no hook for it.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "canFreeze", at = @At("HEAD"), cancellable = true)
    private void open_computers_rebooted$hoverBootsKeepWarm(CallbackInfoReturnable<Boolean> cir) {
        ItemStack boots = ((LivingEntity) (Object) this).getItemBySlot(EquipmentSlot.FEET);
        if (boots.getItem() instanceof HoverBootsItem && HoverBootsItem.isPowered(boots)) {
            cir.setReturnValue(false);
        }
    }
}
