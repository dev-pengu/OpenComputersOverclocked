package io.pengudev.opencomputers.common.nanomachines;

import io.pengudev.opencomputers.api.nanomachines.Behavior;
import io.pengudev.opencomputers.api.prefab.AbstractBehavior;
import io.pengudev.opencomputers.api.prefab.AbstractProvider;
import io.pengudev.opencomputers.config.module.NanomachinesConfig;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NeuralNetworkTest {

    /** Behaviors numbered by their index, saved by it. */
    private static final class Provider extends AbstractProvider {

        Provider() {
            super("test");
        }

        @Override
        public Iterable<Behavior> createBehaviors(Player player) {
            List<Behavior> behaviors = new ArrayList<>();
            for (int i = 0; i < 40; i++) {
                behaviors.add(new Numbered(i));
            }
            return behaviors;
        }

        @Override
        protected void writeBehaviorToNBT(Behavior behavior, CompoundTag nbt) {
            nbt.putInt("n", ((Numbered) behavior).n);
        }

        @Override
        protected Behavior readBehaviorFromNBT(Player player, CompoundTag nbt) {
            return new Numbered(nbt.getInt("n"));
        }
    }

    private static final class Numbered extends AbstractBehavior {

        final int n;

        Numbered(int n) {
            this.n = n;
        }

        @Override
        public String getNameHint() {
            return "b" + n;
        }
    }

    private static final Provider PROVIDER = new Provider();

    private static List<NeuralNetwork.Node> candidates() {
        List<NeuralNetwork.Node> nodes = new ArrayList<>();
        PROVIDER.createBehaviors(null).forEach(b -> nodes.add(new NeuralNetwork.Node(PROVIDER, b, new int[0],
                new int[0])));
        return nodes;
    }

    @Test
    void wiringRespectsLimits() {
        NanomachinesConfig config = new NanomachinesConfig();
        for (long seed = 0; seed < 20; seed++) {
            NeuralNetwork network = new NeuralNetwork();
            network.reconfigure(candidates(), RandomSource.create(seed), config);
            assertEquals((int) Math.ceil(40 * config.triggerQuota), network.triggerCount());
            Map<Integer, Integer> triggerUses = new HashMap<>();
            for (NeuralNetwork.Node node : network.behaviors()) {
                int inputs = node.triggers().length + node.connectors().length;
                assertTrue(inputs >= 1 && inputs <= config.maxInputs, "inputs " + inputs);
                for (int trigger : node.triggers()) {
                    triggerUses.merge(trigger, 1, Integer::sum);
                }
            }
            triggerUses.values().forEach(uses -> assertTrue(uses <= config.maxOutputs));
        }
    }

    @Test
    void behaviorsNeedAllTheirInputs() {
        NeuralNetwork network = new NeuralNetwork();
        network.debug(candidates());
        assertTrue(network.activeBehaviors().isEmpty());
        network.setTrigger(3, true);
        network.setTrigger(7, true);
        List<Behavior> active = network.activeBehaviors();
        assertEquals(2, active.size());
        assertEquals(3, ((Numbered) active.get(0)).n);
        assertEquals(1, network.inputCount(active.get(0)));
        assertEquals(2, network.activeTriggers());
        network.resetTriggers();
        assertTrue(network.activeBehaviors().isEmpty());
    }

    @Test
    void savesAndLoads() {
        NeuralNetwork network = new NeuralNetwork();
        network.reconfigure(candidates(), RandomSource.create(42), new NanomachinesConfig());
        network.setTrigger(0, true);
        NeuralNetwork loaded = new NeuralNetwork();
        loaded.load(network.save(false), null, List.of(PROVIDER));
        assertEquals(network.triggerCount(), loaded.triggerCount());
        assertTrue(loaded.trigger(0));
        assertEquals(network.behaviors().size(), loaded.behaviors().size());
        assertEquals(network.activeBehaviors().stream().map(b -> ((Numbered) b).n).toList(),
                loaded.activeBehaviors().stream().map(b -> ((Numbered) b).n).toList());

        NeuralNetwork fromItem = new NeuralNetwork();
        fromItem.load(network.save(true), null, List.of(PROVIDER));
        assertFalse(fromItem.trigger(0));
    }
}
