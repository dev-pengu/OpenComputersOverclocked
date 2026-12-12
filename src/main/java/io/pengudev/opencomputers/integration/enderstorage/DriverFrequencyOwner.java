package io.pengudev.opencomputers.integration.enderstorage;

import io.pengudev.opencomputers.Constants.ErrorMessage;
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

import codechicken.enderstorage.api.Frequency;
import codechicken.enderstorage.tile.TileFrequencyOwner;
import codechicken.lib.colour.EnumColour;

/**
 * EnderStorage's ender chests and tanks: their frequency. Frequencies are numbers made of the
 * three colors' wool indices, {@code left << 8 | middle << 4 | right}, so programs written for it keep working.
 * An alternative api is exposed using the colors api if desired.
 */
public final class DriverFrequencyOwner extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return TileFrequencyOwner.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((TileFrequencyOwner) level.getBlockEntity(pos));
    }

    static int encode(Frequency frequency) {
        return frequency.getLeft().getWoolMeta() << 8 | frequency.getMiddle().getWoolMeta() << 4 |
                frequency.getRight().getWoolMeta();
    }

    static EnumColour[] decode(int frequency) {
        return new EnumColour[] { EnumColour.fromWoolMeta(frequency >> 8 & 0xF),
                EnumColour.fromWoolMeta(frequency >> 4 & 0xF), EnumColour.fromWoolMeta(frequency & 0xF) };
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<TileFrequencyOwner>
                                          implements NamedBlock {

        public Environment(TileFrequencyOwner owner) {
            super(owner, "ender_storage");
        }

        @Override
        public String preferredName() {
            return "ender_storage";
        }

        @Callback(doc = "function():number -- Get the currently set frequency.")
        public Object[] getFrequency(Context context, Arguments args) {
            return new Object[] { encode(target.getFrequency()) };
        }

        @Callback(doc = "function(value:number) -- Set the frequency. Who would have thought?!")
        public Object[] setFrequency(Context context, Arguments args) {
            int frequency = args.checkInteger(0);
            if ((frequency & 0xFFF) != frequency) {
                throw new IllegalArgumentException(ErrorMessage.INVALID_FREQUENCY);
            }
            setColors(decode(frequency));
            return null;
        }

        @Callback(doc = "function():number, number, number -- Get the frequency's left, middle and right color, as values of the colors API.")
        public Object[] getFrequencyWithColor(Context context, Arguments args) {
            Frequency frequency = target.getFrequency();
            return new Object[] { frequency.getLeft().getWoolMeta(), frequency.getMiddle().getWoolMeta(),
                    frequency.getRight().getWoolMeta() };
        }

        @Callback(doc = "function(left:number, middle:number, right:number) -- Set the frequency's colors, as values of the colors API (e.g. colors.red).")
        public Object[] setFrequencyWithColor(Context context, Arguments args) {
            EnumColour[] colors = new EnumColour[3];
            for (int i = 0; i < colors.length; i++) {
                int color = args.checkInteger(i);
                if ((color & 0xF) != color) {
                    throw new IllegalArgumentException(ErrorMessage.INVALID_COLOR);
                }
                colors[i] = EnumColour.fromWoolMeta(color);
            }
            setColors(colors);
            return null;
        }

        private void setColors(EnumColour[] colors) {
            // Only the colors change: a personal chest stays its owner's.
            target.setFreq(target.getFrequency().copy().set(colors));
        }

        @Callback(doc = "function():string -- Get the name of the owner, which is usually a player's name or 'global'.")
        public Object[] getOwner(Context context, Arguments args) {
            Frequency frequency = target.getFrequency();
            return new Object[] { frequency.hasOwner() ? frequency.getOwnerName().getString() : "global" };
        }
    }
}
