package io.pengudev.opencomputers.api.module;

import io.pengudev.opencomputers.api.fs.FileSystem;
import java.util.concurrent.Callable;
import net.minecraft.world.item.ItemStack;

/** API Module for interacting with ItemInfo */
public interface ItemAPI {
  /**
   * Register a single loot floppy disk. <br>
   * The disk will be listed in the creative tab of OpenComputers. <br>
   * The specified factory callable will be used to generate a new file system when the loot disk is
   * used as a component. The specified name will be used as the label for the loot disk, as well as
   * the identifier to select the corresponding factory method, so choose wisely. <br>
   * To use some directory in your mod JAR as the directory provided by the loot disk, use {@link
   * FileSystemAPI#fromClass} in your callable. <br>
   * If <tt>doRecipeCycling</tt> is <tt>true</tt>, the floppy disk will be included in the floppy
   * disk recipe cycle if that is enabled. <br>
   * Call this in the init phase or later, <em>not</em> in pre-init.
   *
   * @param name the label and identifier to use for the loot disk.
   * @param color the color of the disk, as a Minecraft color (so 0-15, with 0 being black, 1 red
   *     and so on).
   * @param factory the callable to call for creating file system instances.
   * @param doRecipeCycling whether to include this floppy disk in floppy disk cycling.
   * @return an item stack representing the registered loot disk, to allow adding a recipe for your
   *     loot disk, for example.
   */
  ItemStack registerFloppy(
      String name, int color, Callable<FileSystem> factory, boolean doRecipeCycling);

  /**
   * Register a single custom EEPROM. <br>
   * The EEPROM will be listed in the creative tab of OpenComputers. <br>
   * The EEPROM will be initialized with the specified code and data byte arrays. For script code
   * (e.g. a Lua script) use <tt>String.getBytes("UTF-8")</tt>. You can omit any of the arguments by
   * passing <tt>null</tt>. <br>
   * Call this in the init phase or later, <em>not</em> in pre-init.
   *
   * @param name the label of the EEPROM.
   * @param code the code section of the EEPROM.
   * @param data the data section of the EEPROM.
   * @param readonly whether the code section is read-only.
   * @return an item stack representing the registered EEPROM, to allow adding a recipe for your
   *     custom BIOS, for example.
   */
  ItemStack registerEEPROM(String name, byte[] code, byte[] data, boolean readonly);
}
