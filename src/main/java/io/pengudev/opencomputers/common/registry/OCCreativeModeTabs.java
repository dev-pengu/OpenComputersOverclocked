package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.item.CreativeTabVariants;
import io.pengudev.opencomputers.common.item.FacadeItem;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;

import com.tterrag.registrate.util.entry.RegistryEntry;

public class OCCreativeModeTabs {

    public static RegistryEntry<CreativeModeTab> DEFAULT = OCRegistration.REGISTRATE
            .defaultCreativeTab("open_computers",
                    builder -> builder
                            .displayItems(
                                    new RegistrateDisplayItemsGenerator("open_computers", OCRegistration.REGISTRATE))
                            .icon(OCBlocks.CASE_0::asStack)
                            .title(OCRegistration.REGISTRATE.addLang("ocGroup", Constants.resource("open_computers"),
                                    Constants.MOD_NAME))
                            .build())
            .register();

    public static RegistryEntry<CreativeModeTab> FACADES = OCRegistration.REGISTRATE
            .generic("facades", Registries.CREATIVE_MODE_TAB, () -> CreativeModeTab.builder()
                    .displayItems((parameters, output) -> OCItems.FACADE.get().creativeTabStacks()
                            .forEach(output::accept))
                    .icon(() -> FacadeItem.stack(Blocks.STONE_BRICKS))
                    .title(OCRegistration.REGISTRATE.addLang("ocGroup", Constants.resource("facades"),
                            Constants.MOD_NAME + " Facades"))
                    .withTabsBefore(Constants.resource("open_computers"))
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
                if (item instanceof BlockItem || item instanceof FacadeItem)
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
