package io.pengudev.opencomputers.api.prefab;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import java.util.HashMap;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;

public class ItemStackArrayValue extends AbstractValue {

  private ItemStack[] array = null;
  private int iteratorIndex;

  private static final byte TAGLIST_ID = (new ListTag()).getId();
  private static final byte COMPOUND_ID = (new CompoundTag()).getId();
  private static final String ARRAY_KEY = "Array";
  private static final String INDEX_KEY = "Index";

  private static final HashMap<Object, Object> emptyMap = new HashMap<>();

  public ItemStackArrayValue(ItemStack[] arr) {
    if (arr != null) {
      this.array = new ItemStack[arr.length];
      for (int i = 0; i < arr.length; i++) {
        this.array[i] = arr[i] != null ? arr[i].copy() : null;
      }
    }
    this.iteratorIndex = 0;
  }

  public ItemStackArrayValue() {
    this(null);
  }

  @Override
  public Object[] call(Context context, Arguments arguments) {
    if (this.array == null) {
      return null;
    }
    if (this.iteratorIndex >= this.array.length) {
      return null;
    }
    int index = this.iteratorIndex++;
    if (this.array[index] == ItemStack.EMPTY) {
      return new Object[] {emptyMap};
    }
    return new Object[] {this.array[index] != ItemStack.EMPTY ? this.array[index] : emptyMap};
  }

  @Override
  public Object apply(Context context, Arguments arguments) {
    if (arguments.count() == 0 || this.array == null) {
      return null;
    }
    // index access
    if (arguments.isInteger(0)) {
      int luaIndex = arguments.checkInteger(0);
      if (luaIndex > this.array.length || luaIndex < 1) {
        return null;
      }
      return this.array[luaIndex - 1];
    }
    if (arguments.isString(0)) {
      String arg = arguments.checkString(0);
      if (arg.equals("n")) {
        return this.array.length;
      }
    }
    return null;
  }

  @Override
  public void load(CompoundTag nbt) {
    if (nbt.contains(ARRAY_KEY, TAGLIST_ID)) {
      ListTag listTag = nbt.getList(ARRAY_KEY, COMPOUND_ID);
      this.array = new ItemStack[listTag.size()];
      for (int i = 0; i < listTag.size(); ++i) {
        CompoundTag el = listTag.getCompound(i);
        if (el.isEmpty()) {
          this.array[i] = ItemStack.EMPTY;
        } else {
          this.array[i] = ItemStack.of(el);
        }
      }
    } else {
      this.array = null;
    }
    this.iteratorIndex = nbt.getInt(INDEX_KEY);
  }

  @Override
  public void save(CompoundTag nbt) {
    CompoundTag nullNbt = new CompoundTag();

    if (this.array != null) {
      ListTag listTag = new ListTag();
      for (ItemStack stack : this.array) {
        if (stack != null) {
          CompoundTag el = new CompoundTag();
          stack.save(el);
          listTag.add(el);
        } else {
          listTag.add(nullNbt);
        }
      }
      nbt.put(ARRAY_KEY, listTag);
    }

    nbt.putInt(INDEX_KEY, iteratorIndex);
  }

  @Callback(
      doc =
          "function():nil -- Reset the iterator index so that the next call will return the first element.")
  public Object[] reset(Context context, Arguments arguments) throws Exception {
    this.iteratorIndex = 0;
    return null;
  }

  @Callback(doc = "function():number -- Returns the number of elements in the this.array.")
  public Object[] count(Context context, Arguments arguments) throws Exception {
    return new Object[] {this.array != null ? this.array.length : 0};
  }

  @Callback(doc = "function():table -- Returns ALL the stack in the this.array. Memory intensive.")
  public Object[] getAll(Context context, Arguments arguments) throws Exception {
    TreeMap<Integer, Object> map = new TreeMap<Integer, Object>();
    for (int i = 0; i < this.array.length; i++) {
      map.put(i, this.array[i] != null ? this.array[i] : emptyMap);
    }
    return new Object[] {map};
  }

  public String toString() {
    return "{ItemStack Array}";
  }
}
