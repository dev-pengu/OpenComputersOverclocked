package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.common.agent.AgentInventory;
import io.pengudev.opencomputers.common.robot.Robot;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

public class RobotInventoryController extends AgentInventoryController {

    private final Robot robot;

    public RobotInventoryController(Robot robot) {
        super(robot);
        this.robot = robot;
    }

    @Override
    public Direction checkSide(Arguments args, int index) {
        return RobotTankController.checkRobotSide(robot, args, index);
    }

    @Callback(doc = "function():boolean -- Swaps the equipped tool with the content of the currently selected inventory slot.")
    public Object[] equip(Context context, Arguments args) {
        AgentInventory inventory = robot.inventory();
        if (inventory.inventorySize() == 0) {
            return new Object[] { false };
        }
        int slot = inventory.selectedSlot();
        ItemStack equipped = inventory.tool();
        ItemStack selected = inventory.inventoryItem(slot);
        inventory.setTool(selected);
        inventory.setInventoryItem(slot, equipped);
        return new Object[] { true };
    }
}
