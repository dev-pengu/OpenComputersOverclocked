package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.common.redstone.RedstoneLinks;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

/**
 * The link methods of tier two redstone cards' {@code redstone} components, with a mod providing
 * {@link RedstoneLinks redstone links}: an analog signal on a frequency of two items (by id, nil for an empty slot).
 * Input changes are signaled as {@code redstone_changed} on side 7.
 */
public interface RedstoneLinkCallbacks {

    RedstoneLinkState link();

    @Callback(direct = true, doc = "function():number -- Get the redstone link input.")
    default Object[] getLinkInput(Context context, Arguments args) {
        return new Object[] { link().input() };
    }

    @Callback(direct = true, doc = "function():number -- Get the redstone link output.")
    default Object[] getLinkOutput(Context context, Arguments args) {
        return new Object[] { link().output() };
    }

    @Callback(doc = "function(value:number):number -- Set the redstone link output. Returns the previous value")
    default Object[] setLinkOutput(Context context, Arguments args) {
        int old = link().output();
        if (link().setOutput(Math.max(0, Math.min(15, args.checkInteger(0))))) {
            double delay = ConfigModules.get(ComputerConfig.class).redstoneDelay;
            if (delay > 0) {
                context.pause(delay);
            }
        }
        return new Object[] { old };
    }

    @Callback(direct = true,
              doc = "function():string, string -- Get the items of the redstone link frequency (nil for empty slots).")
    default Object[] getLinkFrequency(Context context, Arguments args) {
        return new Object[] { id(link().first()), id(link().second()) };
    }

    @Callback(doc = "function([first:string[, second:string]]):string, string -- Set the items of the redstone link frequency, by id (nil for empty slots). Returns the previous ones")
    default Object[] setLinkFrequency(Context context, Arguments args) {
        Object[] old = { id(link().first()), id(link().second()) };
        Item first = checkItem(args, 0);
        Item second = checkItem(args, 1);
        if (first != link().first() || second != link().second()) {
            link().setFrequency(first, second);
            context.pause(0.5);
        }
        return old;
    }

    private static @Nullable String id(Item item) {
        return item == Items.AIR ? null : String.valueOf(ForgeRegistries.ITEMS.getKey(item));
    }

    private static Item checkItem(Arguments args, int index) {
        String id = args.optString(index, null);
        if (id == null || id.isEmpty()) {
            return Items.AIR;
        }
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null || !ForgeRegistries.ITEMS.containsKey(key)) {
            throw new IllegalArgumentException("unknown item '" + id + "'");
        }
        return ForgeRegistries.ITEMS.getValue(key);
    }
}
