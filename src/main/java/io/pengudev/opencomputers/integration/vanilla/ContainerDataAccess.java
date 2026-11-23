package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.OpenComputers;

import net.minecraft.world.inventory.ContainerData;

import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The {@link ContainerData} of vanilla block entities, which their menus show, like a furnace's burn time. Found
 * by type, so it works with obfuscated names too.
 */
final class ContainerDataAccess {

    private static final Map<Class<?>, Field> FIELDS = new ConcurrentHashMap<>();

    private ContainerDataAccess() {}

    static int get(Object blockEntity, Class<?> declaring, int index) {
        ContainerData data = of(blockEntity, declaring);
        return data != null && index < data.getCount() ? data.get(index) : 0;
    }

    private static @Nullable ContainerData of(Object blockEntity, Class<?> declaring) {
        Field field = FIELDS.computeIfAbsent(declaring, type -> {
            for (Field candidate : type.getDeclaredFields()) {
                if (candidate.getType() == ContainerData.class) {
                    candidate.setAccessible(true);
                    return candidate;
                }
            }
            return null;
        });
        if (field == null) {
            return null;
        }
        try {
            return (ContainerData) field.get(blockEntity);
        } catch (IllegalAccessException e) {
            OpenComputers.log().warn("Failed reading the data of {}.", declaring.getName(), e);
            return null;
        }
    }
}
