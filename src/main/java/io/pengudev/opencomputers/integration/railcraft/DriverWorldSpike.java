package io.pengudev.opencomputers.integration.railcraft;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;
import io.pengudev.opencomputers.integration.vanilla.ManagedBlockEntityEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import com.mojang.authlib.GameProfile;
import mods.railcraft.world.level.block.entity.worldspike.PersonalWorldSpikeBlockEntity;
import mods.railcraft.world.level.block.entity.worldspike.WorldSpikeBlockEntity;

/**
 * World spikes, Railcraft Reborn's anchors: their type and owner.
 */
public final class DriverWorldSpike extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return WorldSpikeBlockEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((WorldSpikeBlockEntity) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<WorldSpikeBlockEntity>
                                          implements NamedBlock {

        public Environment(WorldSpikeBlockEntity spike) {
            super(spike, "world_spike");
        }

        @Override
        public String preferredName() {
            return "world_spike";
        }

        @Callback(doc = "function():string -- Get the world spike's type: \"world\" or \"personal\".")
        public Object[] getType(Context context, Arguments args) {
            return new Object[] { target instanceof PersonalWorldSpikeBlockEntity ? "personal" : "world" };
        }

        @Callback(doc = "function():string -- Get the name of the player who placed the world spike (nil if unknown).")
        public Object[] getOwner(Context context, Arguments args) {
            return new Object[] { target.getOwner().map(GameProfile::getName).orElse(null) };
        }
    }
}
