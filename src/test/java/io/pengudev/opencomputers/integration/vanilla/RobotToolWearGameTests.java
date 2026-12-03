package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.event.RobotUsedToolEvent;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Robots' tools wearing at the damage rate: durability and Forge Energy. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RobotToolWearGameTests {

    private RobotToolWearGameTests() {}

    @GameTest(template = "empty")
    public static void durabilityAndEnergy(GameTestHelper helper) {
        ItemStack pickaxeBefore = new ItemStack(Items.IRON_PICKAXE);
        ItemStack pickaxeAfter = pickaxeBefore.copy();
        pickaxeAfter.setDamageValue(10);
        RobotToolWear.onApplyDamageRate(new RobotUsedToolEvent.ApplyDamageRate(null, pickaxeBefore, pickaxeAfter,
                0.1));
        helper.assertTrue(pickaxeAfter.getDamageValue() == 1, "damage " + pickaxeAfter.getDamageValue());

        ItemStack bootsBefore = OCItems.HOVER_BOOTS.asStack();
        var storageBefore = RobotToolWear.energy(bootsBefore);
        helper.assertTrue(storageBefore != null, "hover boots have no energy");
        storageBefore.receiveEnergy(1000, false);
        int full = storageBefore.getEnergyStored();
        // The use took all of it: the same boots, empty.
        ItemStack bootsAfter = OCItems.HOVER_BOOTS.asStack();
        helper.assertTrue(full > 0 && RobotToolWear.energy(bootsAfter).getEnergyStored() == 0, "charge " + full);
        RobotToolWear.onApplyDamageRate(new RobotUsedToolEvent.ApplyDamageRate(null, bootsBefore, bootsAfter, 0.1));
        int restored = RobotToolWear.energy(bootsAfter).getEnergyStored();
        helper.assertTrue(Math.abs(restored - full * 0.9) <= 1, "used " + full + ", restored " + restored);
        helper.succeed();
    }
}
