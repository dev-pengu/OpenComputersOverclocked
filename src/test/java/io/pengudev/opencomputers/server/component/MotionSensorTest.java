package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class MotionSensorTest {

    @Test
    void sensitivityHasAMinimumAndIsSaved() throws Exception {
        FileSystemComponentTest.Computer computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        MotionSensor sensor = new MotionSensor(new RedstoneCardTest.Host());
        computer.node.connect(sensor.node());
        Component component = (Component) sensor.node();

        assertEquals("motion_sensor", component.name());
        assertEquals(0.4, component.invoke("getSensitivity", computer)[0]);
        assertEquals(0.4, component.invoke("setSensitivity", computer, 0.1)[0]);
        assertEquals(0.2, component.invoke("getSensitivity", computer)[0]);
        component.invoke("setSensitivity", computer, 1.5);

        CompoundTag saved = new CompoundTag();
        sensor.save(saved);
        MotionSensor loaded = new MotionSensor(new RedstoneCardTest.Host());
        loaded.load(saved);
        assertEquals(1.5, ((Component) loaded.node()).invoke("getSensitivity", computer)[0]);
    }

    @Test
    void newSensorsLoadTheDefaultSensitivity() throws Exception {
        MotionSensor sensor = new MotionSensor(new RedstoneCardTest.Host());
        sensor.load(new CompoundTag());
        assertEquals(0.4, ((Component) sensor.node()).invoke("getSensitivity",
                new FileSystemComponentTest.Computer())[0]);
    }
}
