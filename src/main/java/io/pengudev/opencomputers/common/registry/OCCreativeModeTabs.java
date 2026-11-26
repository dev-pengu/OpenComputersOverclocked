package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.item.CreativeTabVariants;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.*;

import com.tterrag.registrate.util.entry.RegistryEntry;

public class OCCreativeModeTabs {

    public static RegistryEntry<CreativeModeTab> DEFAULT = OCRegistration.REGISTRATE
            .defaultCreativeTab("open_computers",
                    builder -> builder
                            .displayItems(
                                    new RegistrateDisplayItemsGenerator("open_computers", OCRegistration.REGISTRATE))
                            .icon(() -> new ItemStack(Items.DIRT))
                            .title(OCRegistration.REGISTRATE.addLang("ocGroup", Constants.resource("open_computers"),
                                    Constants.MOD_NAME))
                            .build())
            .register();

    public static void init() {}

    public static class RegistrateDisplayItemsGenerator implements CreativeModeTab.DisplayItemsGenerator {

        public final String name;
        public final OCRegistrate registrate;

        public RegistrateDisplayItemsGenerator(String name, OCRegistrate registrate) {
            this.name = name;
            this.registrate = registrate;
        }

        @Override
        public void accept(CreativeModeTab.ItemDisplayParameters itemDisplayParameters, CreativeModeTab.Output output) {
            var tab = registrate.get(name, Registries.CREATIVE_MODE_TAB);
            for (var entry : registrate.getAll(Registries.BLOCK)) {
                Item item = entry.get().asItem();
                if (item == Items.AIR)
                    continue;
                if (entry.get() instanceof CreativeTabVariants variants) {
                    variants.creativeTabStacks(itemDisplayParameters.holders()).forEach(output::accept);
                    continue;
                }
                output.accept(item);
            }
            for (var entry : registrate.getAll(Registries.ITEM)) {
                Item item = entry.get();
                if (item instanceof BlockItem)
                    continue;
                if (item instanceof CreativeTabVariants variants) {
                    variants.creativeTabStacks(itemDisplayParameters.holders()).forEach(output::accept);
                    continue;
                }
                output.accept(item);
            }
        }
    }
}
