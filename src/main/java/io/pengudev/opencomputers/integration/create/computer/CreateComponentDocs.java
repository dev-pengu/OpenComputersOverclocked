package io.pengudev.opencomputers.integration.create.computer;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.group;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.icon;

/**
 * Docs of the components adapters make of Create's blocks with computer support: the same methods and events as
 * Create's CC: Tweaked peripherals, events as signals.
 */
final class CreateComponentDocs {

    private static final String GROUP = "create";
    private static final String ADAPTER = "Place an $(l:extensions/adapter)adapter$(/l) next to ";
    private static final String CONTROLLED = " While a computer is attached, the block is under its control, " +
            "like with CC: Tweaked.";

    private CreateComponentDocs() {}

    static void register() {
        group(GROUP, "Create", icon("create:cogwheel"));
        // Kinetics
        add(GROUP, "create_rotation_speed_controller", doc -> doc.from(KineticEnvironments.SpeedController.class)
                .obtain(ADAPTER + "a rotation speed controller.")
                .summary("A rotation speed controller: read and set the speed it targets." + CONTROLLED)
                .guide("extensions/adapter"));
        add(GROUP, "create_creative_motor", doc -> doc.from(KineticEnvironments.CreativeMotor.class)
                .obtain(ADAPTER + "a creative motor.")
                .summary("A creative motor: read and set the speed it generates.")
                .guide("extensions/adapter"));
        add(GROUP, "create_speedometer", doc -> doc.from(KineticEnvironments.Speedometer.class)
                .obtain(ADAPTER + "a speedometer.")
                .summary("A speedometer: the speed of the network it's on.")
                .signal("speed_change", "address, speed", "The speed changed; 0 while overstressed.")
                .guide("extensions/adapter"));
        add(GROUP, "create_stressometer", doc -> doc.from(KineticEnvironments.Stressometer.class)
                .obtain(ADAPTER + "a stressometer.")
                .summary("A stressometer: the stress on its network and its capacity.")
                .signal("stress_change", "address, stress, capacity", "The stress or capacity changed.")
                .signal("overstressed", "address", "The network became overstressed.")
                .guide("extensions/adapter"));
        add(GROUP, "create_sequenced_gearshift", doc -> doc.from(KineticEnvironments.SequencedGearshift.class)
                .obtain(ADAPTER + "a sequenced gearshift.")
                .summary("A sequenced gearshift: rotate by an angle or move pistons and gantries by a distance, " +
                        "and whether it's still doing so." + CONTROLLED)
                .guide("extensions/adapter"));
        add(GROUP, "create_sticker", doc -> doc.from(KineticEnvironments.Sticker.class)
                .obtain(ADAPTER + "a sticker.")
                .summary("A sticker: extend and retract it, and whether it's stuck to a block.")
                .guide("extensions/adapter"));
        // Displays
        add(GROUP, "create_nixie_tube", doc -> doc.from(DisplayEnvironments.NixieTube.class)
                .obtain(ADAPTER + "a nixie tube.")
                .summary("A nixie tube: set its text and colour, or make it show a signal." + CONTROLLED)
                .guide("extensions/adapter"));
        add(GROUP, "create_display_link", doc -> doc.from(DisplayEnvironments.DisplayLink.class)
                .obtain(ADAPTER + "a display link. A display link on an adapter, case, rack or microcontroller " +
                        "can also show this text, as its \"From Computer\" source.")
                .summary("A display link: write lines of text, which it shows on its target, like a terminal: " +
                        "move the cursor, write, clear, then update.")
                .guide("extensions/adapter"));
        // Trains
        add(GROUP, "create_signal", doc -> doc.from(TrainEnvironments.Signal.class)
                .obtain(ADAPTER + "a train signal.")
                .summary("A train signal: its state, forcing it red, its type, and the trains blocking it.")
                .signal("train_signal_state_change", "address, state", "The signal's state changed, e.g. to " +
                        "RED.")
                .guide("extensions/adapter"));
        add(GROUP, "create_train_observer", doc -> doc.from(TrainEnvironments.TrainObserver.class)
                .obtain(ADAPTER + "a train observer.")
                .summary("A train observer: whether a train is passing, and which.")
                .signal("train_passing", "address, train", "A train started passing.")
                .signal("train_passed", "address, train", "A train finished passing.")
                .guide("extensions/adapter"));
        add(GROUP, "create_station", doc -> doc.from(TrainEnvironments.Station.class)
                .obtain(ADAPTER + "a train station.")
                .summary("A train station: assemble and disassemble trains, the station's and the present train's " +
                        "names, and read and set the train's schedule, as a table.")
                .signal("train_imminent", "address, train", "A train is about to arrive.")
                .signal("train_arrival", "address, train", "A train arrived.")
                .signal("train_departure", "address, train", "A train left.")
                .guide("extensions/adapter"));
        // Logistics
        add(GROUP, "create_frogport", doc -> doc.from(LogisticsEnvironments.PackagePort.class)
                .obtain(ADAPTER + "a frogport.")
                .summary("A frogport: the address filter of packages it takes, and its configuration.")
                .signal("package_received", "address, packageAddress", "A package arrived.")
                .signal("package_sent", "address, packageAddress", "A package left.")
                .guide("extensions/adapter"));
        add(GROUP, "create_postbox", doc -> doc.from(LogisticsEnvironments.PackagePort.class)
                .obtain(ADAPTER + "a postbox.")
                .summary("A postbox: the address filter of packages it takes, and its configuration.")
                .signal("package_received", "address, packageAddress", "A package arrived.")
                .signal("package_sent", "address, packageAddress", "A package left.")
                .guide("extensions/adapter"));
        add(GROUP, "create_packager", doc -> doc.from(LogisticsEnvironments.Packager.class)
                .value("Package", "A package, from getPackage: its address, its contents and its order.",
                        PackageValue.class)
                .obtain(ADAPTER + "a packager.")
                .summary("A packager: what it can pack, making packages, and the address it gives them.")
                .signal("package_created", "address, packageAddress", "It made a package.")
                .signal("package_received", "address, packageAddress", "A package arrived.")
                .guide("extensions/adapter"));
        add(GROUP, "create_repackager", doc -> doc.from(LogisticsEnvironments.Packager.class)
                .obtain(ADAPTER + "a re-packager.")
                .summary("A re-packager: the same as a $(l:api:create_packager)packager$(/l).")
                .signal("package_created", "address, packageAddress", "It made a package.")
                .signal("package_received", "address, packageAddress", "A package arrived.")
                .signal("package_repackaged", "address, packageAddress, count", "Packages were repackaged.")
                .guide("extensions/adapter"));
        add(GROUP, "create_stock_ticker", doc -> doc.from(LogisticsEnvironments.StockTicker.class)
                .obtain(ADAPTER + "a stock ticker.")
                .summary("A stock ticker: the stock of its logistics network, item by item, and ordering items, " +
                        "filtered like Create's computer API.")
                .guide("extensions/adapter"));
        add(GROUP, "create_redstone_requester", doc -> doc.from(LogisticsEnvironments.RedstoneRequester.class)
                .obtain(ADAPTER + "a redstone requester.")
                .summary("A redstone requester: read and set its request and address, and request now.")
                .guide("extensions/adapter"));
        add(GROUP, "create_table_cloth_shop", doc -> doc.from(LogisticsEnvironments.TableClothShop.class)
                .obtain(ADAPTER + "a table cloth.")
                .summary("A table cloth shop: whether it's a shop, its address, price and wares.")
                .guide("extensions/adapter"));
    }
}
