package io.pengudev.opencomputers.common.nanomachines.behavior;

import io.pengudev.opencomputers.api.nanomachines.Behavior;
import io.pengudev.opencomputers.api.nanomachines.DisableReason;
import io.pengudev.opencomputers.api.prefab.AbstractBehavior;
import io.pengudev.opencomputers.api.prefab.AbstractProvider;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NanomachinesConfig;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * A behavior per whitelisted effect, keeping it on the player while active, stronger with more active inputs. The
 * effect is only refreshed when it's about to run out or its strength changed, not every tick.
 */
public final class PotionProvider extends AbstractProvider {

    private static final int DURATION = 600;
    private static final int REFRESH_BELOW = 200;

    public PotionProvider() {
        super("c29e4eec-5a46-479a-9b3d-ad0f06da784a");
    }

    @Override
    public Iterable<Behavior> createBehaviors(Player player) {
        List<Behavior> behaviors = new ArrayList<>();
        for (String id : ConfigModules.get(NanomachinesConfig.class).potionWhitelist) {
            MobEffect effect = effect(id);
            if (effect != null) {
                behaviors.add(new PotionBehavior(effect, player));
            }
        }
        return behaviors;
    }

    private static MobEffect effect(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location == null ? null : ForgeRegistries.MOB_EFFECTS.getValue(location);
    }

    @Override
    protected void writeBehaviorToNBT(Behavior behavior, CompoundTag nbt) {
        if (behavior instanceof PotionBehavior potion) {
            nbt.putString("effect", String.valueOf(ForgeRegistries.MOB_EFFECTS.getKey(potion.effect)));
        }
    }

    @Override
    protected Behavior readBehaviorFromNBT(Player player, CompoundTag nbt) {
        MobEffect effect = effect(nbt.getString("effect"));
        return effect == null ? null : new PotionBehavior(effect, player);
    }

    private static final class PotionBehavior extends AbstractBehavior {

        private final MobEffect effect;

        PotionBehavior(MobEffect effect, Player player) {
            super(player);
            this.effect = effect;
        }

        @Override
        public String getNameHint() {
            ResourceLocation id = ForgeRegistries.MOB_EFFECTS.getKey(effect);
            return id == null ? null : id.getPath();
        }

        @Override
        public void onDisable(DisableReason reason) {
            if (!player.level().isClientSide()) {
                player.removeEffect(effect);
            }
        }

        @Override
        public void update() {
            if (player.level().isClientSide()) {
                return;
            }
            var controller = NanomachinesAPIImpl.INSTANCE.getController(player);
            int amplifier = controller == null ? 0 : Math.max(0, controller.getInputCount(this) - 1);
            MobEffectInstance current = player.getEffect(effect);
            if (current == null || current.getAmplifier() != amplifier || current.getDuration() < REFRESH_BELOW) {
                boolean particles = ConfigModules.get(NanomachinesConfig.class).particles;
                player.addEffect(new MobEffectInstance(effect, DURATION, amplifier, false, particles));
            }
        }
    }
}
