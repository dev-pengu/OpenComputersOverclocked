package io.pengudev.opencomputers.integration.mekanism;

import io.pengudev.opencomputers.api.machine.Arguments;

import mekanism.common.integration.computer.BaseComputerHelper;
import mekanism.common.integration.computer.ComputerException;

import java.util.Map;

/** A call's arguments for Mekanism's computer methods. */
final class OCComputerHelper extends BaseComputerHelper {

    private final Arguments args;

    OCComputerHelper(Arguments args) {
        this.args = args;
    }

    @Override
    public boolean getBoolean(int param) {
        return args.checkBoolean(param);
    }

    @Override
    public byte getByte(int param) {
        return (byte) args.checkInteger(param);
    }

    @Override
    public short getShort(int param) {
        return (short) args.checkInteger(param);
    }

    @Override
    public int getInt(int param) {
        return args.checkInteger(param);
    }

    @Override
    public long getLong(int param) {
        return args.checkLong(param);
    }

    @Override
    public char getChar(int param) throws ComputerException {
        String value = args.checkString(param);
        if (value.isEmpty()) {
            throw new ComputerException("Expected a character in position %d", param);
        }
        return value.charAt(0);
    }

    @Override
    public float getFloat(int param) {
        return (float) args.checkDouble(param);
    }

    @Override
    public double getDouble(int param) {
        return args.checkDouble(param);
    }

    @Override
    public String getString(int param) {
        return args.checkString(param);
    }

    @Override
    public Map<?, ?> getMap(int param) {
        return args.checkTable(param);
    }
}
