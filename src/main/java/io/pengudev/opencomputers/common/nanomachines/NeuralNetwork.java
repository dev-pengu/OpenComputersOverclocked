package io.pengudev.opencomputers.common.nanomachines;

import io.pengudev.opencomputers.api.nanomachines.Behavior;
import io.pengudev.opencomputers.api.nanomachines.BehaviorProvider;
import io.pengudev.opencomputers.config.module.NanomachinesConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * How nanomachines are wired: inputs (triggers) that are switched on and off, connectors that are on when all their
 * inputs are, and behaviors that are on when all their inputs (triggers and connectors) are. The more of a behavior's
 * inputs are on, the stronger some behaviors get. Reconfiguring wires everything up at random.
 * <p>
 * Inputs are indices: triggers {@code 0..triggers-1}, connectors after those. Not thread safe; the controller
 * synchronizes on it.
 */
final class NeuralNetwork {

    record Node(BehaviorProvider provider, Behavior behavior, int[] triggers, int[] connectors) {}

    private boolean[] triggers = new boolean[0];
    private int[][] connectors = new int[0][];
    private final List<Node> behaviors = new ArrayList<>();
    private final Map<Behavior, Node> nodes = new IdentityHashMap<>();

    // ----------------------------------------------------------------------- //

    int triggerCount() {
        return triggers.length;
    }

    boolean trigger(int index) {
        return triggers[index];
    }

    void setTrigger(int index, boolean value) {
        triggers[index] = value;
    }

    int activeTriggers() {
        int count = 0;
        for (boolean trigger : triggers) {
            if (trigger) {
                count++;
            }
        }
        return count;
    }

    void resetTriggers() {
        Arrays.fill(triggers, false);
    }

    private boolean connectorActive(int connector) {
        for (int trigger : connectors[connector]) {
            if (!triggers[trigger]) {
                return false;
            }
        }
        return true;
    }

    private boolean isActive(Node node) {
        for (int trigger : node.triggers()) {
            if (!triggers[trigger]) {
                return false;
            }
        }
        for (int connector : node.connectors()) {
            if (!connectorActive(connector)) {
                return false;
            }
        }
        return true;
    }

    List<Behavior> activeBehaviors() {
        List<Behavior> active = new ArrayList<>();
        for (Node node : behaviors) {
            if (isActive(node)) {
                active.add(node.behavior());
            }
        }
        return active;
    }

    int inputCount(Behavior behavior) {
        Node node = nodes.get(behavior);
        if (node == null) {
            return 0;
        }
        int count = 0;
        for (int trigger : node.triggers()) {
            if (triggers[trigger]) {
                count++;
            }
        }
        for (int connector : node.connectors()) {
            if (connectorActive(connector)) {
                count++;
            }
        }
        return count;
    }

    List<Node> behaviors() {
        return Collections.unmodifiableList(behaviors);
    }

    // ----------------------------------------------------------------------- //

    void reconfigure(List<Node> candidates, RandomSource random, NanomachinesConfig config) {
        int triggerCount = (int) Math.ceil(candidates.size() * config.triggerQuota);
        int connectorCount = (int) Math.ceil(candidates.size() * config.connectorQuota);
        triggers = new boolean[triggerCount];

        List<Integer> pool = new ArrayList<>();
        for (int n = 0; n < config.maxOutputs; n++) {
            for (int trigger = 0; trigger < triggerCount; trigger++) {
                pool.add(trigger);
            }
        }
        List<int[]> connectorInputs = connect(connectorCount, pool, random, config.maxInputs);
        for (int n = 0; n < config.maxOutputs; n++) {
            for (int connector = 0; connector < connectorCount; connector++) {
                pool.add(triggerCount + connector);
            }
        }
        List<int[]> behaviorInputs = connect(candidates.size(), pool, random, config.maxInputs);

        int[] remap = new int[connectorCount];
        List<int[]> live = new ArrayList<>();
        for (int connector = 0; connector < connectorCount; connector++) {
            if (connectorInputs.get(connector).length > 0) {
                remap[connector] = live.size();
                live.add(connectorInputs.get(connector));
            } else {
                remap[connector] = -1;
            }
        }
        connectors = live.toArray(int[][]::new);
        behaviors.clear();
        for (int i = 0; i < candidates.size(); i++) {
            int[] inputs = behaviorInputs.get(i);
            int[] fromTriggers = Arrays.stream(inputs).filter(input -> input < triggerCount).toArray();
            int[] fromConnectors = Arrays.stream(inputs).filter(input -> input >= triggerCount)
                    .map(input -> remap[input - triggerCount]).filter(input -> input >= 0).toArray();
            if (fromTriggers.length + fromConnectors.length > 0) {
                Node candidate = candidates.get(i);
                behaviors.add(new Node(candidate.provider(), candidate.behavior(), fromTriggers, fromConnectors));
            }
        }
        reindex();
    }

