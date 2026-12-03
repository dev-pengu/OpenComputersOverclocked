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

import wayoftime.bloodmagic.altar.IBloodAltar;

/** Blood altars: their blood, tier, crafting progress and rune multipliers. */
public final class DriverBloodAltar extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return IBloodAltar.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((IBloodAltar) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<IBloodAltar> implements NamedBlock {

        public Environment(IBloodAltar altar) {
            super(altar, "blood_altar");
        }

        @Override
        public String preferredName() {
            return "blood_altar";
        }

        @Callback(doc = "function():number -- Get the capacity of the main tank.")
        public Object[] getCapacity(Context context, Arguments args) {
            return new Object[] { target.getCapacity() };
        }

        @Callback(doc = "function():number -- Get the amount of blood currently contained by this altar.")
        public Object[] getCurrentBlood(Context context, Arguments args) {
            return new Object[] { target.getCurrentBlood() };
        }

        @Callback(doc = "function():number -- Get the current tier.")
        public Object[] getTier(Context context, Arguments args) {
            return new Object[] { target.getTier() };
        }

        @Callback(doc = "function():number -- Get the progress of the current craft, in blood put into it.")
        public Object[] getProgress(Context context, Arguments args) {
            return new Object[] { target.getProgress() };
        }

        @Callback(doc = "function():number -- Get the blood the current craft needs in total (0 when not crafting).")
        public Object[] getLiquidRequired(Context context, Arguments args) {
            return new Object[] { target.getLiquidRequired() };
        }

        @Callback(doc = "function():boolean -- Get whether the altar is crafting.")
        public Object[] isActive(Context context, Arguments args) {
            return new Object[] { target.isActive() };
        }

        @Callback(doc = "function():number -- Get the sacrifice multiplier.")
        public Object[] getSacrificeMultiplier(Context context, Arguments args) {
            return new Object[] { target.getSacrificeMultiplier() };
        }

        @Callback(doc = "function():number -- Get the self sacrifice multiplier.")
        public Object[] getSelfSacrificeMultiplier(Context context, Arguments args) {
            return new Object[] { target.getSelfSacrificeMultiplier() };
        }

        @Callback(doc = "function():number -- Get the orb multiplier.")
        public Object[] getOrbMultiplier(Context context, Arguments args) {
            return new Object[] { target.getOrbMultiplier() };
        }

        @Callback(doc = "function():number -- Get the dislocation multiplier.")
        public Object[] getDislocationMultiplier(Context context, Arguments args) {
            return new Object[] { target.getDislocationMultiplier() };
        }

        @Callback(doc = "function():number -- Get the consumption multiplier (speed runes).")
        public Object[] getConsumptionMultiplier(Context context, Arguments args) {
            return new Object[] { target.getConsumptionMultiplier() };
        }

        @Callback(doc = "function():number -- Get the blood consumed per tick while crafting.")
        public Object[] getConsumptionRate(Context context, Arguments args) {
            return new Object[] { target.getConsumptionRate() };
        }

        @Callback(doc = "function():number -- Get the capacity of the input and output buffers.")
        public Object[] getBufferCapacity(Context context, Arguments args) {
            return new Object[] { target.getBufferCapacity() };
        }

        @Callback(doc = "function():number -- Get the stored charge (charging runes).")
        public Object[] getTotalCharge(Context context, Arguments args) {
            return new Object[] { target.getTotalCharge() };
        }

        @Callback(doc = "function():number -- Get the charge gained per charging cycle.")
        public Object[] getChargingRate(Context context, Arguments args) {
            return new Object[] { target.getChargingRate() };
        }

        @Callback(doc = "function():number -- Get the ticks between charging cycles.")
        public Object[] getChargingFrequency(Context context, Arguments args) {
            return new Object[] { target.getChargingFrequency() };
        }
    }
}
