package io.pengudev.opencomputers.common.item;

public class CPUItem extends ProcessorItem {

    private final int tier;

    public CPUItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public int tier() {
        return tier;
    }

    @Override
    public int cpuTier() {
        return tier;
    }
}
