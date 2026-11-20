package io.pengudev.opencomputers.api.machine;

import io.pengudev.opencomputers.api.Persistable;
import net.minecraft.world.item.ItemStack;

import java.lang.annotation.*;

/**
 * This interface abstracts away any language specific details for the machine. This allows other languages to be
 * introduced later at some point
 */
public interface Architecture extends Persistable {
    /**
     * Used to check if the machine is fully initialized. If this is false no signals for detected components will be
     * generated. Avoids duplicate signals if <tt>component_added</tt> signals are generated in the language's startup
     * script, for already present components (see Lua's init.lua script).
     * <br>
     * This is also used to check whether limits on direct calls should be enforced or not - this allows a quick boot
     * phase in the language's kernel logic before switching to business-as-usual.
     * @return whether the machine is fully initialized
     */
    boolean isInitialized();

    /**
     * This is called when the amount of memory in the machine may have changed. This is usually triggered by the owner
     * when its composition changes. The amount of memory should be computed from the list of components given. The
     * architecture should immediately apply the new memory size.
     * @param components the components to use for computing the total memory
     * @return whether any memory is present at all
     */
    boolean recomputeMemory(Iterable<ItemStack> components);

    /**
     * Called when a machine starts up. Used to (re-)initialize the underlying architecture logic. This also sets up any
     * built-in APIs for the underlying language, such as querying available memory, listing and interacting with
     * components and so on. If this returns <tt>false</tt> the machine fails to start.
     * <br>
     * The owning machine has not necessarily been connected to a network when this is called, in case this is called
     * from the machine's load logic. Use {@link #onConnect()} for additional initialization that depends on a node
     * network
     * @return whether the architecture was initialized successfully
     */
    boolean initialize();

    /**
     * Called when a machine is stopped. Used to clean up any handles, memory, and so on.
     */
    void close();

    /**
     * Performs a synchronized call initialized in a previous call to {@link #runThreaded(boolean)}. This method is
     * invoked from the main server thread, meaning it is safe to interact with the world without having to perform
     * manual synchronization.
     * <br>
     * This method is expected to leave the architecture in a state so it is prepared to next be called with
     * <tt>runThreaded(true)</tt>
     */
    void runSynchronized();

    /**
     * Continues execution of the machine. The first call may be used to initialize the machine. After that the
     * architecture should return <tt>true</tt> from {@link #isInitialized()}.
     * <br>
     * The resumed state is either a return from a synchronized call, when a synchronized call, when a synchronized
     * call has been completed (via <tt>runSynchronized</tt>), or a normal yield in all other cases (sleep, interrupt,
     * boot, ...).
     * <br>
     * This is expected to return within a very short time, usually. This is expected to consume a single signal if one
     * is present and return. If returning from a synchronized call this should consume no signal
     * @param isSynchronizedReturn whether the architecture is resumed from an earlier synchronized call.
     * @return the result of the execution. Used to determine the new state.
     */
    ExecutionResult runThreaded(boolean isSynchronizedReturn);

    /**
     * Called when a new signal is queued in the hosting {@link Machine}. Depending on how the architecture is
     * structured, this callback may not be needed. If it is desired to react to signals outside of pulling from a
     * queue, this method can be used to react while in a {@link #runThreaded(boolean)} call.
     * <br>
     * Keep in mind that this may be called from any random thread, since {@link Context#signal(String, Object...)} does
     * not require being called from a specific thread.
     */
    void onSignal();

    /**
     * Called when the owning machine was connected to the component network. This can be useful for connecting custom
     * file systems (read only memory) in case {@link #initialize()} was called from the machine's load logic (where it
     * was not yet connected to the network).
     */
    void onConnect();

    /**
     * Architectures can be annotated with this to provide a nice display name. This is used when the name of an
     * architecture has to be displayed to the user, such as when cycling architectures on a CPU
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    @interface Name {
        String value();
    }

    /**
     * Architectures flagged with this annotation can potentially run without any additional memory installed on the
     * computer. Use this to allow assembly of devices such as microcontrollers without any memory being installed in
     * them while an architecture is being used by the CPU being installed. Note to actually make the machine start up
     * {@link #recomputeMemory(Iterable)} myst always return <tt>true</tt>
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    @Inherited
    @interface NoMemoryRequirements { }
}
