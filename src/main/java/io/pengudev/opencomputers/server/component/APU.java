package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.server.component.gpu.GraphicsCard;

import java.util.Map;

/**
 * An APU: a CPU with integrated graphics. It's the {@code gpu} component with the tier of its graphics; the
 * processor side works like a {@link CPU}, through the item's driver.
 */
public class APU extends GraphicsCard {

    private final int cpuTier;
    private Map<String, String> deviceInfo;

    public APU(int cpuTier, int gpuTier) {
        super(gpuTier);
        this.cpuTier = cpuTier;
    }

    public int cpuTier() {
        return cpuTier;
    }

    public int gpuTier() {
        return tier;
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            deviceInfo = Map.of(
                    DeviceAttribute.Class, DeviceClass.Processor,
                    DeviceAttribute.Description, "APU",
                    DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product, "FlexiArch " + (tier + 1) + " Processor (Builtin Graphics)",
                    DeviceAttribute.Capacity, capacityInfo(),
                    DeviceAttribute.Width, widthInfo(),
                    DeviceAttribute.Clock, CPU.clock(tier) + "+" + clockInfo());
        }
        return deviceInfo;
    }
}
