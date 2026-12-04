package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.manual.ManualBook;
import io.pengudev.opencomputers.common.manual.RegisteredManual;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import com.tterrag.registrate.AbstractRegistrate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class OCRegistrate extends AbstractRegistrate<OCRegistrate> {

    private final AtomicBoolean registered = new AtomicBoolean(false);
    private final List<RegisteredManual> manuals = new ArrayList<>();

    protected OCRegistrate(String modId) {
        super(modId);
    }

    public static OCRegistrate create(String modId) {
        return new OCRegistrate(modId);
    }

    public void registerRegistrate() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        registerEventListeners(bus);
        bus.addListener(this::loadManuals);
    }

    /**
     * Registers a manual, which the Data Pad shows, defined by the given function. It's built and checked at the end
     * of common setup, after everyone has added content, and problems stop the game loading. Register manuals before
     * {@link #registerRegistrate}, like everything else.
     */
    public synchronized RegisteredManual manual(String name, Consumer<ManualBook.Builder> definition) {
        RegisteredManual manual = new RegisteredManual(Constants.resource(getModid(), name), definition);
        if (manuals.stream().anyMatch(other -> other.id().equals(manual.id()))) {
            throw new IllegalArgumentException("Manual " + manual.id() + " is registered twice");
        }
        manuals.add(manual);
        return manual;
    }

    // After every mod's common setup, so their content is in, and items are registered.
    private void loadManuals(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> manuals.forEach(RegisteredManual::get));
    }
}
