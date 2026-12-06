package io.pengudev.opencomputers.integration.create.computer;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.compat.computercraft.events.ComputerEvent;
import com.simibubi.create.compat.computercraft.events.KineticsChangeEvent;
import com.simibubi.create.content.contraptions.chassis.StickerBlock;
import com.simibubi.create.content.contraptions.chassis.StickerBlockEntity;
import com.simibubi.create.content.kinetics.gauge.SpeedGaugeBlockEntity;
import com.simibubi.create.content.kinetics.gauge.StressGaugeBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;
import com.simibubi.create.content.kinetics.transmission.sequencer.Instruction;
import com.simibubi.create.content.kinetics.transmission.sequencer.InstructionSpeedModifiers;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencerInstructions;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

/** Create's kinetic blocks and stickers. */
final class KineticEnvironments {

    private KineticEnvironments() {}

    static final class SpeedController extends CreateEnvironment<SpeedControllerBlockEntity> {

        SpeedController(SpeedControllerBlockEntity blockEntity) {
            super(blockEntity, "create_rotation_speed_controller");
        }

        @Callback(doc = "function(speed:number) -- Set the target speed in RPM (-256 to 256).")
        public Object[] setTargetSpeed(Context context, Arguments args) {
            target.targetSpeed.setValue(args.checkInteger(0));
            return null;
        }

        @Callback(direct = true, doc = "function():number -- Get the target speed in RPM.")
        public Object[] getTargetSpeed(Context context, Arguments args) {
            return new Object[] { (float) target.targetSpeed.getValue() };
        }
    }

    static final class CreativeMotor extends CreateEnvironment<CreativeMotorBlockEntity> {

        CreativeMotor(CreativeMotorBlockEntity blockEntity) {
            super(blockEntity, "create_creative_motor");
        }

        private ScrollValueBehaviour speed() {
            return target.generatedSpeed;
        }

        @Callback(doc = "function(speed:number) -- Set the generated speed in RPM (-256 to 256).")
        public Object[] setGeneratedSpeed(Context context, Arguments args) {
            speed().setValue(args.checkInteger(0));
            return null;
        }

        @Callback(direct = true, doc = "function():number -- Get the generated speed in RPM.")
        public Object[] getGeneratedSpeed(Context context, Arguments args) {
            return new Object[] { (float) speed().getValue() };
        }
    }

    /** Signals {@code speed_change(address, speed)}, 0 while overstressed. */
    static final class Speedometer extends CreateEnvironment<SpeedGaugeBlockEntity> {

        Speedometer(SpeedGaugeBlockEntity blockEntity) {
            super(blockEntity, "create_speedometer");
        }

        @Callback(direct = true, doc = "function():number -- Get the speed in RPM.")
        public Object[] getSpeed(Context context, Arguments args) {
            return new Object[] { target.getSpeed() };
        }

        @Override
        public void onComputerEvent(ComputerEvent event) {
            if (event instanceof KineticsChangeEvent change) {
                signal("speed_change", change.overStressed ? 0 : change.speed);
            }
        }
    }

    /** Signals {@code stress_change(address, stress, capacity)} and {@code overstressed(address)}. */
    static final class Stressometer extends CreateEnvironment<StressGaugeBlockEntity> {

        Stressometer(StressGaugeBlockEntity blockEntity) {
            super(blockEntity, "create_stressometer");
        }

        @Callback(direct = true, doc = "function():number -- Get the stress on the kinetic network.")
        public Object[] getStress(Context context, Arguments args) {
            return new Object[] { target.getNetworkStress() };
        }

        @Callback(direct = true, doc = "function():number -- Get the stress capacity of the kinetic network.")
        public Object[] getStressCapacity(Context context, Arguments args) {
            return new Object[] { target.getNetworkCapacity() };
        }

        @Override
        public void onComputerEvent(ComputerEvent event) {
            if (event instanceof KineticsChangeEvent change) {
                if (change.overStressed) {
                    signal("overstressed");
                } else {
                    signal("stress_change", change.stress, change.capacity);
                }
            }
        }
    }

    static final class SequencedGearshift extends CreateEnvironment<SequencedGearshiftBlockEntity> {

        SequencedGearshift(SequencedGearshiftBlockEntity blockEntity) {
            super(blockEntity, "create_sequenced_gearshift");
        }

        @Callback(doc = "function(degrees:number[, modifier:number]) -- Rotate by an angle, at the speed times " +
                "the modifier (1, 2, -1 or -2).")
        public Object[] rotate(Context context, Arguments args) {
            run(args, SequencerInstructions.TURN_ANGLE);
            return null;
        }

        @Callback(doc = "function(distance:number[, modifier:number]) -- Move attached pistons or gantries by a " +
                "distance in blocks, at the speed times the modifier (1, 2, -1 or -2).")
        public Object[] move(Context context, Arguments args) {
            run(args, SequencerInstructions.TURN_DISTANCE);
            return null;
        }

        @Callback(direct = true, doc = "function():boolean -- Get whether an instruction is running.")
        public Object[] isRunning(Context context, Arguments args) {
            return new Object[] { !target.isIdle() };
        }

        private void run(Arguments args, SequencerInstructions type) {
            int value = Math.abs(args.checkInteger(0));
            int modifier = args.optInteger(1, 1);
            target.getInstructions().clear();
            target.getInstructions().add(new Instruction(type, InstructionSpeedModifiers.getByModifier(modifier),
                    value));
            target.getInstructions().add(new Instruction(SequencerInstructions.END));
            target.run(0);
        }
    }

    static final class Sticker extends CreateEnvironment<StickerBlockEntity> {

        Sticker(StickerBlockEntity blockEntity) {
            super(blockEntity, "create_sticker");
        }

        @Callback(direct = true, doc = "function():boolean -- Get whether the sticker is extended.")
        public Object[] isExtended(Context context, Arguments args) {
            return new Object[] { target.isBlockStateExtended() };
        }

        @Callback(direct = true,
                  doc = "function():boolean -- Get whether the sticker is extended and stuck to a " +
                          "block.")
        public Object[] isAttachedToBlock(Context context, Arguments args) {
            return new Object[] { target.isBlockStateExtended() && target.isAttachedToBlock() };
        }

        @Callback(doc = "function():boolean -- Extend the sticker. Returns false if it already is.")
        public Object[] extend(Context context, Arguments args) {
            return new Object[] { set(Boolean.TRUE) };
        }

        @Callback(doc = "function():boolean -- Retract the sticker. Returns false if it already is.")
        public Object[] retract(Context context, Arguments args) {
            return new Object[] { set(Boolean.FALSE) };
        }

        @Callback(doc = "function():boolean -- Extend or retract the sticker.")
        public Object[] toggle(Context context, Arguments args) {
            return new Object[] { set(null) };
        }

        private boolean set(Boolean extended) {
            BlockState state = target.getBlockState();
            if (!AllBlocks.STICKER.has(state) || target.getLevel() == null) {
                return false;
            }
            boolean current = state.getValue(StickerBlock.EXTENDED);
            boolean wanted = extended == null ? !current : extended;
            if (wanted == current) {
                return false;
            }
            target.getLevel().setBlock(target.getBlockPos(), state.setValue(StickerBlock.EXTENDED, wanted),
                    Block.UPDATE_CLIENTS);
            return true;
        }
    }
}
