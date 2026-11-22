package io.pengudev.opencomputers.server.component.gpu;

import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntConsumer;

/** The buffers in a graphics card's video memory, by index. Index 0 is reserved for the screen. */
public final class VideoRam {

    public static final int RESERVED_SCREEN_INDEX = 0;

    private final Map<Integer, GpuTextBuffer> buffers = new TreeMap<>();
    private final IntConsumer onDestroy;

    /**
     * @param onDestroy called with the index of each removed buffer
     */
    public VideoRam(IntConsumer onDestroy) {
        this.onDestroy = onDestroy;
    }

    public int[] indexes() {
        return buffers.keySet().stream().mapToInt(Integer::intValue).toArray();
    }

    public @Nullable GpuTextBuffer get(int index) {
        return buffers.get(index);
    }

    /** Adds the buffer under its id. Returns true if there already was a buffer under that id. */
    public boolean add(GpuTextBuffer buffer) {
        return buffers.put(buffer.id(), buffer) != null;
    }

    /** Removes the buffers. Returns the number of buffers that existed. */
    public int remove(int... indexes) {
        int count = 0;
        for (int index : indexes) {
            if (buffers.remove(index) != null) {
                onDestroy.accept(index);
                count++;
            }
        }
        return count;
    }

    public int removeAll() {
        return remove(indexes());
    }

    /** The lowest free index, starting at 1. */
    public int nextIndex() {
        int index = RESERVED_SCREEN_INDEX + 1;
        while (buffers.containsKey(index)) {
            index++;
        }
        return index;
    }

    /** The memory used by all buffers, in characters. */
    public int usedMemory() {
        int sum = 0;
        for (GpuTextBuffer buffer : buffers.values()) {
            sum += buffer.data().width() * buffer.data().height();
        }
        return sum;
    }
}
