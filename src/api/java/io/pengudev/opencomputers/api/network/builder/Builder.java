package io.pengudev.opencomputers.api.network.builder;

import io.pengudev.opencomputers.api.network.Node;

public interface Builder<T extends Node> {
  /**
   * Finalizes the construction of the node.
   * <br>
   * This performs the actual creation of the node, initializes it to the
   * settings defined by the current builder and returns it.
   *
   * @return the final node.
   */
  T create();
}