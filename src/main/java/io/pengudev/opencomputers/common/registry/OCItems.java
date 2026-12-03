package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.common.item.APUItem;
import io.pengudev.opencomputers.common.item.AcidItem;
import io.pengudev.opencomputers.common.item.AnalyzerItem;
import io.pengudev.opencomputers.common.item.BatteryUpgradeItem;
import io.pengudev.opencomputers.common.item.CPUItem;
import io.pengudev.opencomputers.common.item.CardItem;
import io.pengudev.opencomputers.common.item.ChameliumItem;
import io.pengudev.opencomputers.common.item.ComponentBusItem;
import io.pengudev.opencomputers.common.item.ContainerItem;
import io.pengudev.opencomputers.common.item.DatabaseUpgradeItem;
import io.pengudev.opencomputers.common.item.DebugCardItem;
import io.pengudev.opencomputers.common.item.DebuggerItem;
import io.pengudev.opencomputers.common.item.DroneItem;
import io.pengudev.opencomputers.common.item.EEPROMItem;
import io.pengudev.opencomputers.common.item.FacadeItem;
import io.pengudev.opencomputers.common.item.FloppyDiskItem;
import io.pengudev.opencomputers.common.item.GraphicsCardItem;
import io.pengudev.opencomputers.common.item.HardDiskDriveItem;
import io.pengudev.opencomputers.common.item.HoverBootsItem;
import io.pengudev.opencomputers.common.item.HoverUpgradeItem;
import io.pengudev.opencomputers.common.item.LinkedCardItem;
import io.pengudev.opencomputers.common.item.ManualItem;
import io.pengudev.opencomputers.common.item.MemoryItem;
import io.pengudev.opencomputers.common.item.MfuItem;
import io.pengudev.opencomputers.common.item.NanomachinesItem;
import io.pengudev.opencomputers.common.item.NavigationUpgradeItem;
import io.pengudev.opencomputers.common.item.PocketGeneratorItem;
import io.pengudev.opencomputers.common.item.PrintItem;
import io.pengudev.opencomputers.common.item.ServerItem;
import io.pengudev.opencomputers.common.item.TabletItem;
import io.pengudev.opencomputers.common.item.TerminalItem;
import io.pengudev.opencomputers.common.item.TexturePickerItem;
import io.pengudev.opencomputers.common.item.WrenchItem;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.datagen.models.BlockModels;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import java.util.function.UnaryOperator;

public class OCItems {

    // ----------------------------------------------------------------------- //
    // Crafting materials

