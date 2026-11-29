package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.client.gui.AdapterScreen;
import io.pengudev.opencomputers.client.gui.AssemblerScreen;
import io.pengudev.opencomputers.client.gui.CaseScreen;
import io.pengudev.opencomputers.client.gui.ChargerScreen;
import io.pengudev.opencomputers.client.gui.DatabaseScreen;
import io.pengudev.opencomputers.client.gui.DisassemblerScreen;
import io.pengudev.opencomputers.client.gui.DiskDriveMountableScreen;
import io.pengudev.opencomputers.client.gui.DiskDriveScreen;
import io.pengudev.opencomputers.client.gui.DroneScreen;
import io.pengudev.opencomputers.client.gui.PocketGeneratorScreen;
import io.pengudev.opencomputers.client.gui.PrinterScreen;
import io.pengudev.opencomputers.client.gui.RackScreen;
import io.pengudev.opencomputers.client.gui.RaidScreen;
import io.pengudev.opencomputers.client.gui.RelayScreen;
import io.pengudev.opencomputers.client.gui.RobotScreen;
import io.pengudev.opencomputers.client.gui.ServerScreen;
import io.pengudev.opencomputers.client.gui.TabletContainerScreen;
import io.pengudev.opencomputers.common.menu.AdapterMenu;
import io.pengudev.opencomputers.common.menu.AssemblerMenu;
import io.pengudev.opencomputers.common.menu.CaseMenu;
import io.pengudev.opencomputers.common.menu.ChargerMenu;
import io.pengudev.opencomputers.common.menu.DatabaseMenu;
import io.pengudev.opencomputers.common.menu.DisassemblerMenu;
import io.pengudev.opencomputers.common.menu.DiskDriveMenu;
import io.pengudev.opencomputers.common.menu.DiskDriveMountableMenu;
import io.pengudev.opencomputers.common.menu.DroneMenu;
import io.pengudev.opencomputers.common.menu.PocketGeneratorMenu;
import io.pengudev.opencomputers.common.menu.PrinterMenu;
import io.pengudev.opencomputers.common.menu.RackMenu;
import io.pengudev.opencomputers.common.menu.RaidMenu;
import io.pengudev.opencomputers.common.menu.RelayMenu;
import io.pengudev.opencomputers.common.menu.RobotMenu;
import io.pengudev.opencomputers.common.menu.ServerMenu;
import io.pengudev.opencomputers.common.menu.TabletContainerMenu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

import com.tterrag.registrate.util.entry.MenuEntry;

public class OCMenus {

    public static final MenuEntry<CaseMenu> CASE = OCRegistration.REGISTRATE
            .menu("case",
                    (MenuType<CaseMenu> type, int id, Inventory inventory, FriendlyByteBuf buffer) -> new CaseMenu(type,
                            id, inventory, buffer),
                    () -> CaseScreen::new)
            .register();

    public static final MenuEntry<AdapterMenu> ADAPTER = OCRegistration.REGISTRATE
            .menu("adapter",
                    (MenuType<AdapterMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new AdapterMenu(type, id, inventory, buffer),
                    () -> AdapterScreen::new)
            .register();

    public static final MenuEntry<PocketGeneratorMenu> POCKET_GENERATOR = OCRegistration.REGISTRATE
            .menu("pocket_generator",
                    (MenuType<PocketGeneratorMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new PocketGeneratorMenu(type, id, inventory, buffer),
                    () -> PocketGeneratorScreen::new)
            .register();

    public static final MenuEntry<DatabaseMenu> DATABASE = OCRegistration.REGISTRATE
            .menu("database",
                    (MenuType<DatabaseMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new DatabaseMenu(type, id, inventory, buffer),
                    () -> DatabaseScreen::new)
            .register();

    public static final MenuEntry<RackMenu> RACK = OCRegistration.REGISTRATE
            .menu("rack",
                    (MenuType<RackMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new RackMenu(type, id, inventory, buffer),
                    () -> RackScreen::new)
            .register();

    public static final MenuEntry<ServerMenu> SERVER = OCRegistration.REGISTRATE
            .menu("server",
                    (MenuType<ServerMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new ServerMenu(type, id, inventory, buffer),
                    () -> ServerScreen::new)
            .register();

    public static final MenuEntry<DiskDriveMountableMenu> DISK_DRIVE_MOUNTABLE = OCRegistration.REGISTRATE
            .menu("disk_drive_mountable",
                    (MenuType<DiskDriveMountableMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new DiskDriveMountableMenu(type, id, inventory, buffer),
                    () -> DiskDriveMountableScreen::new)
            .register();

    public static final MenuEntry<RobotMenu> ROBOT = OCRegistration.REGISTRATE
            .menu("robot",
                    (MenuType<RobotMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new RobotMenu(type, id, inventory, buffer),
                    () -> RobotScreen::new)
            .register();

    public static final MenuEntry<DroneMenu> DRONE = OCRegistration.REGISTRATE
            .menu("drone",
                    (MenuType<DroneMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new DroneMenu(type, id, inventory, buffer),
                    () -> DroneScreen::new)
            .register();

    public static final MenuEntry<TabletContainerMenu> TABLET_CONTAINER = OCRegistration.REGISTRATE
            .menu("tablet_container",
                    (MenuType<TabletContainerMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new TabletContainerMenu(type, id, inventory, buffer),
                    () -> TabletContainerScreen::new)
            .register();

    public static final MenuEntry<DisassemblerMenu> DISASSEMBLER = OCRegistration.REGISTRATE
            .menu("disassembler",
                    (MenuType<DisassemblerMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new DisassemblerMenu(type, id, inventory, buffer),
                    () -> DisassemblerScreen::new)
            .register();

    public static final MenuEntry<PrinterMenu> PRINTER = OCRegistration.REGISTRATE
            .menu("printer",
                    (MenuType<PrinterMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new PrinterMenu(type, id, inventory, buffer),
                    () -> PrinterScreen::new)
            .register();

    public static final MenuEntry<ChargerMenu> CHARGER = OCRegistration.REGISTRATE
            .menu("charger",
                    (MenuType<ChargerMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new ChargerMenu(type, id, inventory, buffer),
                    () -> ChargerScreen::new)
            .register();

    public static final MenuEntry<AssemblerMenu> ASSEMBLER = OCRegistration.REGISTRATE
            .menu("assembler",
                    (MenuType<AssemblerMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new AssemblerMenu(type, id, inventory, buffer),
                    () -> AssemblerScreen::new)
            .register();

    public static final MenuEntry<RelayMenu> RELAY = OCRegistration.REGISTRATE
            .menu("relay",
                    (MenuType<RelayMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new RelayMenu(type, id, inventory, buffer),
                    () -> RelayScreen::new)
            .register();

    public static final MenuEntry<RaidMenu> RAID = OCRegistration.REGISTRATE
            .menu("raid",
                    (MenuType<RaidMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new RaidMenu(type, id, inventory, buffer),
                    () -> RaidScreen::new)
            .register();

    public static final MenuEntry<DiskDriveMenu> DISK_DRIVE = OCRegistration.REGISTRATE
            .menu("disk_drive",
                    (MenuType<DiskDriveMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new DiskDriveMenu(type, id, inventory, buffer),
                    () -> DiskDriveScreen::new)
            .register();

    public static void init() {}
}
