package io.pengudev.opencomputers.common.nanomachines.behavior;

import io.pengudev.opencomputers.api.nanomachines.Behavior;
import io.pengudev.opencomputers.api.prefab.AbstractBehavior;
import io.pengudev.opencomputers.api.prefab.AbstractProvider;
import io.pengudev.opencomputers.common.nanomachines.NanomachineController;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NanomachinesConfig;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A behavior per kind of particle, showing them around the player while active, more of them with more active
 * inputs. Named by the original's particle names, which scripts may know them by.
 */
public final class ParticleProvider extends AbstractProvider {

    private static final Map<String, ParticleOptions> PARTICLES = new LinkedHashMap<>();

    static {
        PARTICLES.put("firework", ParticleTypes.FIREWORK);
        PARTICLES.put("mycelium", ParticleTypes.MYCELIUM);
        PARTICLES.put("smoke", ParticleTypes.SMOKE);
        PARTICLES.put("witch", ParticleTypes.WITCH);
        PARTICLES.put("note", ParticleTypes.NOTE);
        PARTICLES.put("enchant", ParticleTypes.ENCHANT);
        PARTICLES.put("flame", ParticleTypes.FLAME);
        PARTICLES.put("lava", ParticleTypes.LAVA);
        PARTICLES.put("splash", ParticleTypes.SPLASH);
        PARTICLES.put("redstone", DustParticleOptions.REDSTONE);
        PARTICLES.put("slime", ParticleTypes.ITEM_SLIME);
        PARTICLES.put("heart", ParticleTypes.HEART);
        PARTICLES.put("happy_villager", ParticleTypes.HAPPY_VILLAGER);
    }

    public ParticleProvider() {
        super("b48c4bbd-51bb-4915-9367-16cff3220e4b");
    }

    @Override
    public Iterable<Behavior> createBehaviors(Player player) {
        List<Behavior> behaviors = new ArrayList<>();
        PARTICLES.keySet().forEach(name -> behaviors.add(new ParticleBehavior(name, player)));
        return behaviors;
    }

    @Override
    protected void writeBehaviorToNBT(Behavior behavior, CompoundTag nbt) {
        if (behavior instanceof ParticleBehavior particles) {
            nbt.putString("effectName", particles.name);
        }
    }

    @Override
    protected Behavior readBehaviorFromNBT(Player player, CompoundTag nbt) {
        String name = nbt.getString("effectName");
        return PARTICLES.containsKey(name) ? new ParticleBehavior(name, player) : null;
    }

    private static final class ParticleBehavior extends AbstractBehavior {

        private final String name;

        ParticleBehavior(String name, Player player) {
            super(player);
            this.name = name;
        }

        @Override
        public String getNameHint() {
            return "particles." + name;
        }

        @Override
        public void update() {
            if (!player.level().isClientSide() || !ConfigModules.get(NanomachinesConfig.class).particles) {
                return;
            }
            var controller = NanomachinesAPIImpl.INSTANCE.getController(player);
            if (controller != null) {
                NanomachineController.spawnParticles(player, PARTICLES.get(name),
                        controller.getInputCount(this) * 0.25);
            }
        }
    }
}
