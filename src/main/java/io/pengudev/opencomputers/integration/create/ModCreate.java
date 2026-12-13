package io.pengudev.opencomputers.integration.create;

import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.integration.create.computer.CreateComputers;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

import com.simibubi.create.AllItems;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.Create;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Create integration: tier two redstone cards are redstone links; Create's blocks with computer support are
 * components next to adapters; Create's wrench removes our blocks.
 * Only loaded with Create present. Our blocks with block entities are tagged {@code forge:relocation_not_supported},
 * so contraptions leave them in place.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModCreate implements ContentIntegration<ModCreate> {

    private static ModCreate INSTANCE;

    public static ModCreate instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModCreate();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        CreateRedstoneLinks.register();
        CreateComputers.register(drivers);
    }

    @Override
    public void registerEvents(IEventBus modBus, IEventBus forgeBus) {
        forgeBus.addListener(EventPriority.LOW, ModCreate::onRightClickBlock);
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        if (event.isCanceled() || !player.isShiftKeyDown() || !AllItems.WRENCH.isIn(event.getItemStack()) ||
                !player.mayBuild() || !level.mayInteract(player, event.getPos()) ||
                !Wrenches.canRemove(level.getBlockState(event.getPos()))) {
            return;
        }
        InteractionResult result = Wrenches.remove(level, event.getPos(), player, event.getItemStack());
        if (result == InteractionResult.CONSUME) {
            AllSoundEvents.WRENCH_REMOVE.playOnServer(level, event.getPos(), 1,
                    Create.RANDOM.nextFloat() * .5f + .5f);
        }
        event.setCanceled(true);
        event.setCancellationResult(level.isClientSide() ? InteractionResult.SUCCESS : result);
    }
}
