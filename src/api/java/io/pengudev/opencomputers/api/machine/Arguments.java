package io.pengudev.opencomputers.api.machine;

import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * This interface provides access to arguments passed to a {@link Callback}. It allows checking for the presence of
 * arguments in a uniform manner, taking care of proper type checking based on what can be passed along by Lua.
 * <br>
 * Note that integer values fetched this way are actually double values that have been truncated. So if a Lua program
 * passes <tt>1.9</tt> and <tt>checkInteger</tt> is used, the result will be a <tt>1</tt>.
 * <br>
 * The indexes passed to the various functions start at zero. This differs from Lua which starts its indexes at one.
 */
public interface Arguments extends Iterable<Object> {
    /**
     * The total number of arguments that were passed to the function
     */
    int count();

    /**
     * Get the argument at the specified index. Throws an error if there are too few arguments. The returned object will
     * be one of the following, based on internal conversion:
     * <ul>
     *     <li><tt>null</tt> if the Lua value was <tt>nil</tt></li>
     *     <li><tt>java.lang.Boolean</tt> if the Lua value was a boolean</li>
     *     <li><tt>java.lang.Double</tt> if the Lua value was a number</li>
     *     <li><tt>byte[]</tt> if the Lua value was a string</li>
     * </ul>
     * @param index the index from which to get the argument
     * @return the raw value at that index
     * @throws IllegalArgumentException if there is no argument at that index
     */
    Object checkAny(int index);

    /**
     * Try to get a boolean value at the specified index. Throws an error if there are too few arguments.
     * @param index the index from which to get the argument
     * @return the boolean value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a boolean
     */
    boolean checkBoolean(int index);

    /**
     * Try to get an integer value at the specified index. Throws an error if there are too few arguments.
     * @param index the index from which to get the argument
     * @return the integer value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a number
     */
    int checkInteger(int index);

    /**
     * Try to get a long value at the specified index. Throws an error if there are too few arguments.
     * @param index the index from which to get the argument
     * @return the long value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a number
     */
    long checkLong(int index);

    /**
     * Try to get a double value at the specified index. Throws an error if there are too few arguments.
     * @param index the index from which to get the argument
     * @return the double value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a number
     */
    double checkDouble(int index);

    /**
     * Try to get a string value at the specified index. Throws an error if there are too few arguments.
     * @param index the index from which to get the argument
     * @return the string value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a string
     */
    String checkString(int index);

    /**
     * Try to get a byte array at the specified index. Throws an error if there are too few arguments.
     * @param index the index from which to get the argument
     * @return the byte array value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a byte array
     */
    byte[] checkByteArray(int index);

    /**
     * Try to get a table at the specified index. Throws an error if there are too few arguments.
     * @param index the index from which to get the argument
     * @return the table value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a table
     */
    Map checkTable(int index);

    /**
     * Try to get an item stack representation at the specified index. This is a utility method provided to convert
     * tables to item stacks. This takes care of restoring NBT data attached to the item stack. Throws an error if there
     * are too few arguments.
     * <br>
     * <em>Important</em>: some items require NBT information to fully describe them, and by default this information is
     * not returned to underlying architectures when item stacks are returned from callbacks. Instead use the database
     * component to get complete item stack descriptors.
     * @param index the index from which to get the argument
     * @return the item stack at the specified index
     */
    ItemStack checkItemStack(int index);

    /**
     * Get the argument at the specified index. Returns the specified default value if there is no such element, behaves
     * like {@link #checkAny(int)} otherwise.
     * @param index the index from which to get the argument
     * @param def the default value to return if there is no argument
     * @return the raw value at that index or the default if there is none
     */
    Object optAny(int index, Object def);

    /**
     * Try to get a boolean value at the specified index. Throws an error if there are too few arguments. Returns the specified default value if there is no such element, behaves
     * like {@link #checkBoolean(int)} otherwise.
     * @param index the index from which to get the argument
     * @param def the default value to return if there is no argument
     * @return the boolean value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a boolean
     */
    boolean optBoolean(int index, boolean def);

    /**
     * Try to get an integer value at the specified index. Throws an error if there are too few arguments. Returns the specified default value if there is no such element, behaves
     * like {@link #checkInteger(int)} otherwise.
     * @param index the index from which to get the argument
     * @param def the default value to return if there is no argument
     * @return the integer value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a number
     */
    int optInteger(int index, int def);

