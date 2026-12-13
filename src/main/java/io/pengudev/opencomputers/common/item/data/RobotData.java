package io.pengudev.opencomputers.common.item.data;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.template.IDisassembleable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * What a robot is, kept in its item: its name, tier, energy, the containers and components it
 * was assembled with, and the color of its light.
 */
public final class RobotData implements IDisassembleable {

    private static final String TAG_ENERGY = "oc:storedEnergy";
    private static final String TAG_ROBOT_ENERGY = "oc:robotEnergy";
    private static final String TAG_TIER = "oc:tier";
    private static final String TAG_COMPONENTS = "oc:components";
    private static final String TAG_CONTAINERS = "oc:containers";
    private static final String TAG_LIGHT_COLOR = "oc:lightColor";

    public static final int DEFAULT_LIGHT_COLOR = 0xF23030;

    private static final List<String> NAMES = loadNames();

    public String name = "";
    public int totalEnergy;
    public int robotEnergy;
    public int tier;
    public final List<ItemStack> components = new ArrayList<>();
    public final List<ItemStack> containers = new ArrayList<>();
    public int lightColor = DEFAULT_LIGHT_COLOR;

    public RobotData() {}

    public RobotData(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        load(tag == null ? new CompoundTag() : tag);
        if (stack.hasCustomHoverName()) {
            name = stack.getHoverName().getString();
        }
        if (name.isEmpty()) {
            name = randomName();
        }
    }

    private static List<String> loadNames() {
        List<String> names = new ArrayList<>();
        try (InputStream in = OpenComputers.class.getResourceAsStream("/assets/oc_overclocked/robot.names")) {
            if (in != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    int comment = line.indexOf('#');
                    String name = (comment >= 0 ? line.substring(0, comment) : line).trim();
                    if (!name.isEmpty()) {
                        names.add(name);
                    }
                }
            }
        } catch (Exception e) {
            OpenComputers.log().warn("Failed loading robot name list.", e);
        }
        return names;
    }

    public static String randomName() {
        return NAMES.isEmpty() ? "Robot" : NAMES.get(ThreadLocalRandom.current().nextInt(NAMES.size()));
    }

    public void load(CompoundTag nbt) {
        totalEnergy = nbt.getInt(TAG_ENERGY);
        robotEnergy = nbt.getInt(TAG_ROBOT_ENERGY);
        tier = nbt.getInt(TAG_TIER);
        components.clear();
        ListTag list = nbt.getList(TAG_COMPONENTS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            components.add(ItemStack.of(list.getCompound(i)));
        }
        containers.clear();
        list = nbt.getList(TAG_CONTAINERS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            containers.add(ItemStack.of(list.getCompound(i)));
        }
        if (nbt.contains(TAG_LIGHT_COLOR)) {
            lightColor = nbt.getInt(TAG_LIGHT_COLOR);
        }
        if (nbt.contains("display", Tag.TAG_COMPOUND) && nbt.getCompound("display").contains("Name")) {
            Component custom = Component.Serializer.fromJson(nbt.getCompound("display").getString("Name"));
            if (custom != null) {
                name = custom.getString();
            }
        }
    }

    public void save(CompoundTag nbt) {
        nbt.putInt(TAG_ENERGY, totalEnergy);
        nbt.putInt(TAG_ROBOT_ENERGY, robotEnergy);
        nbt.putInt(TAG_TIER, tier);
        ListTag list = new ListTag();
        for (ItemStack stack : components) {
            if (!stack.isEmpty()) {
                list.add(stack.save(new CompoundTag()));
            }
        }
        nbt.put(TAG_COMPONENTS, list);
        list = new ListTag();
        for (ItemStack stack : containers) {
            if (!stack.isEmpty()) {
                list.add(stack.save(new CompoundTag()));
            }
        }
        nbt.put(TAG_CONTAINERS, list);
        nbt.putInt(TAG_LIGHT_COLOR, lightColor);
    }

    public ItemStack createItemStack() {
        ItemStack stack = new ItemStack(OCBlocks.ROBOT.get());
        save(stack.getOrCreateTag());
        if (!name.isEmpty()) {
            stack.setHoverName(Component.literal(name));
        }
        return stack;
    }

    @Override
    public List<ItemStack> getParts() {
        List<ItemStack> parts = new ArrayList<>();
        parts.add(new ItemStack(
                IDisassembleable.byTier(tier, OCBlocks.CASE_0, OCBlocks.CASE_1, OCBlocks.CASE_2, OCBlocks.CASE_3)));
        parts.addAll(containers);
        parts.addAll(components);
        return parts;
    }
}