    public static final ItemEntry<Item> ALU = item("alu", "Arithmetic Logic Unit (ALU)");
    public static final ItemEntry<Item> ARROW_KEYS = item("arrow_keys", "Arrow Keys");
    public static final ItemEntry<Item> BUTTON_GROUP = item("button_group", "Button Group");
    public static final ItemEntry<Item> CARD_BASE = item("card_base", "Card Base");
    public static final ItemEntry<Item> CIRCUIT_BOARD = item("circuit_board", "Circuit Board");
    public static final ItemEntry<Item> CONTROL_UNIT = item("control_unit", "Control Unit (CU)");
    public static final ItemEntry<Item> CUTTING_WIRE = item("cutting_wire", "Cutting Wire");
    public static final ItemEntry<Item> DIAMOND_CHIP = item("diamond_chip", "Diamond Chip");
    public static final ItemEntry<Item> DISK = item("disk", "Disk Platter");
    public static final ItemEntry<Item> INTERWEB = item("interweb", "Interweb");
    public static final ItemEntry<Item> MICROCHIP_0 = item("microchip_0", "Microchip (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<Item> MICROCHIP_1 = item("microchip_1", "Microchip (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<Item> MICROCHIP_2 = item("microchip_2", "Microchip (Tier 3)", Rarity.RARE);
    public static final ItemEntry<Item> NUM_PAD = item("num_pad", "Numeric Keypad");
    public static final ItemEntry<Item> PRINTED_CIRCUIT_BOARD = item("printed_circuit_board",
            "Printed Circuit Board (PCB)");
    public static final ItemEntry<Item> RAW_CIRCUIT_BOARD = item("raw_circuit_board", "Raw Circuit Board");
    public static final ItemEntry<Item> TRANSISTOR = item("transistor", "Transistor");

    // ----------------------------------------------------------------------- //
    // Tools

    public static final ItemEntry<ManualItem> MANUAL = item("manual", ManualItem::new, "OpenComputers Manual",
            Rarity.COMMON);
    public static final ItemEntry<AnalyzerItem> ANALYZER = item("analyzer", AnalyzerItem::new, "Analyzer",
            Rarity.COMMON);
    public static final ItemEntry<DebuggerItem> DEBUGGER = item("debugger", DebuggerItem::new, "Network Debugger",
            Rarity.COMMON);
    public static final ItemEntry<WrenchItem> WRENCH = OCRegistration.REGISTRATE
            .item("wrench", WrenchItem::new)
            .tag(Wrenches.TOOLS_WRENCH, Wrenches.WRENCHES, Wrenches.MEKANISM_CONFIGURATORS)
            .lang("Scrench")
            .register();

    public static final ItemEntry<FacadeItem> FACADE = OCRegistration.REGISTRATE
            .item("facade", FacadeItem::new)
            .lang("Facade")
            .model(BlockModels::facadeItem)
            .register();

    // ----------------------------------------------------------------------- //
    // Processors and memory

    public static final ItemEntry<CPUItem> CPU0 = item("cpu0", p -> new CPUItem(p, 0),
            "Central Processing Unit (CPU) (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<CPUItem> CPU1 = item("cpu1", p -> new CPUItem(p, 1),
            "Central Processing Unit (CPU) (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<CPUItem> CPU2 = item("cpu2", p -> new CPUItem(p, 2),
            "Central Processing Unit (CPU) (Tier 3)", Rarity.RARE);
    public static final ItemEntry<APUItem> APU0 = item("apu0", p -> new APUItem(p, 0),
            "Accelerated Processing Unit (APU) (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<APUItem> APU1 = item("apu1", p -> new APUItem(p, 1),
            "Accelerated Processing Unit (APU) (Tier 3)", Rarity.RARE);
    public static final ItemEntry<APUItem> APU2 = item("apu2", p -> new APUItem(p, 2),
            "Accelerated Processing Unit (APU) (Creative)", Rarity.EPIC);
    public static final ItemEntry<ComponentBusItem> COMPONENT_BUS_0 = item("component_bus_0",
            p -> new ComponentBusItem(p, 0), "Component Bus (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<ComponentBusItem> COMPONENT_BUS_1 = item("component_bus_1",
            p -> new ComponentBusItem(p, 1), "Component Bus (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<ComponentBusItem> COMPONENT_BUS_2 = item("component_bus_2",
            p -> new ComponentBusItem(p, 2), "Component Bus (Tier 3)", Rarity.RARE);
    public static final ItemEntry<ComponentBusItem> COMPONENT_BUS_3 = item("component_bus_3",
            p -> new ComponentBusItem(p, 3), "Component Bus (Creative)", Rarity.EPIC);
    public static final ItemEntry<MemoryItem> MEMORY_0 = item("memory_0", p -> new MemoryItem(p, 0),
            "Memory (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<MemoryItem> MEMORY_1 = item("memory_1", p -> new MemoryItem(p, 1),
            "Memory (Tier 1.5)", Rarity.COMMON);
    public static final ItemEntry<MemoryItem> MEMORY_2 = item("memory_2", p -> new MemoryItem(p, 2),
            "Memory (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<MemoryItem> MEMORY_3 = item("memory_3", p -> new MemoryItem(p, 3),
            "Memory (Tier 2.5)", Rarity.UNCOMMON);
    public static final ItemEntry<MemoryItem> MEMORY_4 = item("memory_4", p -> new MemoryItem(p, 4),
            "Memory (Tier 3)", Rarity.RARE);
    public static final ItemEntry<MemoryItem> MEMORY_5 = item("memory_5", p -> new MemoryItem(p, 5),
            "Memory (Tier 3.5)", Rarity.RARE);
    public static final ItemEntry<EEPROMItem> EEPROM = item("eeprom", EEPROMItem::new, "EEPROM", Rarity.COMMON);

    // ----------------------------------------------------------------------- //
    // Storage

    public static final ItemEntry<HardDiskDriveItem> HARD_DISK_DRIVE_0 = item("hard_disk_drive_0",
            p -> new HardDiskDriveItem(p, 0), "Hard Disk Drive (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<HardDiskDriveItem> HARD_DISK_DRIVE_1 = item("hard_disk_drive_1",
            p -> new HardDiskDriveItem(p, 1), "Hard Disk Drive (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<HardDiskDriveItem> HARD_DISK_DRIVE_2 = item("hard_disk_drive_2",
            p -> new HardDiskDriveItem(p, 2), "Hard Disk Drive (Tier 3)", Rarity.RARE);

    /**
     * One item for all colors: the color is in the stack's NBT (see {@link FloppyDiskItem}), and the model picks the
     * matching {@code floppy_disk_<color>} texture through an override on the color item property.
     */
    public static final ItemEntry<FloppyDiskItem> FLOPPY_DISK = OCRegistration.REGISTRATE
            .item("floppy_disk", FloppyDiskItem::new)
            .lang("Floppy Disk")
            .model((ctx, prov) -> {
                var model = prov.generated(ctx,
                        prov.modLoc("item/floppy_disk_" + FloppyDiskItem.DEFAULT_COLOR.getSerializedName()));
                // Overrides are checked in order and the last match wins, so they go in ascending order.
                for (DyeColor color : DyeColor.values()) {
                    String name = "floppy_disk_" + color.getSerializedName();
                    var variant = prov.withExistingParent(name, prov.mcLoc("item/generated"))
                            .texture("layer0", prov.modLoc("item/" + name));
                    model.override()
                            .predicate(prov.modLoc(FloppyDiskItem.COLOR_PROPERTY),
                                    FloppyDiskItem.colorProperty(color))
                            .model(variant)
                            .end();
                }
            })
            .register();

    // ----------------------------------------------------------------------- //
    // Cards

    public static final ItemEntry<CardItem> DATA_CARD_0 = item("data_card_0",
            p -> new CardItem(p, 0),
            "Data Card (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<CardItem> DATA_CARD_1 = item("data_card_1",
            p -> new CardItem(p, 1),
            "Data Card (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<CardItem> DATA_CARD_2 = item("data_card_2",
            p -> new CardItem(p, 2),
            "Data Card (Tier 3)", Rarity.RARE);
    public static final ItemEntry<DebugCardItem> DEBUG_CARD = item("debug_card", DebugCardItem::new, "Debug Card",
            Rarity.EPIC);
    public static final ItemEntry<GraphicsCardItem> GRAPHICS_CARD_0 = item("graphics_card_0",
            p -> new GraphicsCardItem(p, 0), "Graphics Card (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<GraphicsCardItem> GRAPHICS_CARD_1 = item("graphics_card_1",
            p -> new GraphicsCardItem(p, 1), "Graphics Card (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<GraphicsCardItem> GRAPHICS_CARD_2 = item("graphics_card_2",
            p -> new GraphicsCardItem(p, 2), "Graphics Card (Tier 3)", Rarity.RARE);
    public static final ItemEntry<Item> INTERNET_CARD = item("internet_card", "Internet Card", Rarity.UNCOMMON);
    public static final ItemEntry<LinkedCardItem> LINKED_CARD = item("linked_card", LinkedCardItem::new,
            "Linked Card", Rarity.RARE);
    public static final ItemEntry<Item> NETWORK_CARD = item("network_card", "Network Card");
    public static final ItemEntry<Item> REDSTONE_CARD_0 = item("redstone_card_0", "Redstone Card (Tier 1)",
            Rarity.COMMON);
    public static final ItemEntry<Item> REDSTONE_CARD_1 = item("redstone_card_1", "Redstone Card (Tier 2)",
            Rarity.UNCOMMON);
    public static final ItemEntry<Item> WIRELESS_NETWORK_CARD_0 = item("wireless_network_card_0",
            "Wireless Network Card (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<Item> WIRELESS_NETWORK_CARD_1 = item("wireless_network_card_1",
            "Wireless Network Card (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<Item> WORLD_SENSOR_CARD = item("world_sensor_card", "World Sensor Card");

    // ----------------------------------------------------------------------- //
    // Upgrades

    public static final ItemEntry<BatteryUpgradeItem> BATTERY_UPGRADE_0 = item("battery_upgrade_0",
            p -> new BatteryUpgradeItem(p, 0), "Battery Upgrade (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<BatteryUpgradeItem> BATTERY_UPGRADE_1 = item("battery_upgrade_1",
            p -> new BatteryUpgradeItem(p, 1), "Battery Upgrade (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<BatteryUpgradeItem> BATTERY_UPGRADE_2 = item("battery_upgrade_2",
            p -> new BatteryUpgradeItem(p, 2), "Battery Upgrade (Tier 3)", Rarity.RARE);
    public static final ItemEntry<Item> SOLAR_GENERATOR_UPGRADE = item("solar_generator_upgrade",
            "Solar Generator Upgrade", Rarity.UNCOMMON);
    public static final ItemEntry<NavigationUpgradeItem> NAVIGATION_UPGRADE = item("navigation_upgrade",
            NavigationUpgradeItem::new, "Navigation Upgrade", Rarity.UNCOMMON);
    public static final ItemEntry<Item> PISTON_UPGRADE = item("piston_upgrade", "Piston Upgrade", Rarity.COMMON);
    public static final ItemEntry<Item> TRACTOR_BEAM_UPGRADE = item("tractor_beam_upgrade", "Tractor Beam Upgrade",
            Rarity.RARE);
    public static final ItemEntry<Item> CHUNKLOADER_UPGRADE = item("chunkloader_upgrade", "Chunkloader Upgrade",
            Rarity.RARE);
    public static final ItemEntry<Item> INVENTORY_CONTROLLER_UPGRADE = item("inventory_controller_upgrade",
            "Inventory Controller Upgrade", Rarity.UNCOMMON);
    public static final ItemEntry<Item> TANK_CONTROLLER_UPGRADE = item("tank_controller_upgrade",
            "Tank Controller Upgrade", Rarity.UNCOMMON);
    public static final ItemEntry<MfuItem> MFU = item("mfu", MfuItem::new, "MFU", Rarity.RARE);
    public static final ItemEntry<ContainerItem> CARD_CONTAINER_0 = item("card_container_0",
            p -> new ContainerItem(p, Slot.OCSlot.Card, 0), "Card Container (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<ContainerItem> CARD_CONTAINER_1 = item("card_container_1",
            p -> new ContainerItem(p, Slot.OCSlot.Card, 1), "Card Container (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<ContainerItem> CARD_CONTAINER_2 = item("card_container_2",
            p -> new ContainerItem(p, Slot.OCSlot.Card, 2), "Card Container (Tier 3)", Rarity.RARE);
    public static final ItemEntry<ContainerItem> UPGRADE_CONTAINER_0 = item("upgrade_container_0",
            p -> new ContainerItem(p, Slot.OCSlot.Upgrade, 0), "Upgrade Container (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<ContainerItem> UPGRADE_CONTAINER_1 = item("upgrade_container_1",
            p -> new ContainerItem(p, Slot.OCSlot.Upgrade, 1), "Upgrade Container (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<ContainerItem> UPGRADE_CONTAINER_2 = item("upgrade_container_2",
            p -> new ContainerItem(p, Slot.OCSlot.Upgrade, 2), "Upgrade Container (Tier 3)", Rarity.RARE);
    public static final ItemEntry<Item> INVENTORY_UPGRADE = item("inventory_upgrade", "Inventory Upgrade",
            Rarity.COMMON);
    public static final ItemEntry<Item> TANK_UPGRADE = item("tank_upgrade", "Tank Upgrade", Rarity.COMMON);
    public static final ItemEntry<Item> ANGEL_UPGRADE = item("angel_upgrade", "Angel Upgrade", Rarity.UNCOMMON);
    public static final ItemEntry<Item> CRAFTING_UPGRADE = item("crafting_upgrade", "Crafting Upgrade",
            Rarity.UNCOMMON);
    public static final ItemEntry<Item> EXPERIENCE_UPGRADE = item("experience_upgrade", "Experience Upgrade",
            Rarity.RARE);
    public static final ItemEntry<Item> GENERATOR_UPGRADE = item("generator_upgrade", "Generator Upgrade",
            Rarity.UNCOMMON);
    public static final ItemEntry<HoverUpgradeItem> HOVER_UPGRADE_0 = item("hover_upgrade_0",
            p -> new HoverUpgradeItem(p, 0), "Hover Upgrade (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<HoverUpgradeItem> HOVER_UPGRADE_1 = item("hover_upgrade_1",
            p -> new HoverUpgradeItem(p, 1), "Hover Upgrade (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<Item> LEASH_UPGRADE = item("leash_upgrade", "Leash Upgrade", Rarity.COMMON);
    public static final ItemEntry<Item> TRADING_UPGRADE = item("trading_upgrade", "Trading Upgrade",
            Rarity.UNCOMMON);
    public static final ItemEntry<Item> SIGN_UPGRADE = item("sign_upgrade", "Sign I/O Upgrade", Rarity.COMMON);
    public static final ItemEntry<DatabaseUpgradeItem> DATABASE_UPGRADE_0 = item("database_upgrade_0",
            p -> new DatabaseUpgradeItem(p, 0), "Database Upgrade (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<DatabaseUpgradeItem> DATABASE_UPGRADE_1 = item("database_upgrade_1",
            p -> new DatabaseUpgradeItem(p, 1), "Database Upgrade (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<DatabaseUpgradeItem> DATABASE_UPGRADE_2 = item("database_upgrade_2",
            p -> new DatabaseUpgradeItem(p, 2), "Database Upgrade (Tier 3)", Rarity.RARE);

    // ----------------------------------------------------------------------- //
    // Cases, servers and devices

    public static final ItemEntry<DroneItem> DRONE = OCRegistration.REGISTRATE
            .item("drone", DroneItem::new)
            .lang("Drone")
            .model(BlockModels::rendererItem)
            .register();
    public static final ItemEntry<Item> DRONE_CASE_0 = item("drone_case_0", "Drone Case (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<Item> DRONE_CASE_1 = item("drone_case_1", "Drone Case (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<Item> DRONE_CASE_3 = item("drone_case_3", "Drone Case (Creative)", Rarity.EPIC);
    public static final ItemEntry<Item> MICROCONTROLLER_CASE_0 = item("microcontroller_case_0",
            "Microcontroller Case (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<Item> MICROCONTROLLER_CASE_1 = item("microcontroller_case_1",
            "Microcontroller Case (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<Item> MICROCONTROLLER_CASE_3 = item("microcontroller_case_3",
            "Microcontroller Case (Creative)", Rarity.EPIC);
    public static final ItemEntry<Item> TABLET_CASE_0 = item("tablet_case_0", "Tablet Case (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<Item> TABLET_CASE_1 = item("tablet_case_1", "Tablet Case (Tier 2)",
            Rarity.UNCOMMON);
    public static final ItemEntry<Item> TABLET_CASE_3 = item("tablet_case_3", "Tablet Case (Creative)", Rarity.EPIC);
    public static final ItemEntry<ServerItem> SERVER_0 = item("server_0", p -> new ServerItem(p, 0),
            "Server (Tier 1)", Rarity.COMMON);
    public static final ItemEntry<ServerItem> SERVER_1 = item("server_1", p -> new ServerItem(p, 1),
            "Server (Tier 2)", Rarity.UNCOMMON);
    public static final ItemEntry<ServerItem> SERVER_2 = item("server_2", p -> new ServerItem(p, 2),
            "Server (Tier 3)", Rarity.RARE);
    public static final ItemEntry<ServerItem> SERVER_3 = item("server_3", p -> new ServerItem(p, 3),
            "Server (Creative)", Rarity.EPIC);
    public static final ItemEntry<Item> DISK_DRIVE_MOUNTABLE = item("disk_drive_mountable", "Disk Drive",
            p -> p.stacksTo(1));
    public static final ItemEntry<TabletItem> TABLET = OCRegistration.REGISTRATE
            .item("tablet", TabletItem::new)
            .lang("Tablet")
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/tablet_off"))
                    .override()
                    .predicate(prov.modLoc(TabletItem.RUNNING_PROPERTY), 1)
                    .model(prov.withExistingParent("tablet_on", prov.mcLoc("item/generated"))
                            .texture("layer0", prov.modLoc("item/tablet_on")))
                    .end())
            .register();
    public static final ItemEntry<TerminalItem> TERMINAL = OCRegistration.REGISTRATE
            .item("terminal", TerminalItem::new)
            .lang("Remote Terminal")
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/terminal_off"))
                    .override()
                    .predicate(prov.modLoc(TerminalItem.BOUND_PROPERTY), 1)
                    .model(prov.withExistingParent("terminal_on", prov.mcLoc("item/generated"))
                            .texture("layer0", prov.modLoc("item/terminal_on")))
                    .end())
            .register();
    public static final ItemEntry<Item> TERMINAL_SERVER = item("terminal_server", "Terminal Server");
    public static final ItemEntry<NanomachinesItem> NANOMACHINES = item("nanomachines",
            p -> new NanomachinesItem(p.stacksTo(64)), "Nanomachines", Rarity.UNCOMMON);
    public static final ItemEntry<AcidItem> ACID = item("acid", AcidItem::new, "Grog", Rarity.COMMON);
    public static final ItemEntry<ChameliumItem> CHAMELIUM = item("chamelium", ChameliumItem::new, "Chamelium",
            Rarity.COMMON);
    public static final ItemEntry<PocketGeneratorItem> POCKET_GENERATOR = OCRegistration.REGISTRATE
            .item("pocket_generator", PocketGeneratorItem::new)
            .lang("Pocket Generator")
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/pocket_generator"))
                    .override()
                    .predicate(prov.modLoc(PocketGeneratorItem.LIT_PROPERTY), 1)
                    .model(prov.withExistingParent("pocket_generator_lit", prov.mcLoc("item/generated"))
                            .texture("layer0", prov.modLoc("item/pocket_generator_lit")))
                    .end())
            .register();
    public static final ItemEntry<HoverBootsItem> HOVER_BOOTS = OCRegistration.REGISTRATE
            .item("hover_boots", HoverBootsItem::new)
            .properties(p -> p.rarity(Rarity.UNCOMMON))
            .lang("Hover Boots")
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/hover_boots"),
                    prov.modLoc("item/hover_boots_light")))
            .register();

    // ----------------------------------------------------------------------- //
    // Printing

    public static final ItemEntry<PrintItem> PRINT = OCRegistration.REGISTRATE
            .item("print", p -> new PrintItem(OCBlocks.PRINT.get(), p))
            .setData(com.tterrag.registrate.providers.ProviderType.LANG,
                    com.tterrag.registrate.util.nullness.NonNullBiConsumer.noop())
            .model(BlockModels::printItem)
            .register();
    public static final ItemEntry<TexturePickerItem> TEXTURE_PICKER = item("texture_picker", TexturePickerItem::new,
            "Texture Picker", Rarity.COMMON);
    public static final ItemEntry<Item> INK_CARTRIDGE = item("ink_cartridge", "Ink Cartridge", p -> p.stacksTo(1));
    public static final ItemEntry<Item> INK_CARTRIDGE_EMPTY = item("ink_cartridge_empty", "Ink Cartridge (Empty)",
            p -> p.stacksTo(1));

    // ----------------------------------------------------------------------- //

    private static ItemEntry<Item> item(String name, String displayName) {
        return item(name, displayName, UnaryOperator.identity());
    }

    private static ItemEntry<Item> item(String name, String displayName, Rarity rarity) {
        return item(name, displayName, p -> p.rarity(rarity));
    }

    private static ItemEntry<Item> item(String name, String displayName, UnaryOperator<Item.Properties> properties) {
        return OCRegistration.REGISTRATE
                .item(name, Item::new)
                .properties(properties::apply)
                .lang(displayName)
                .register();
    }

    private static <T extends Item> ItemEntry<T> item(String name, NonNullFunction<Item.Properties, T> factory,
                                                      String displayName, Rarity rarity) {
        return OCRegistration.REGISTRATE
                .item(name, factory)
                .properties(p -> p.rarity(rarity))
                .lang(displayName)
                .register();
    }

    public static void init() {}
}
