package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import com.google.common.hash.Hashing;

import java.util.Map;

/**
 * The {@code eeprom} component: a small storage holding the BIOS machines boot from, plus a bit of configuration
 * data (the {@code data} part, e.g. the boot address).
 */
public class EEPROM extends ManagedEnvironment implements DeviceInfo {

    public static final String DEFAULT_LABEL = "EEPROM";
    public static final int MAX_LABEL_LENGTH = 24;

    public static final String TAG_CODE = "oc:eeprom";
    public static final String TAG_LABEL = "oc:label";
    public static final String TAG_READONLY = "oc:readonly";
    public static final String TAG_DATA = "oc:userdata";

    private byte[] codeData = new byte[0];
    private byte[] volatileData = new byte[0];
    private boolean readonly;
    private String label = DEFAULT_LABEL;

    private Map<String, String> deviceInfo;

    public EEPROM() {
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Neighbors)
                .withComponent("eeprom", Visibility.Neighbors)
                .withConnector()
                .create());
    }

    public synchronized byte[] code() {
        return codeData.clone();
    }

    public synchronized byte[] data() {
        return volatileData.clone();
    }

    public synchronized String label() {
        return label;
    }

    public synchronized boolean isReadonly() {
        return readonly;
    }

    private String checksum() {
        return Hashing.crc32().hashBytes(codeData).toString();
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            String size = String.valueOf(config().eepromSize);
            deviceInfo = Map.of(
                    DeviceAttribute.Class, DeviceClass.Memory,
                    DeviceAttribute.Description, "EEPROM",
                    DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product, "FlashStick2k",
                    DeviceAttribute.Capacity, size,
                    DeviceAttribute.Size, size);
        }
        return deviceInfo;
    }

    // ----------------------------------------------------------------------- //

    @Callback(direct = true, doc = "function():string -- Get the currently stored byte array.")
    public synchronized Object[] get(Context context, Arguments args) {
        return new Object[] { codeData };
    }

    @Callback(doc = "function(data:string) -- Overwrite the currently stored byte array.")
    public synchronized Object[] set(Context context, Arguments args) {
        if (readonly) {
            return new Object[] { null, ErrorMessage.READONLY_STORAGE };
        }
        if (!consumeWriteEnergy()) {
            return new Object[] { null, ErrorMessage.NOT_ENOUGH_ENERGY };
        }
        byte[] newData = args.optByteArray(0, new byte[0]);
        if (newData.length > config().eepromSize) {
            throw new IllegalArgumentException(ErrorMessage.NOT_ENOUGH_SPACE);
        }
        codeData = newData;
        context.pause(2); // Deliberately slow to discourage use as a normal storage medium.
        return null;
    }

    @Callback(direct = true, doc = "function():string -- Get the label of the EEPROM.")
    public synchronized Object[] getLabel(Context context, Arguments args) {
        return new Object[] { label };
    }

    @Callback(doc = "function(data:string):string -- Set the label of the EEPROM.")
    public synchronized Object[] setLabel(Context context, Arguments args) {
        if (readonly) {
            return new Object[] { null, ErrorMessage.READONLY_STORAGE };
        }
        label = cleanLabel(args.optString(0, DEFAULT_LABEL));
        return new Object[] { label };
    }

    @Callback(direct = true, doc = "function():number -- Get the storage capacity of this EEPROM.")
    public Object[] getSize(Context context, Arguments args) {
        return new Object[] { config().eepromSize };
    }

    @Callback(direct = true, doc = "function():string -- Get the checksum of the data on this EEPROM.")
    public synchronized Object[] getChecksum(Context context, Arguments args) {
        return new Object[] { checksum() };
    }

    @Callback(direct = true,
              doc = "function(checksum:string):boolean -- Make this EEPROM readonly if it isn't already. This process cannot be reversed!")
    public synchronized Object[] makeReadonly(Context context, Arguments args) {
        if (args.checkString(0).equals(checksum())) {
            readonly = true;
            return new Object[] { true };
        }
        return new Object[] { null, ErrorMessage.INCORRECT_CHECKSUM };
    }

    @Callback(direct = true, doc = "function():number -- Get the storage capacity of this EEPROM.")
    public Object[] getDataSize(Context context, Arguments args) {
        return new Object[] { config().eepromDataSize };
    }

    @Callback(direct = true, doc = "function():string -- Get the currently stored byte array.")
    public synchronized Object[] getData(Context context, Arguments args) {
        return new Object[] { volatileData };
    }

    @Callback(doc = "function(data:string) -- Overwrite the currently stored byte array.")
    public synchronized Object[] setData(Context context, Arguments args) {
        if (!consumeWriteEnergy()) {
            return new Object[] { null, ErrorMessage.NOT_ENOUGH_ENERGY };
        }
        byte[] newData = args.optByteArray(0, new byte[0]);
        if (newData.length > config().eepromDataSize) {
            throw new IllegalArgumentException(ErrorMessage.NOT_ENOUGH_SPACE);
        }
        volatileData = newData;
        context.pause(1); // Deliberately slow to discourage use as a normal storage medium.
        return null;
    }

    private boolean consumeWriteEnergy() {
        return !(node() instanceof Connector connector) ||
                connector.tryChangeBuffer(-ConfigModules.get(PowerConfig.class).eepromWriteCost);
    }

    private static ComputerConfig config() {
        return ConfigModules.get(ComputerConfig.class);
    }

    /** Trims and truncates the label; empty labels become the default. */
    public static String cleanLabel(String value) {
        String result = value.trim();
        if (result.length() > MAX_LABEL_LENGTH) {
            result = result.substring(0, MAX_LABEL_LENGTH);
        }
        return result.isEmpty() ? DEFAULT_LABEL : result;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public synchronized void load(CompoundTag nbt) {
        super.load(nbt);
        codeData = nbt.getByteArray(TAG_CODE);
        if (nbt.contains(TAG_LABEL, Tag.TAG_STRING)) {
            label = nbt.getString(TAG_LABEL);
        }
        readonly = nbt.getBoolean(TAG_READONLY);
        volatileData = nbt.getByteArray(TAG_DATA);
    }

    @Override
    public synchronized void save(CompoundTag nbt) {
        super.save(nbt);
        nbt.putByteArray(TAG_CODE, codeData);
        nbt.putString(TAG_LABEL, label);
        nbt.putBoolean(TAG_READONLY, readonly);
        nbt.putByteArray(TAG_DATA, volatileData);
    }
}
