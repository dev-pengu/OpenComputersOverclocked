package io.pengudev.opencomputers.integration.create.computer;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.common.apidoc.ComponentDoc;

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
    private static final String SLOT = "slot <n> out of range, available slots between 1 and <max>";

    private CreateComponentDocs() {}

    static void register() {
        group(GROUP, "Create", icon("create:cogwheel"));
        // Kinetics
        add(GROUP, "create_rotation_speed_controller", doc -> doc.from(KineticEnvironments.SpeedController.class)
                .obtain(ADAPTER + "a rotation speed controller.")
                .summary("A rotation speed controller: read and set the speed it targets, in RPM, -256 to 256." +
                        CONTROLLED)
                .example(
                        "local controller = require(\"component\").create_rotation_speed_controller\n" +
                                "-- Speed up gradually, to spare the network's stress.\n" +
                                "for speed = 16, 128, 16 do\n" +
                                "  controller.setTargetSpeed(speed)\n" +
                                "  os.sleep(1)\n" +
                                "end\n" +
                                "print(\"Target: \" .. controller.getTargetSpeed() .. \" RPM\")")
                .guide("extensions/adapter"));
        add(GROUP, "create_creative_motor", doc -> doc.from(KineticEnvironments.CreativeMotor.class)
                .obtain(ADAPTER + "a creative motor.")
                .summary("A creative motor: read and set the speed it generates, in RPM, -256 to 256; negative " +
                        "turns the other way.")
                .example(
                        "local motor = require(\"component\").create_creative_motor\n" +
                                "-- Reverse the motor.\n" +
                                "motor.setGeneratedSpeed(-motor.getGeneratedSpeed())")
                .guide("extensions/adapter"));
        add(GROUP, "create_speedometer", doc -> doc.from(KineticEnvironments.Speedometer.class)
                .obtain(ADAPTER + "a speedometer.")
                .summary("A speedometer: the speed of the network it's on, in RPM.")
                .signal("speed_change", "address, speed", "The speed changed; 0 while overstressed.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local event = require(\"event\")\n" +
                                "print(\"Speed: \" .. component.create_speedometer.getSpeed() .. \" RPM\")\n" +
                                "while true do\n" +
                                "  local _, _, speed = event.pull(\"speed_change\")\n" +
                                "  print(\"Now \" .. speed .. \" RPM\")\n" +
                                "end")
                .guide("extensions/adapter"));
        add(GROUP, "create_stressometer", doc -> doc.from(KineticEnvironments.Stressometer.class)
                .obtain(ADAPTER + "a stressometer.")
                .summary("A stressometer: the stress on its network and its capacity, in stress units.")
                .signal("stress_change", "address, stress, capacity", "The stress or capacity changed.")
                .signal("overstressed", "address", "The network became overstressed.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local event = require(\"event\")\n" +
                                "local gauge = component.create_stressometer\n" +
                                "print((\"%d / %d su\"):format(gauge.getStress(), gauge.getStressCapacity()))\n" +
                                "-- Warn when the network breaks down.\n" +
                                "event.listen(\"overstressed\", function()\n" +
                                "  print(\"Overstressed!\")\n" +
                                "end)")
                .guide("extensions/adapter"));
        add(GROUP, "create_sequenced_gearshift", doc -> doc.from(KineticEnvironments.SequencedGearshift.class)
                .obtain(ADAPTER + "a sequenced gearshift.")
                .summary("A sequenced gearshift: rotate by an angle or move pistons and gantries by a distance, " +
                        "and whether it's still doing so. Each call replaces the instructions set in its screen, " +
                        "and the sign of the angle or distance is ignored: use a negative modifier to go back." +
                        CONTROLLED)
                .example(
                        "local gearshift = require(\"component\").create_sequenced_gearshift\n" +
                                "-- Push a gantry 5 blocks out and bring it back.\n" +
                                "for _, modifier in ipairs({1, -1}) do\n" +
                                "  gearshift.move(5, modifier)\n" +
                                "  repeat os.sleep(0.5) until not gearshift.isRunning()\n" +
                                "end")
                .guide("extensions/adapter"));
        add(GROUP, "create_sticker", doc -> doc.from(KineticEnvironments.Sticker.class)
                .obtain(ADAPTER + "a sticker.")
                .summary("A sticker: extend and retract it, and whether it's stuck to a block. Extending it " +
                        "next to a block glues the block to its contraption.")
                .example(
                        "local sticker = require(\"component\").create_sticker\n" +
                                "sticker.extend()\n" +
                                "os.sleep(0.5)\n" +
                                "if sticker.isAttachedToBlock() then\n" +
                                "  print(\"Holding a block\")\n" +
                                "else\n" +
                                "  print(\"Nothing to hold\")\n" +
                                "  sticker.retract()\n" +
                                "end")
                .guide("extensions/adapter"));
        // Displays
        add(GROUP, "create_nixie_tube", doc -> doc.from(DisplayEnvironments.NixieTube.class)
                .obtain(ADAPTER + "a nixie tube.")
                .summary("A nixie tube: set the text and colour of its row of tubes, or make it show a signal " +
                        "light. Colours are dye names, e.g. $(code)light_blue$()." + CONTROLLED)
                .raises("setText", ErrorMessage.UNKNOWN_COLOR.formatted("<name>"), "the colour isn't a dye's name.")
                .raises("setTextColor", ErrorMessage.UNKNOWN_COLOR.formatted("<name>"),
                        "the colour isn't a dye's name.")
                .raises("setTextColour", ErrorMessage.UNKNOWN_COLOR.formatted("<name>"),
                        "the colour isn't a dye's name.")
                .raises("setSignal", ErrorMessage.BAD_NUMBER_FIELD.formatted("<field>"),
                        "a field of the table isn't a number.")
                .raises("setSignal", ErrorMessage.FIELD_OUT_OF_RANGE.formatted("<field>", "<min>", "<max>"),
                        "a field is out of its range, e.g. r above 255.")
                .example(
                        "local tube = require(\"component\").create_nixie_tube\n" +
                                "tube.setText(\"OK\", \"lime\")\n" +
                                "os.sleep(5)\n" +
                                "-- A red light blinking once a second.\n" +
                                "tube.setSignal({r = 255, g = 0, b = 0, blinkPeriod = 20, blinkOffTime = 10})")
                .guide("extensions/adapter"));
        add(GROUP, "create_display_link", doc -> doc.from(DisplayEnvironments.DisplayLink.class)
                .obtain(ADAPTER + "a display link. A display link on an adapter, case, rack or microcontroller " +
                        "can also show this text, as its \"From Computer\" source.")
                .summary("A display link: write lines of text, which it shows on its target, like a terminal: " +
                        "move the cursor, write, clear, then update. The cursor starts at 1, 1; nothing shows " +
                        "until $(code)update$() is called. $(code)getSize$() is 0, 0 when it has no target.")
                .raises("writeBytes", ErrorMessage.BAD_BYTE_LIST,
                        "the table isn't a list of numbers.")
                .example(
                        "local link = require(\"component\").create_display_link\n" +
                                "while true do\n" +
                                "  link.clear()\n" +
                                "  link.setCursorPos(1, 1)\n" +
                                "  link.write(\"Time: \" .. os.date(\"%H:%M\"))\n" +
                                "  link.setCursorPos(1, 2)\n" +
                                "  link.write(\"Uptime: \" .. math.floor(require(\"computer\").uptime()) .. \"s\")\n" +
                                "  link.update()\n" +
                                "  os.sleep(5)\n" +
                                "end")
                .guide("extensions/adapter"));
        // Trains
        add(GROUP, "create_signal", doc -> doc.from(TrainEnvironments.Signal.class)
                .obtain(ADAPTER + "a train signal.")
                .summary("A train signal: its state, forcing it red, its type, and the trains blocking it.")
                .signal("train_signal_state_change", "address, state", "The signal's state changed, e.g. to " +
                        "RED.")
                .fails("listBlockingTrainNames", ErrorMessage.NO_SIGNAL, "the signal isn't placed on a track yet.")
                .fails("getSignalType", ErrorMessage.NO_SIGNAL, "the signal isn't placed on a track yet.")
                .fails("cycleSignalType", ErrorMessage.NO_SIGNAL, "the signal isn't placed on a track yet.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local event = require(\"event\")\n" +
                                "local signal = component.create_signal\n" +
                                "-- Hold trains while the crossing is busy.\n" +
                                "signal.setForcedRed(true)\n" +
                                "os.sleep(10)\n" +
                                "signal.setForcedRed(false)\n" +
                                "local _, _, state = event.pull(\"train_signal_state_change\")\n" +
                                "print(\"Signal is now \" .. state)")
                .guide("extensions/adapter"));
        add(GROUP, "create_train_observer", doc -> doc.from(TrainEnvironments.TrainObserver.class)
                .obtain(ADAPTER + "a train observer.")
                .summary("A train observer: whether a train is passing, and which.")
                .signal("train_passing", "address, train", "A train started passing.")
                .signal("train_passed", "address, train", "A train finished passing.")
                .example(
                        "local event = require(\"event\")\n" +
                                "-- Count the trains going by.\n" +
                                "local count = 0\n" +
                                "while true do\n" +
                                "  local _, _, train = event.pull(\"train_passed\")\n" +
                                "  count = count + 1\n" +
                                "  print(count .. \": \" .. train)\n" +
                                "end")
                .guide("extensions/adapter"));
        add(GROUP, "create_station", doc -> doc.from(TrainEnvironments.Station.class)
                .obtain(ADAPTER + "a train station.")
                .summary("A train station: assemble and disassemble trains, the station's and the present train's " +
                        "names, and read and set the train's schedule, as a table like Create's computer API " +
                        "has it, with $(code)entries$(), each with an $(code)instruction$() and " +
                        "$(code)conditions$().")
                .signal("train_imminent", "address, train", "A train is about to arrive.")
                .signal("train_arrival", "address, train", "A train arrived.")
                .signal("train_departure", "address, train", "A train left.")
                .fails(null, ErrorMessage.STATION_NOT_ON_TRACK, "the station isn't on a track.")
                .fails(null, ErrorMessage.NO_TRAIN_PRESENT,
                        "for the present train's methods, no train is at the station.")
                .fails("assemble", ErrorMessage.NOT_IN_ASSEMBLY_MODE, "the station isn't in assembly mode.")
                .fails("assemble", ErrorMessage.CANNOT_ASSEMBLE_TRAIN, "the train couldn't be assembled, e.g. it has " +
                        "no controls or bogeys.")
                .fails("disassemble", ErrorMessage.IN_ASSEMBLY_MODE, "the station is in assembly mode.")
                .fails("disassemble", ErrorMessage.CANNOT_DISASSEMBLE_TRAIN, "the train can't be disassembled here.")
                .fails("setAssemblyMode", ErrorMessage.CANNOT_ENTER_ASSEMBLY_MODE,
                        "it can't, e.g. a train is at the station.")
                .fails("setStationName", ErrorMessage.CANNOT_SET_STATION_NAME, "the name couldn't be set.")
                .fails("getSchedule", ErrorMessage.NO_SCHEDULE, "the train has no schedule.")
                .raises("setSchedule", ErrorMessage.EMPTY_SCHEDULE, "the schedule has no entries.")
                .failsWith("canTrainReach", "false", ErrorMessage.NO_TARGET, "no station matches the name.")
                .failsWith("canTrainReach", "false", ErrorMessage.CANNOT_REACH,
                        "stations match but the train can't get there.")
                .fails("distanceTo", ErrorMessage.NO_TARGET, "no station matches the name.")
                .fails("distanceTo", ErrorMessage.CANNOT_REACH, "stations match but the train can't get there.")
                .example(
                        "local component = require(\"component\")\n" +
                                "local event = require(\"event\")\n" +
                                "local station = component.create_station\n" +
                                "-- Send each arriving train on to the depot.\n" +
                                "while true do\n" +
                                "  event.pull(\"train_arrival\")\n" +
                                "  if station.canTrainReach(\"Depot*\") then\n" +
                                "    station.setSchedule({entries = {{\n" +
                                "      instruction = {id = \"create:destination\", data = {text = \"Depot*\"}},\n" +
                                "      conditions = {{{id = \"create:delay\", data = {value = 5, time_unit = 1}}}}\n" +
                                "    }}})\n" +
                                "  else\n" +
                                "    print(station.getTrainName() .. \" can't reach the depot\")\n" +
                                "  end\n" +
                                "end")
                .guide("extensions/adapter"));
        // Logistics
        add(GROUP, "create_frogport", doc -> packagePort(doc, "frogport")
                .example(
                        "local port = require(\"component\").create_frogport\n" +
                                "port.setAddress(\"Storage\")\n" +
                                "for slot, stack in pairs(port.list()) do\n" +
                                "  print(slot, stack.count .. \"x \" .. stack.name)\n" +
                                "end"));
        add(GROUP, "create_postbox", doc -> packagePort(doc, "postbox")
                .example(
                        "local component = require(\"component\")\n" +
                                "local event = require(\"event\")\n" +
                                "component.create_postbox.setAddress(\"Base\")\n" +
                                "while true do\n" +
                                "  local _, _, address = event.pull(\"package_received\")\n" +
                                "  print(\"Mail for \" .. address)\n" +
                                "end"));
        add(GROUP, "create_packager", doc -> packager(doc, "a packager.", "A packager: what's in the " +
                "inventory it's on, making packages, and the address it gives them, its sign's unless set here.")
                .example(
                        "local packager = require(\"component\").create_packager\n" +
                                "packager.setAddress(\"Workshop\")\n" +
                                "if packager.makePackage() then\n" +
                                "  local package = packager.getPackage()\n" +
                                "  print(\"Packed for \" .. package.getAddress())\n" +
                                "  for slot, stack in pairs(package.list()) do\n" +
                                "    print(slot, stack.count .. \"x \" .. stack.name)\n" +
                                "  end\n" +
                                "end"));
        add(GROUP, "create_repackager", doc -> packager(doc, "a re-packager.", "A re-packager: the same as a " +
                "$(l:api:create_packager)packager$(/l), for the packages of an order.")
                .signal("package_repackaged", "address, packageAddress, count", "Packages were repackaged.")
                .example(
                        "local event = require(\"event\")\n" +
                                "while true do\n" +
                                "  local _, _, address, count = event.pull(\"package_repackaged\")\n" +
                                "  print(\"Repackaged \" .. count .. \" for \" .. address)\n" +
                                "end"));
        add(GROUP, "create_stock_ticker", doc -> doc.from(LogisticsEnvironments.StockTicker.class)
                .obtain(ADAPTER + "a stock ticker.")
                .summary("A stock ticker: the stock of its logistics network, item by item, and ordering items. " +
                        "A filter is a table matched against an item's details, like Create's computer API: " +
                        "e.g. $(code){name = \"minecraft:iron_ingot\"}$(), " +
                        "$(code){tags = {[\"forge:ingots\"] = true}}$(), or " +
                        "$(code){count = {_op = \">=\", value = 64}}$(); $(code)_requestCount$() limits how many " +
                        "are taken. $(code)list$() and $(code)getItemDetail$() are the payments it received.")
                .raises("getStockItemDetail", SLOT, "the index isn't one of the stock's entries.")
                .raises("getItemDetail", SLOT, "the slot isn't one of the payment slots.")
                .raises("requestFiltered", ErrorMessage.FILTER_NOT_TABLE, "a filter isn't a table.")
                .raises("requestFiltered", ErrorMessage.INVALID_REQUEST_COUNT,
                        "_requestCount is below 1 or not a number.")
                .raises("requestFiltered", ErrorMessage.UNKNOWN_OPERATOR.formatted("<op>"),
                        "a filter uses an unknown _op.")
                .raises("requestFiltered", ErrorMessage.INVALID_MATCH_MODE.formatted("<mode>"),
                        "a filter's _mode isn't one of them.")
                .example(
                        "local ticker = require(\"component\").create_stock_ticker\n" +
                                "for _, stack in ipairs(ticker.stock()) do\n" +
                                "  print(stack.count .. \"x \" .. stack.name)\n" +
                                "end\n" +
                                "-- Send up to 32 ingots of any kind to the workshop.\n" +
                                "local sent = ticker.requestFiltered(\"Workshop\",\n" +
                                "  {tags = {[\"forge:ingots\"] = true}, _requestCount = 32})\n" +
                                "print(\"Requested \" .. sent .. \" items\")")
                .guide("extensions/adapter"));
        add(GROUP, "create_redstone_requester", doc -> doc.from(LogisticsEnvironments.RedstoneRequester.class)
                .obtain(ADAPTER + "a redstone requester.")
                .summary("A redstone requester: read and set its request and address, and request now. Items " +
                        "are ids, e.g. $(code)\"minecraft:iron_ingot\"$(), or tables with $(code)name$() and " +
                        "$(code)count$().")
                .raises("setRequest", ErrorMessage.COUNT_EXCEEDS_LIMIT.formatted("<name>"),
                        "an item's count is above 256.")
                .raises("setCraftingRequest", ErrorMessage.COUNT_EXCEEDS_LIMIT.formatted("<name>"),
                        "an item's count is above 256.")
                .raises("setConfiguration", ErrorMessage.UNKNOWN_CONFIGURATION.formatted("<name>",
                        "\"allow_partial\" and \"strict\""), "the configuration isn't one of them.")
                .example(
                        "local requester = require(\"component\").create_redstone_requester\n" +
                                "requester.setRequest({name = \"minecraft:iron_ingot\", count = 64}, " +
                                "\"minecraft:coal\")\n" +
                                "requester.setAddress(\"Smeltery\")\n" +
                                "requester.setConfiguration(\"allow_partial\")\n" +
                                "requester.request()")
                .guide("extensions/adapter"));
        add(GROUP, "create_table_cloth_shop", doc -> doc.from(LogisticsEnvironments.TableClothShop.class)
                .obtain(ADAPTER + "a table cloth.")
                .summary("A table cloth shop: whether it's a shop, the address bought items are sent to, its " +
                        "price and wares.")
                .fails(null, ErrorMessage.NOT_A_SHOP, "for all but isShop and setWares, the table cloth " +
                        "isn't a shop.")
                .fails("setWares", ErrorMessage.TABLE_CLOTH_NOT_EMPTY, "items are on the table cloth.")
                .raises("setWares", ErrorMessage.INVALID_WARE_ENTRY, "an item isn't a table.")
                .raises("setWares", ErrorMessage.INVALID_ITEM_AT_INDEX.formatted("<n>"),
                        "an item's name isn't an item.")
                .raises("setWares", ErrorMessage.COUNT_EXCEEDS_LIMIT.formatted("<name>"),
                        "an item's count is above 256.")
                .example(
                        "local shop = require(\"component\").create_table_cloth_shop\n" +
                                "if shop.isShop() then\n" +
                                "  shop.setPriceTagItem(\"minecraft:emerald\")\n" +
                                "  shop.setPriceTagCount(3)\n" +
                                "  for _, ware in ipairs(shop.getWares()) do\n" +
                                "    print(ware.count .. \"x \" .. ware.displayName)\n" +
                                "  end\n" +
                                "end")
                .guide("extensions/adapter"));
    }

    private static ComponentDoc.Builder packagePort(ComponentDoc.Builder doc, String block) {
        return doc.from(LogisticsEnvironments.PackagePort.class)
                .obtain(ADAPTER + "a " + block + ".")
                .summary("A " + block + ": the address filter of packages it takes, what's in its inventory, " +
                        "and whether it also receives packages ($(code)send_recieve$(), spelled like Create's) " +
                        "or only sends them ($(code)send$()).")
                .signal("package_received", "address, packageAddress", "A package arrived.")
                .signal("package_sent", "address, packageAddress", "A package left.")
                .raises("getItemDetail", SLOT, "the slot isn't one of its inventory's.")
                .raises("setConfiguration", ErrorMessage.UNKNOWN_CONFIGURATION.formatted("<name>",
                        "\"send_recieve\" and \"send\""), "the configuration isn't one of them.")
                .guide("extensions/adapter");
    }

    private static ComponentDoc.Builder packager(ComponentDoc.Builder doc, String block, String summary) {
        return doc.from(LogisticsEnvironments.Packager.class)
                .value("Package", "A package, from getPackage: its address, which can be changed while the " +
                        "packager still holds it, its contents and its order. It isn't saved: after the " +
                        "computer is reloaded, its methods fail with \"package was lost when the computer was " +
                        "reloaded\". Changing the address of a package the packager no longer holds fails with " +
                        "\"package is not editable\".", PackageValue.class)
                .obtain(ADAPTER + block)
                .summary(summary)
                .signal("package_created", "address, packageAddress", "It made a package.")
                .signal("package_received", "address, packageAddress", "A package arrived.")
                .raises("getItemDetail", SLOT, "the slot isn't one of the inventory's, or the package's.")
                .guide("extensions/adapter");
    }
}
