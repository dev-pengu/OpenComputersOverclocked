package io.pengudev.opencomputers.common.registry;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import com.tterrag.registrate.AbstractRegistrate;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.atomic.AtomicBoolean;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class OCRegistrate extends AbstractRegistrate<OCRegistrate> {

    private final AtomicBoolean registered = new AtomicBoolean(false);

    protected OCRegistrate(String modId) {
        super(modId);
    }

    @NotNull
    public static OCRegistrate create(String modId) {
        return new OCRegistrate(modId);
    }

    public void registerRegistrate() {
        registerEventListeners(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
