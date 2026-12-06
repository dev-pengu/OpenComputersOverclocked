package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.HostAware;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Agent;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.HoverUpgradeItem;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.UpgradeAngel;
import io.pengudev.opencomputers.server.component.UpgradeCrafting;
import io.pengudev.opencomputers.server.component.UpgradeExperience;
import io.pengudev.opencomputers.server.component.UpgradeGenerator;
import io.pengudev.opencomputers.server.component.UpgradeLeash;
import io.pengudev.opencomputers.server.component.UpgradeTrading;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The drivers for the upgrades only robots (and drones) use: angel, crafting, experience, generator, hover, leash
 * and trading upgrades.
 */
public final class DriverAgentUpgrade extends ItemDriver implements HostAware {

    public static final DriverAgentUpgrade ANGEL = new DriverAgentUpgrade(OCItems.ANGEL_UPGRADE::get, 1,
            Agent.class, UpgradeAngel.class, host -> new UpgradeAngel());
    public static final DriverAgentUpgrade CRAFTING = new DriverAgentUpgrade(OCItems.CRAFTING_UPGRADE::get, 1,
            Agent.class, UpgradeCrafting.class, host -> new UpgradeCrafting((Agent) host));
    public static final DriverAgentUpgrade EXPERIENCE = new DriverAgentUpgrade(OCItems.EXPERIENCE_UPGRADE::get, 2,
            Agent.class, UpgradeExperience.class, host -> new UpgradeExperience((Agent) host));
    public static final DriverAgentUpgrade GENERATOR = new DriverAgentUpgrade(OCItems.GENERATOR_UPGRADE::get, 1,
            Agent.class, UpgradeGenerator.class, host -> new UpgradeGenerator((Agent) host));
    public static final DriverAgentUpgrade HOVER_0 = new DriverAgentUpgrade(OCItems.HOVER_UPGRADE_0::get, 0,
            Agent.class, null, host -> null);
    public static final DriverAgentUpgrade HOVER_1 = new DriverAgentUpgrade(OCItems.HOVER_UPGRADE_1::get, 1,
            Agent.class, null, host -> null);
    public static final DriverAgentUpgrade LEASH = new DriverAgentUpgrade(OCItems.LEASH_UPGRADE::get, 0,
            EnvironmentHost.class, UpgradeLeash.class, DriverAgentUpgrade::leash);
    public static final DriverAgentUpgrade TRADING = new DriverAgentUpgrade(OCItems.TRADING_UPGRADE::get, 1,
            EnvironmentHost.class, UpgradeTrading.class, UpgradeTrading::new);

    public static final List<DriverAgentUpgrade> ALL = List.of(ANGEL, CRAFTING, EXPERIENCE, GENERATOR, HOVER_0,
            HOVER_1, LEASH, TRADING);
    public static final EnvironmentProvider PROVIDER = stack -> {
        for (DriverAgentUpgrade driver : ALL) {
            if (driver.worksWith(stack)) {
                return driver.environment;
            }
        }
        return null;
    };

    private final Supplier<Item> item;
    private final int tier;
    private final Class<?> hostType;
    private final @Nullable Class<?> environment;
    private final Function<EnvironmentHost, ManagedEnvironment> factory;

    private DriverAgentUpgrade(Supplier<Item> item, int tier, Class<?> hostType, @Nullable Class<?> environment,
                               Function<EnvironmentHost, ManagedEnvironment> factory) {
        this.item = item;
        this.tier = tier;
        this.hostType = hostType;
        this.environment = environment;
        this.factory = factory;
    }

    private static @Nullable ManagedEnvironment leash(EnvironmentHost host) {
        return host instanceof Entity ? create(host) : null;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Entity & EnvironmentHost> UpgradeLeash create(EnvironmentHost host) {
        return new UpgradeLeash((T) host);
    }

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(item.get());
    }

    @Override
    public boolean worksWith(ItemStack stack, Class<? extends EnvironmentHost> host) {
        return worksWith(stack) && hostType.isAssignableFrom(host);
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) || !hostType.isInstance(host) ? null : factory.apply(host);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }

    @Override
    public int tier(ItemStack stack) {
        return stack.getItem() instanceof HoverUpgradeItem hover ? hover.tier() : tier;
    }
}
