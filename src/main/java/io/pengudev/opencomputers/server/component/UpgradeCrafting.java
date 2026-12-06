package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.internal.Agent;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A crafting upgrade: crafts with the top left 3x3 of the robot's inventory as the grid, its four slot wide rows
 * like the inventory's, as often as asked or possible, putting the results (and containers left over, like empty
 * buckets) into the inventory.
 */
public class UpgradeCrafting extends ManagedEnvironment implements DeviceInfo {

    private final Agent host;

    public UpgradeCrafting(Agent host) {
        this.host = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withComponent("crafting").create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Assembly controller",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "MultiCombinator-9S");
    }

    @Callback(doc = "function([count:number]):number -- Tries to craft the specified number of items in the top left area of the inventory.")
    public Object[] craft(Context context, Arguments args) {
        int wanted = Math.max(0, Math.min(64, args.optInteger(0, 64)));
        return craft(wanted);
    }

    private static final class Grid extends TransientCraftingContainer {

        Grid() {
            super(new AbstractContainerMenu(null, -1) {

                @Override
                public ItemStack quickMoveStack(Player player, int slot) {
                    return ItemStack.EMPTY;
                }

                @Override
                public boolean stillValid(Player player) {
                    return true;
                }
            }, 3, 3);
        }
    }

    private static int toParentSlot(int slot) {
        return (slot / 3) * 4 + slot % 3;
    }

    private void load(Grid grid) {
        Container inventory = host.mainInventory();
        for (int slot = 0; slot < 9; slot++) {
            int parent = toParentSlot(slot);
            grid.setItem(slot, parent < inventory.getContainerSize() ? inventory.getItem(parent).copy() :
                    ItemStack.EMPTY);
        }
    }

    private void save(Grid grid) {
        Container inventory = host.mainInventory();
        for (int slot = 0; slot < 9; slot++) {
            int parent = toParentSlot(slot);
            if (parent < inventory.getContainerSize()) {
                inventory.setItem(parent, grid.getItem(slot));
            }
        }
    }

    private Object[] craft(int wanted) {
        Level level = host.level();
        Player player = host.player();
        Grid grid = new Grid();
        load(grid);
        Optional<CraftingRecipe> first = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
        if (first.isEmpty()) {
            return new Object[] { false, 0 };
        }
        ItemStack original = first.get().assemble(grid, level.registryAccess());
        int crafted = 0;
        while (crafted < wanted) {
            Optional<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid,
                    level);
            if (recipe.isEmpty()) {
                break;
            }
            ItemStack result = recipe.get().assemble(grid, level.registryAccess());
            if (result.isEmpty() || !ItemStack.isSameItem(original, result)) {
                break;
            }
            crafted += result.getCount();
            result.onCraftedBy(level, player, result.getCount());
            ForgeEventFactory.firePlayerCraftingEvent(player, result, grid);
            ForgeHooks.setCraftingPlayer(player);
            NonNullList<ItemStack> remaining = recipe.get().getRemainingItems(grid);
            ForgeHooks.setCraftingPlayer(null);
            List<ItemStack> surplus = new ArrayList<>();
            for (int slot = 0; slot < 9; slot++) {
                if (!grid.getItem(slot).isEmpty()) {
                    grid.removeItem(slot, 1);
                }
                ItemStack container = remaining.get(slot);
                if (!container.isEmpty()) {
                    if (grid.getItem(slot).isEmpty()) {
                        grid.setItem(slot, container);
                    } else {
                        surplus.add(container);
                    }
                }
            }
            save(grid);
            AgentInventories.insertOrDrop(host, result);
            for (ItemStack stack : surplus) {
                AgentInventories.insertOrDrop(host, stack);
            }
            load(grid);
        }
        return new Object[] { true, crafted };
    }
}