    /**
     * Try to get a long value at the specified index. Throws an error if there are too few arguments. Returns the specified default value if there is no such element, behaves
     * like {@link #checkLong(int)} otherwise.
     * @param index the index from which to get the argument
     * @param def the default value to return if there is no argument
     * @return the long value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a number
     */
    long optLong(int index, long def);

    /**
     * Try to get a double value at the specified index. Throws an error if there are too few arguments. Returns the specified default value if there is no such element, behaves
     * like {@link #checkDouble(int)} otherwise.
     * @param index the index from which to get the argument
     * @param def the default value to return if there is no argument
     * @return the double value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a number
     */
    double optDouble(int index, double def);

    /**
     * Try to get a string value at the specified index. Throws an error if there are too few arguments. Returns the specified default value if there is no such element, behaves
     * like {@link #checkString(int)} otherwise.
     * @param index the index from which to get the argument
     * @param def the default value to return if there is no argument
     * @return the string value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a string
     */
    String optString(int index, String def);

    /**
     * Try to get a byte array at the specified index. Throws an error if there are too few arguments. Returns the specified default value if there is no such element, behaves
     * like {@link #checkByteArray(int)} otherwise.
     * @param index the index from which to get the argument
     * @param def the default value to return if there is no argument
     * @return the byte array value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a byte array
     */
    byte[] optByteArray(int index, byte[] def);

    /**
     * Try to get a table at the specified index. Throws an error if there are too few arguments. Returns the specified default value if there is no such element, behaves
     * like {@link #checkTable(int)} otherwise.
     * @param index the index from which to get the argument
     * @param def the default value to return if there is no argument
     * @return the table value at that index
     * @throws IllegalArgumentException if there is no argument at that index, or if the argument is not a table
     */
    Map optTable(int index, Map def);

    /**
     * Try to get an item stack representation at the specified index. This is a utility method provided to convert
     * tables to item stacks. This takes care of restoring NBT data attached to the item stack. Throws an error if there
     * are too few arguments. Returns the specified default value if there is no such element, behaves
     * like {@link #checkItemStack(int)} otherwise.
     * <br>
     * <em>Important</em>: some items require NBT information to fully describe them, and by default this information is
     * not returned to underlying architectures when item stacks are returned from callbacks. Instead use the database
     * component to get complete item stack descriptors.
     * @param index the index from which to get the argument
     * @param def the default value to return if there is no argument
     * @return the item stack at the specified index
     */
    ItemStack optItemStack(int index, ItemStack def);

    /**
     * Tests whether the argument at the specified index is a boolean value. Will return false if there is no argument
     * at the specified index.
     * @param index the index to check
     * @return true if the argument is a boolean; false otherwise
     */
    boolean isBoolean(int index);

    /**
     * Tests whether the argument at the specified index is an integer value. Will return false if there is no argument
     * at the specified index.
     * @param index the index to check
     * @return true if the argument is an integer; false otherwise
     */
    boolean isInteger(int index);

    /**
     * Tests whether the argument at the specified index is a long value. Will return false if there is no argument
     * at the specified index.
     * @param index the index to check
     * @return true if the argument is a long; false otherwise
     */
    boolean isLong(int index);

    /**
     * Tests whether the argument at the specified index is a double value. Will return false if there is no argument
     * at the specified index.
     * @param index the index to check
     * @return true if the argument is a double; false otherwise
     */
    boolean isDouble(int index);

    /**
     * Tests whether the argument at the specified index is a string value. Will return false if there is no argument
     * at the specified index.
     * @param index the index to check
     * @return true if the argument is a string; false otherwise
     */
    boolean isString(int index);

    /**
     * Tests whether the argument at the specified index is a byte array value. Will return false if there is no argument
     * at the specified index.
     * @param index the index to check
     * @return true if the argument is a byte array; false otherwise
     */
    boolean isByteArray(int index);

    /**
     * Tests whether the argument at the specified index is a table value. Will return false if there is no argument
     * at the specified index.
     * @param index the index to check
     * @return true if the argument is a table; false otherwise
     */
    boolean isTable(int index);

    /**
     * Tests whether the argument at the specified index is an item stack value. Will return false if there is no argument
     * at the specified index.
     * @param index the index to check
     * @return true if the argument is an item stack; false otherwise
     */
    boolean isItemStack(int index);

    /**
     * Converts the argument list to a standard Java array, converting byte arrays to strings automatically.
     * @return an array containing all arguments
     */
    Object[] toArray();
}
