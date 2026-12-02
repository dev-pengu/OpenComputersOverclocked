package io.pengudev.opencomputers.integration.forestry;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;
import io.pengudev.opencomputers.integration.vanilla.ManagedBlockEntityEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import forestry.api.IForestryApi;
import forestry.api.apiculture.IBeeHousing;
import forestry.api.genetics.ForestrySpeciesTypes;
import forestry.api.genetics.IMutation;
import forestry.api.genetics.ISpecies;
import forestry.api.genetics.capability.IIndividualHandlerItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Bee houses, apiaries, alvearies (any of their blocks) and hives: their bees, and the bee breeding data. */
public final class DriverBeeHousing extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return IBeeHousing.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((IBeeHousing) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<IBeeHousing> implements NamedBlock {

        public Environment(IBeeHousing housing) {
            super(housing, "bee_housing");
        }

        @Override
        public String preferredName() {
            return "bee_housing";
        }

        private static List<? extends IMutation<?>> mutations() {
            return IForestryApi.INSTANCE.getGeneticManager().getMutations(ForestrySpeciesTypes.BEE).getAllMutations();
        }

        @Callback(doc = "function():boolean -- Can the bees breed?")
        public Object[] canBreed(Context context, Arguments args) {
            return new Object[] { target.getBeekeepingLogic().canWork() };
        }

        @Callback(doc = "function():table -- Get the drone")
        public Object[] getDrone(Context context, Arguments args) {
            return new Object[] { IIndividualHandlerItem.getIndividual(target.getBeeInventory().getDrone()) };
        }

        @Callback(doc = "function():table -- Get the queen")
        public Object[] getQueen(Context context, Arguments args) {
            return new Object[] { IIndividualHandlerItem.getIndividual(target.getBeeInventory().getQueen()) };
        }

        @Callback(doc = "function():table -- Get the full breeding list thingy.")
        public Object[] getBeeBreedingData(Context context, Arguments args) {
            List<Map<String, Object>> result = new ArrayList<>();
            for (IMutation<?> mutation : mutations()) {
                Map<String, Object> entry = new HashMap<>();
                entry.put("allele1", mutation.getFirstParent().getDisplayName().getString());
                entry.put("allele2", mutation.getSecondParent().getDisplayName().getString());
                entry.put("result", mutation.getResult().getDisplayName().getString());
                entry.put("chance", mutation.getChance());
                entry.put("specialConditions", mutation.getSpecialConditions().stream().map(Component::getString)
                        .toArray(String[]::new));
                result.add(entry);
            }
            return new Object[] { result };
        }

        @Callback(doc = "function():table -- Get all known bees mutations")
        public Object[] listAllSpecies(Context context, Arguments args) {
            Set<ISpecies<?>> result = new LinkedHashSet<>();
            for (IMutation<?> mutation : mutations()) {
                result.add(mutation.getResult());
            }
            return new Object[] { result.toArray() };
        }

        @Callback(doc = "function(beeName:string):table -- Get the parents for a particular mutation")
        public Object[] getBeeParents(Context context, Arguments args) {
            String child = args.checkString(0).toLowerCase(Locale.ROOT);
            List<IMutation<?>> result = new ArrayList<>();
            for (IMutation<?> mutation : mutations()) {
                ISpecies<?> species = mutation.getResult();
                if (species.id().toString().equals(child) ||
                        species.getDisplayName().getString().toLowerCase(Locale.ROOT).equals(child)) {
                    result.add(mutation);
                }
            }
            return new Object[] { result.toArray() };
        }
    }
}