    private static List<int[]> connect(int sinks, List<Integer> pool, RandomSource random, int maxInputs) {
        List<int[]> inputs = new ArrayList<>(Collections.nCopies(sinks, new int[0]));
        List<Integer> order = new ArrayList<>();
        for (int sink = 0; sink < sinks; sink++) {
            order.add(sink);
        }
        Collections.shuffle(order, new java.util.Random(random.nextLong()));
        for (int sink : order) {
            Set<Integer> chosen = new HashSet<>();
            int count = random.nextInt(maxInputs) + 1;
            for (int n = 0; n < count && !pool.isEmpty(); n++) {
                int base = random.nextInt(pool.size());
                for (int offset = 0; offset < pool.size(); offset++) {
                    int index = (base + offset) % pool.size();
                    if (!chosen.contains(pool.get(index))) {
                        chosen.add(pool.remove(index));
                        break;
                    }
                }
            }
            inputs.set(sink, chosen.stream().mapToInt(Integer::intValue).sorted().toArray());
        }
        return inputs;
    }

    void debug(List<Node> candidates) {
        triggers = new boolean[candidates.size()];
        connectors = new int[0][];
        behaviors.clear();
        for (int i = 0; i < candidates.size(); i++) {
            Node candidate = candidates.get(i);
            behaviors.add(new Node(candidate.provider(), candidate.behavior(), new int[] { i }, new int[0]));
        }
        reindex();
    }

    private void reindex() {
        nodes.clear();
        for (Node node : behaviors) {
            nodes.put(node.behavior(), node);
        }
    }

    List<Component> describe() {
        List<Component> lines = new ArrayList<>();
        for (Node node : behaviors) {
            String hint = node.behavior().getNameHint();
            MutableComponent line = Component.empty()
                    .append(colored(hint != null ? hint : node.behavior().getClass().getSimpleName(), isActive(node)))
                    .append(" <- (");
            boolean first = true;
            for (int trigger : node.triggers()) {
                line.append(first ? "" : ", ").append(colored(String.valueOf(trigger + 1), triggers[trigger]));
                first = false;
            }
            for (int connector : node.connectors()) {
                line.append(first ? "(" : ", (");
                first = false;
                boolean firstInner = true;
                for (int trigger : connectors[connector]) {
                    line.append(firstInner ? "" : ", ").append(colored(String.valueOf(trigger + 1),
                            triggers[trigger]));
                    firstInner = false;
                }
                line.append(")");
            }
            lines.add(line.append(")"));
        }
        return lines;
    }

    private static Component colored(String text, boolean on) {
        return Component.literal(text).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    // ----------------------------------------------------------------------- //

    CompoundTag save(boolean forItem) {
        CompoundTag tag = new CompoundTag();
        byte[] active = new byte[triggers.length];
        for (int i = 0; i < triggers.length && !forItem; i++) {
            active[i] = (byte) (triggers[i] ? 1 : 0);
        }
        tag.putByteArray("triggers", active);
        ListTag connectorList = new ListTag();
        for (int[] inputs : connectors) {
            connectorList.add(new IntArrayTag(inputs));
        }
        tag.put("connectors", connectorList);
        ListTag behaviorList = new ListTag();
        for (Node node : behaviors) {
            CompoundTag entry = new CompoundTag();
            entry.putIntArray("triggers", node.triggers());
            entry.putIntArray("connectors", node.connectors());
            entry.put("behavior", node.provider().writeToNBT(node.behavior()));
            behaviorList.add(entry);
        }
        tag.put("behaviors", behaviorList);
        return tag;
    }

    void load(CompoundTag tag, Player player, Iterable<BehaviorProvider> providers) {
        byte[] active = tag.getByteArray("triggers");
        triggers = new boolean[active.length];
        for (int i = 0; i < active.length; i++) {
            triggers[i] = active[i] != 0;
        }
        ListTag connectorList = tag.getList("connectors", Tag.TAG_INT_ARRAY);
        connectors = new int[connectorList.size()][];
        for (int i = 0; i < connectors.length; i++) {
            connectors[i] = valid(connectorList.getIntArray(i), triggers.length);
        }
        behaviors.clear();
        ListTag behaviorList = tag.getList("behaviors", Tag.TAG_COMPOUND);
        for (int i = 0; i < behaviorList.size(); i++) {
            CompoundTag entry = behaviorList.getCompound(i);
            CompoundTag behaviorTag = entry.getCompound("behavior");
            for (BehaviorProvider provider : providers) {
                Behavior behavior = provider.readFromNBT(player, behaviorTag);
                if (behavior != null) {
                    behaviors.add(new Node(provider, behavior, valid(entry.getIntArray("triggers"), triggers.length),
                            valid(entry.getIntArray("connectors"), connectors.length)));
                    break;
                }
            }
        }
        reindex();
    }

    private static int[] valid(int[] indices, int size) {
        return Arrays.stream(indices).filter(index -> index >= 0 && index < size).toArray();
    }
}
