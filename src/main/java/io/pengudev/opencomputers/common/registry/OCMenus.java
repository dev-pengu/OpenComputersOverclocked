package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.client.gui.AdapterScreen;
import io.pengudev.opencomputers.client.gui.CaseScreen;
import io.pengudev.opencomputers.client.gui.DatabaseScreen;
import io.pengudev.opencomputers.client.gui.DiskDriveScreen;
import io.pengudev.opencomputers.common.menu.AdapterMenu;
import io.pengudev.opencomputers.common.menu.CaseMenu;
import io.pengudev.opencomputers.common.menu.DatabaseMenu;
import io.pengudev.opencomputers.common.menu.DiskDriveMenu;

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

    public static final MenuEntry<DatabaseMenu> DATABASE = OCRegistration.REGISTRATE
            .menu("database",
                    (MenuType<DatabaseMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new DatabaseMenu(type, id, inventory, buffer),
                    () -> DatabaseScreen::new)
            .register();

    public static final MenuEntry<DiskDriveMenu> DISK_DRIVE = OCRegistration.REGISTRATE
            .menu("disk_drive",
                    (MenuType<DiskDriveMenu> type, int id, Inventory inventory,
                     FriendlyByteBuf buffer) -> new DiskDriveMenu(type, id, inventory, buffer),
                    () -> DiskDriveScreen::new)
            .register();

    public static void init() {}
}
