package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.nanomachines.NanomachineController;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Nanomachines stay with the player whenever the game removes the player entity, which invalidates its capabilities:
 * on changing dimension (the same entity is revived), and on respawning after death or leaving the End through its
 * exit portal (where the old player is removed before {@link PlayerEvent.Clone} fires).
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NanomachineRespawnGameTests {

    private NanomachineRespawnGameTests() {}

    private static NanomachineController install(GameTestHelper helper, Player player) {
        NanomachinesAPIImpl.INSTANCE.installController(player);
        NanomachineController controller = NanomachinesAPIImpl.INSTANCE.getController(player);
        helper.assertTrue(controller != null, "the controller was installed");
        return controller;
    }

    /** Removes the old player and clones it into a new one, the way the game's PlayerList#respawn does. */
    private static Player respawn(GameTestHelper helper, Player original, boolean wasDeath) {
        original.remove(wasDeath ? Entity.RemovalReason.KILLED : Entity.RemovalReason.CHANGED_DIMENSION);
        helper.assertTrue(NanomachinesAPIImpl.INSTANCE.getController(original) == null,
                "a removed player's capabilities are unavailable");
        Player clone = helper.makeMockPlayer();
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(clone, original, wasDeath));
        return clone;
    }

    @GameTest(template = "empty")
    public static void nanomachinesSurviveLeavingTheEnd(GameTestHelper helper) {
        Player original = helper.makeMockPlayer();
        double energy = install(helper, original).getLocalBuffer();
        helper.assertTrue(energy > 0, "a new controller starts with some energy");

        Player clone = respawn(helper, original, false);

        NanomachineController controller = NanomachinesAPIImpl.INSTANCE.getController(clone);
        helper.assertTrue(controller != null, "the new player has the nanomachines");
        helper.assertTrue(controller.getLocalBuffer() == energy, "and keeps their energy");
        helper.succeed();
    }

    /**
     * Portals keep the player entity: ServerPlayer#changeDimension removes it from the old level (invalidating its
     * capabilities) and revives it.
     */
    @GameTest(template = "empty")
    public static void nanomachinesSurviveChangingDimension(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        NanomachineController controller = install(helper, player);
        LazyOptional<IEnergyStorage> cached = controller.energyCapability();

        player.remove(Entity.RemovalReason.CHANGED_DIMENSION);
        player.revive();

        helper.assertTrue(NanomachinesAPIImpl.INSTANCE.getController(player) == controller,
                "the player still has the same nanomachines");
        helper.assertFalse(cached.isPresent(), "handles cached before the change went invalid");
        helper.assertTrue(controller.energyCapability().isPresent(), "but the RF capability is available again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nanomachinesSurviveDeathDrained(GameTestHelper helper) {
        Player original = helper.makeMockPlayer();
        install(helper, original);

        Player clone = respawn(helper, original, true);

        NanomachineController controller = NanomachinesAPIImpl.INSTANCE.getController(clone);
        helper.assertTrue(controller != null, "the new player has the nanomachines");
        helper.assertTrue(controller.getLocalBuffer() == 0, "drained by dying");
        helper.succeed();
    }
}
