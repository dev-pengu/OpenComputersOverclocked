package io.pengudev.opencomputers.common.nanomachines.behavior;

import io.pengudev.opencomputers.api.nanomachines.Behavior;
import io.pengudev.opencomputers.api.nanomachines.DisableReason;
import io.pengudev.opencomputers.api.prefab.AbstractBehavior;
import io.pengudev.opencomputers.api.prefab.AbstractProvider;
import io.pengudev.opencomputers.common.nanomachines.NanomachineDamage;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NanomachinesConfig;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * When the nanomachines run out of energy while it's active, it feeds on the player: it hurts them and gives the
 * nanomachines a little energy.
 */
public final class HungryProvider extends AbstractProvider {

    private static final int COUNT = 10;

    public HungryProvider() {
        super("d697c24a-014c-4773-a288-23084a59e9e8");
    }

    @Override
    public Iterable<Behavior> createBehaviors(Player player) {
        List<Behavior> behaviors = new ArrayList<>();
        for (int i = 0; i < COUNT; i++) {
            behaviors.add(new HungryBehavior(player));
        }
        return behaviors;
    }

    @Override
    protected Behavior readBehaviorFromNBT(Player player, CompoundTag nbt) {
        return new HungryBehavior(player);
    }

    private static final class HungryBehavior extends AbstractBehavior {

        HungryBehavior(Player player) {
            super(player);
        }

        @Override
        public void onDisable(DisableReason reason) {
            if (reason != DisableReason.OutOfEnergy || player.level().isClientSide()) {
                return;
            }
            NanomachinesConfig config = ConfigModules.get(NanomachinesConfig.class);
            player.hurt(NanomachineDamage.source(player.level(), NanomachineDamage.HUNGRY),
                    (float) config.hungryDamage);
            var controller = NanomachinesAPIImpl.INSTANCE.getController(player);
            if (controller != null) {
                controller.changeBuffer(config.hungryEnergyRestored);
            }
        }
    }
}
