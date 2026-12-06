package io.pengudev.opencomputers.api.internal;

import io.pengudev.opencomputers.api.network.Environment;
import net.minecraft.world.Container;

/**
 * Marker interface for adapter block entities. This means the following
 * methods can be used to check for adapters:
 * <pre>
 *   if (blockEntity instanceof Adapter) {
 * </pre>
 * or
 * <pre>
 *   if (node.host() instanceof Adapter) {
 * </pre>
 * <br>
 * This can also be used by {@link io.pengudev.opencomputers.api.driver.item.HostAware} item drivers
 * to check if the provided environment class is an adapter by checking for assignability which
 * allows for items that make no sense in adapters to deny being placed into them.
 * <br>
 * This should not be implemented outside of OC
 */
public interface Adapter extends Environment, Container {}
