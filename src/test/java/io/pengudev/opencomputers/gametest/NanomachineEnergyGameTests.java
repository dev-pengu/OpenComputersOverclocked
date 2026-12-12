package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.nanomachines.NanomachineController;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The nanomachines' RF capability, which chargers reach through the stand-in stack: one handle per controller, which
 * other mods may cache, and which must go invalid once the controller is gone.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NanomachineEnergyGameTests {

    private NanomachineEnergyGameTests() {}

    private static NanomachineController install(GameTestHelper helper, Player player) {
        NanomachinesAPIImpl.INSTANCE.installController(player);
        NanomachineController controller = NanomachinesAPIImpl.INSTANCE.getController(player);
        helper.assertTrue(controller != null, "the controller was installed");
        return controller;
    }

    @GameTest(template = "empty")
    public static void energyHandleIsCachedAndInvalidatedOnUninstall(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        NanomachineController controller = install(helper, player);

        LazyOptional<IEnergyStorage> handle = controller.energyCapability();
        helper.assertTrue(handle.isPresent(), "the controller has RF storage");
        helper.assertTrue(handle == controller.energyCapability(), "every lookup returns the same handle");

        NanomachinesAPIImpl.INSTANCE.uninstallController(player);
        helper.assertFalse(handle.isPresent(), "a cached handle goes invalid when the controller is removed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void energyHandleIsInvalidatedWithThePlayersCapabilities(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        LazyOptional<IEnergyStorage> handle = install(helper, player).energyCapability();

        // What happens when the player is removed, e.g. on logging out.
        player.invalidateCaps();
        helper.assertFalse(handle.isPresent(), "a cached handle goes invalid with the player");
        helper.succeed();
    }
}
