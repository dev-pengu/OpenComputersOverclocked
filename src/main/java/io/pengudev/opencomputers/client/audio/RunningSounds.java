package io.pengudev.opencomputers.client.audio;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.registry.OCSounds;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ClientConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The hum of running computers: a loop at half volume for each running computer, starting a
 * moment after it's turned on (or a few seconds after it's loaded, so a room of computers doesn't start in sync),
 * stopping when it stops or goes away. Computers keep their loop alive each tick with {@link #keepAlive}, by a key
 * that stays the same while they run, e.g. a moving robot's id.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RunningSounds {

    private static final int TIMEOUT = 3;
    private static final double RANGE = 16;
    private static final double STOP_RANGE = RANGE + 4;

    private static final class Source {

        Vec3 position;
        long lastSeen;
        long startAt;
        Loop loop;

        Source(Vec3 position, long now, long startAt) {
            this.position = position;
            this.lastSeen = now;
            this.startAt = startAt;
        }
    }

    private static final Map<Object, Source> SOURCES = new HashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();

    private RunningSounds() {}

    private static Vec3 listener() {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
    }

    private static long now() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0 : minecraft.level.getGameTime();
    }

    /**
     * The computer is running, at the position. Call it each client tick while it runs.
     *
     * @param justLoaded whether the computer was just loaded, rather than just turned on
     */
    public static void keepAlive(Object key, Vec3 position, boolean justLoaded) {
        if (ConfigModules.get(ClientConfig.class).soundVolume <= 0 ||
                listener().distanceToSqr(position) > STOP_RANGE * STOP_RANGE) {
            return;
        }
        long now = now();
        Source source = SOURCES.get(key);
        if (source == null) {
            long delay = justLoaded ? 20 + RANDOM.nextInt(40) : 1 + RANDOM.nextInt(2);
            source = new Source(position, now, now + delay);
            SOURCES.put(key, source);
        }
        source.position = position;
        source.lastSeen = now;
        if (source.loop == null && now >= source.startAt) {
            source.loop = new Loop(key);
            Minecraft.getInstance().getSoundManager().play(source.loop);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        long now = now();
        Iterator<Source> it = SOURCES.values().iterator();
        while (it.hasNext()) {
            Source source = it.next();
            if (source.loop == null && (now - source.lastSeen > TIMEOUT || now < source.lastSeen)) {
                it.remove();
            }
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {

        private final Object key;

        Loop(Object key) {
            super(OCSounds.COMPUTER_RUNNING.get(), SoundSource.BLOCKS, RANDOM);
            this.key = key;
            this.looping = true;
            this.delay = 0;
            this.volume = (float) (0.5 * ConfigModules.get(ClientConfig.class).soundVolume);
            update();
        }

        private void update() {
            Source source = SOURCES.get(key);
            if (source != null) {
                x = source.position.x;
                y = source.position.y;
                z = source.position.z;
            }
        }

        @Override
        public void tick() {
            Source source = SOURCES.get(key);
            long now = now();
            if (source == null || source.loop != this || now - source.lastSeen > TIMEOUT || now < source.lastSeen ||
                    listener().distanceToSqr(source.position) > STOP_RANGE * STOP_RANGE) {
                if (source != null && source.loop == this) {
                    SOURCES.remove(key);
                }
                stop();
                return;
            }
            update();
        }
    }
}
