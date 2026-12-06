package io.pengudev.opencomputers.api.network;

/**
 * An implementation of an environment host, that should also provide access to the hosted
 * environments
 */
public interface ComponentHost extends EnvironmentHost {
  /**
   * The list of components active in the component host
   */
  Iterable<Environment> getComponents();
}
