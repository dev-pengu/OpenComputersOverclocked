package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.item.TabletItem;
import io.pengudev.opencomputers.common.item.data.DroneData;
import io.pengudev.opencomputers.common.item.data.MicrocontrollerData;
import io.pengudev.opencomputers.common.item.data.RobotData;
import io.pengudev.opencomputers.common.item.data.TabletData;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * A drone, microcontroller, robot or tablet and an EEPROM, anywhere in the grid: the device with the EEPROM swapped
 * in. The EEPROM it had is left in the grid where the device was.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class EepromSwapRecipe extends CustomRecipe implements ExampleRecipes {

    public EepromSwapRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private interface Device {

        List<ItemStack> parts();

        ItemStack result();
    }

    private static @Nullable Device device(ItemStack stack) {
        if (stack.is(OCItems.DRONE.get())) {
            DroneData data = new DroneData(stack);
            return device(data.components, data::createItemStack);
        }
        if (stack.is(OCBlocks.MICROCONTROLLER.get().asItem())) {
            MicrocontrollerData data = new MicrocontrollerData(stack);
            return device(data.components, () -> withName(data.createItemStack(), stack));
        }
        if (stack.is(OCBlocks.ROBOT.get().asItem())) {
            RobotData data = new RobotData(stack);
            return device(data.components, data::createItemStack);
        }
        if (stack.is(OCItems.TABLET.get())) {
            TabletData data = new TabletData(stack);
            return device(data.items, () -> {
                ItemStack result = stack.copyWithCount(1);
                data.save(result);
                result.removeTagKey(TabletItem.TAG_ID);
                return result;
            });
        }
        return null;
    }

    private static Device device(List<ItemStack> parts, java.util.function.Supplier<ItemStack> result) {
        return new Device() {

            @Override
            public List<ItemStack> parts() {
                return parts;
            }

            @Override
            public ItemStack result() {
                return result.get();
            }
        };
    }

    private static ItemStack withName(ItemStack result, ItemStack device) {
        if (device.hasCustomHoverName()) {
            result.setHoverName(device.getHoverName());
        }
        return result;
    }

    private static boolean isEeprom(ItemStack stack) {
        return stack.is(OCItems.EEPROM.get());
    }

    private record Parts(int deviceSlot, ItemStack device, ItemStack eeprom) {}

    private static @Nullable Parts parts(CraftingContainer container) {
        int deviceSlot = -1;
        ItemStack eeprom = ItemStack.EMPTY;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (deviceSlot < 0 && device(stack) != null) {
                deviceSlot = i;
            } else if (isEeprom(stack) && eeprom.isEmpty()) {
                eeprom = stack;
            } else {
                return null;
            }
        }
        return deviceSlot < 0 || eeprom.isEmpty() ? null :
                new Parts(deviceSlot, container.getItem(deviceSlot), eeprom);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return parts(container) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        Parts parts = parts(container);
        Device device = parts == null ? null : device(parts.device());
        if (device == null) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> list = device.parts();
        ItemStack eeprom = parts.eeprom().copyWithCount(1);
        int index = -1;
        for (int i = 0; i < list.size() && index < 0; i++) {
            if (isEeprom(list.get(i))) {
                index = i;
            }
        }
        for (int i = 0; i < list.size() && index < 0; i++) {
            if (list.get(i).isEmpty()) {
                index = i;
            }
        }
        if (index < 0) {
            list.add(eeprom);
        } else {
            list.set(index, eeprom);
        }
        return device.result();
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer container) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(container);
        Parts parts = parts(container);
        Device device = parts == null ? null : device(parts.device());
        if (device != null) {
            for (ItemStack stack : device.parts()) {
                if (isEeprom(stack)) {
                    remaining.set(parts.deviceSlot(), stack.copy());
                    break;
                }
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public List<CraftingRecipe> examples(RegistryAccess access) {
        ItemStack bios = OCItems.EEPROM.get().luaBios();
        ExampleRecipes.Builder examples = ExampleRecipes.examplesOf(this);
        List<ItemStack> drones = OCItems.DRONE.get().creativeTabStacks();
        for (ItemStack device : List.of(drones.isEmpty() ? new ItemStack(OCItems.DRONE.get()) : drones.get(0),
                new ItemStack(OCBlocks.MICROCONTROLLER.get()), new ItemStack(OCBlocks.ROBOT.get()),
                new ItemStack(OCItems.TABLET.get()))) {
            String name = ForgeRegistries.ITEMS.getKey(device.getItem()).getPath();
            examples.addCrafted(name, access, device, bios);
        }
        return examples.build();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OCRecipes.EEPROM_SWAP.get();
    }
}
