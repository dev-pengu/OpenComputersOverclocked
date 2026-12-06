package io.pengudev.opencomputers.common.nanomachines.behavior;

import io.pengudev.opencomputers.api.nanomachines.Behavior;
import io.pengudev.opencomputers.api.prefab.AbstractBehavior;
import io.pengudev.opencomputers.api.prefab.AbstractProvider;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NanomachinesConfig;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Pulls items lying around towards the player, if they have room for them; further with more active inputs. */
public final class MagnetProvider extends AbstractProvider {

    public MagnetProvider() {
        super("9324d5ec-71f1-41c2-b51c-406e527668fc");
    }

    @Override
    public Iterable<Behavior> createBehaviors(Player player) {
        return List.of(new MagnetBehavior(player));
    }

    @Override
    protected Behavior readBehaviorFromNBT(Player player, CompoundTag nbt) {
        return new MagnetBehavior(player);
    }

    private static final class MagnetBehavior extends AbstractBehavior {

        MagnetBehavior(Player player) {
            super(player);
        }

        @Override
        public String getNameHint() {
            return "magnet";
        }

        @Override
        public void update() {
            if (player.level().isClientSide()) {
                return;
            }
            var controller = NanomachinesAPIImpl.INSTANCE.getController(player);
            double range = ConfigModules.get(NanomachinesConfig.class).magnetRange *
                    (controller == null ? 0 : controller.getInputCount(this));
            if (range <= 0) {
                return;
            }
            Inventory inventory = player.getInventory();
            boolean hasFreeSlot = inventory.getFreeSlot() >= 0;
            for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class,
                    player.getBoundingBox().inflate(range), item -> !item.hasPickUpDelay())) {
                if (hasFreeSlot || inventory.getSlotWithRemainingSpace(item.getItem()) >= 0) {
                    Vec3 pull = player.position().subtract(item.position()).normalize().scale(0.1);
                    item.setDeltaMovement(item.getDeltaMovement().add(pull));
                }
            }
        }
    }
}
