package io.pengudev.opencomputers.client.audio;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ClientConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Computers' internal speakers: square wave tones generated on the fly and played through OpenAL, next to Minecraft's
 * own sounds. Each beep gets its own source and buffer, freed in the tick after it finished.
 * <p>
 * Some sound cards run out of memory for sources; then beeps fall back to note block harp notes for the rest of the
 * session, as in the original.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Beeper {

    private static final int SAMPLE_RATE = 44100;
    /** The pause between the tones of a pattern. */
    private static final int PAUSE_MS = 50;
    /** At most this many beeps play at once, so a room of beeping computers can't take all of OpenAL's sources. */
    private static final int MAX_SOURCES = 16;
    /** The pitch-1 note of the harp sample (F#4), to map frequencies onto it in the fallback. */
    private static final float HARP_BASE_FREQUENCY = 369.99f;

    private record Source(long context, int source, int buffer) {}

    private static final List<Source> SOURCES = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static boolean fallback;

    private Beeper() {}

    /**
     * Plays the pattern at the position: a short tone of the duration for each {@code .}, a tone twice as long for
     * any other character.
     */
    public static void play(Vec3 position, String pattern, int frequency, int durationMs) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientConfig config = ConfigModules.get(ClientConfig.class);
        if (pattern.isEmpty() || config.beepVolume <= 0 || config.beepRadius <= 0) {
            return;
        }
        double distance = minecraft.gameRenderer.getMainCamera().getPosition().distanceTo(position);
        float gain = (float) (Math.max(0, 1 - distance / config.beepRadius) *
                minecraft.options.getSoundSourceVolume(SoundSource.BLOCKS) * config.soundVolume);
        if (gain <= 0) {
            return;
        }
        if (fallback) {
            playFallback(minecraft, position, pattern, frequency, durationMs, gain);
        } else {
            playTone(position, pattern, frequency, durationMs, gain, config.beepVolume);
        }
    }

    private static void playTone(Vec3 position, String pattern, int frequency, int durationMs, float gain,
                                 int amplitude) {
        long context = ALC10.alcGetCurrentContext();
        if (context == 0 || SOURCES.size() >= MAX_SOURCES) {
            return;
        }
        ByteBuffer data = squareWave(pattern, frequency, durationMs, amplitude);

        AL10.alGetError(); // clear errors left by others
        int buffer = AL10.alGenBuffers();
        if (failed("generating a buffer")) {
            return;
        }
        AL10.alBufferData(buffer, AL10.AL_FORMAT_MONO8, data, SAMPLE_RATE);
        if (failed("filling a buffer")) {
            AL10.alDeleteBuffers(buffer);
            return;
        }
        int source = AL10.alGenSources();
        if (failed("generating a source")) {
            AL10.alDeleteBuffers(buffer);
            return;
        }
        AL10.alSourceQueueBuffers(source, buffer);
        AL10.alSource3f(source, AL10.AL_POSITION, (float) position.x, (float) position.y, (float) position.z);
        // The distance falloff is in the gain, so OpenAL only positions the sound.
        AL10.alSourcef(source, AL10.AL_ROLLOFF_FACTOR, 0);
        AL10.alSourcef(source, AL10.AL_GAIN, gain * 0.3f);
        AL10.alSourcePlay(source);
        if (failed("playing a source")) {
            AL10.alDeleteSources(source);
            AL10.alDeleteBuffers(buffer);
            return;
        }
        SOURCES.add(new Source(context, source, buffer));
    }

    /** 8-bit unsigned mono samples of the pattern's tones, with pauses between them. */
    static ByteBuffer squareWave(String pattern, int frequency, int durationMs, int amplitude) {
        int pauseSamples = PAUSE_MS * SAMPLE_RATE / 1000;
        int[] toneSamples = new int[pattern.length()];
        int total = pauseSamples * (pattern.length() - 1);
        for (int i = 0; i < pattern.length(); i++) {
            int ms = pattern.charAt(i) == '.' ? durationMs : 2 * durationMs;
            toneSamples[i] = ms * SAMPLE_RATE / 1000;
            total += toneSamples[i];
        }
        ByteBuffer data = BufferUtils.createByteBuffer(total);
        byte high = (byte) (128 + amplitude);
        byte low = (byte) (128 - amplitude);
        float step = frequency / (float) SAMPLE_RATE;
        float phase = 0;
        for (int i = 0; i < toneSamples.length; i++) {
            for (int sample = 0; sample < toneSamples[i]; sample++) {
                data.put(phase < 0.5f ? high : low);
                phase += step;
                if (phase >= 1) {
                    phase -= 1;
                }
            }
            if (i < toneSamples.length - 1) {
                for (int sample = 0; sample < pauseSamples; sample++) {
                    data.put((byte) 128);
                }
            }
        }
        return data.flip();
    }

    /** Whether the last OpenAL call failed, logged. Running out of memory switches to the fallback for good. */
    private static boolean failed(String what) {
        int error = AL10.alGetError();
        if (error == AL10.AL_NO_ERROR) {
            return false;
        }
        if (error == AL10.AL_OUT_OF_MEMORY) {
            OpenComputers.log().info("Couldn't play a computer speaker sound because the sound card ran out of " +
                    "memory. Computer speakers play note block sounds instead from now on.");
            fallback = true;
        } else {
            OpenComputers.log().warn("OpenAL error {} {} for a computer speaker sound.", error, what);
        }
        return true;
    }

    private static void playFallback(Minecraft minecraft, Vec3 position, String pattern, int frequency,
                                     int durationMs, float gain) {
        float pitch = Mth.clamp(frequency / HARP_BASE_FREQUENCY, 0.5f, 2f);
        int delay = 0;
        for (int i = 0; i < pattern.length(); i++) {
            SimpleSoundInstance note = new SimpleSoundInstance(SoundEvents.NOTE_BLOCK_HARP.get(), SoundSource.BLOCKS,
                    gain, pitch, RANDOM, position.x, position.y, position.z);
            if (delay == 0) {
                minecraft.getSoundManager().play(note);
            } else {
                minecraft.getSoundManager().playDelayed(note, delay);
            }
            int ms = (pattern.charAt(i) == '.' ? durationMs : 2 * durationMs) + PAUSE_MS;
            delay += Math.max(1, ms * 20 / 1000);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || SOURCES.isEmpty()) {
            return;
        }
        long context = ALC10.alcGetCurrentContext();
        Iterator<Source> it = SOURCES.iterator();
        while (it.hasNext()) {
            Source source = it.next();
            if (source.context() != context) {
                // The sound engine was restarted (e.g. the output device changed), which freed everything.
                it.remove();
            } else if (AL10.alGetSourcei(source.source(), AL10.AL_SOURCE_STATE) != AL10.AL_PLAYING) {
                AL10.alDeleteSources(source.source());
                AL10.alDeleteBuffers(source.buffer());
                it.remove();
            }
        }
        AL10.alGetError();
    }
}
