package io.pengudev.opencomputers.api.driver.item;

import java.util.Arrays;
import java.util.function.Predicate;

/** Reference list of slot types in OpenComputers. */
public interface Slot {

    String id();

    enum OCSlot implements Slot {

        Card("card"),
        ComponentBus("component_bus"),
        Container("container"),
        CPU("cpu"),
        EEPROM("eeprom"),
        Floppy("floppy"),
        HDD("hdd"),
        Memory("memory"),
        RackMountable("rack_mountable"),
        Tablet("tablet"),
        Upgrade("upgrade");

        private final String id;

        OCSlot(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Predicate<Slot> any() {
            return (slot) -> Arrays.stream(OCSlot.values()).anyMatch(slot::equals);
        }

        public static Predicate<Slot> none() {
            return (slot) -> Arrays.stream(OCSlot.values()).noneMatch(slot::equals);
        }
    }
}
