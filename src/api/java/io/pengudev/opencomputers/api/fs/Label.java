package io.pengudev.opencomputers.api.fs;

import io.pengudev.opencomputers.api.Persistable;
import org.jetbrains.annotations.Nullable;

/** Used by file system components to get and set the file system's label */
public interface Label extends Persistable {
  /**
   * Get current value of label
   *
   * @return the current label, or null if no label is set
   */
  @Nullable
  String getLabel();

  /**
   * Set the new value of this label
   *
   * @param value the new label or null to clear the label
   * @throws IllegalArgumentException if label is read-only
   */
  void setLabel(@Nullable String value);
}
