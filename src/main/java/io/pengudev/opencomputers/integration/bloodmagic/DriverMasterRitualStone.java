package io.pengudev.opencomputers.integration.bloodmagic;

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

import wayoftime.bloodmagic.BloodMagic;
import wayoftime.bloodmagic.core.data.SoulNetwork;
import wayoftime.bloodmagic.ritual.IMasterRitualStone;
import wayoftime.bloodmagic.ritual.Ritual;
import wayoftime.bloodmagic.util.helper.NetworkHelper;
import wayoftime.bloodmagic.util.helper.PlayerHelper;

import java.util.UUID;

/** Master ritual stones: their owner, ritual and its state. */
public final class DriverMasterRitualStone extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return IMasterRitualStone.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((IMasterRitualStone) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<IMasterRitualStone>
                                          implements NamedBlock {

        public Environment(IMasterRitualStone stone) {
            super(stone, "master_ritual_stone");
        }

        @Override
        public String preferredName() {
            return "master_ritual_stone";
        }

        @Callback(doc = "function():string, string -- Get the name and UUID of the player owning this master ritual stone (nil if none).")
        public Object[] getOwner(Context context, Arguments args) {
            UUID owner = target.getOwner();
            if (owner == null) {
                return new Object[] { null };
            }
            return new Object[] { PlayerHelper.getUsernameFromUUID(owner), owner.toString() };
        }

        @Callback(doc = "function():number -- Get the life essence in the owner's soul network (nil if none).")
        public Object[] getOwnerEssence(Context context, Arguments args) {
            SoulNetwork network = target.getOwner() == null ? null : NetworkHelper.getSoulNetwork(target.getOwner());
            return new Object[] { network == null ? null : network.getCurrentEssence() };
        }

        @Callback(doc = "function():string -- Get the id of the current ritual, e.g. \"water\" (nil if none). It stays set while the ritual is paused by redstone.")
        public Object[] getCurrentRitual(Context context, Arguments args) {
            Ritual ritual = target.getCurrentRitual();
            return new Object[] { ritual == null ? null : BloodMagic.RITUAL_MANAGER.getId(ritual) };
        }

        @Callback(doc = "function():boolean -- Get whether the ritual is running.")
        public Object[] isActive(Context context, Arguments args) {
            return new Object[] { target.isActive() };
        }

        @Callback(doc = "function():number -- Get the remaining cooldown.")
        public Object[] getCooldown(Context context, Arguments args) {
            return new Object[] { target.getCooldown() };
        }

        @Callback(doc = "function():number -- Get the running time.")
        public Object[] getRunningTime(Context context, Arguments args) {
            return new Object[] { target.getRunningTime() };
        }

        @Callback(doc = "function():boolean -- Get whether the tanks are empty.")
        public Object[] areTanksEmpty(Context context, Arguments args) {
            return new Object[] { target.areTanksEmpty() };
        }
    }
}
