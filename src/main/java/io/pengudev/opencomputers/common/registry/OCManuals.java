package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.common.manual.ManualContent;
import io.pengudev.opencomputers.common.manual.RegisteredManual;

/** The in-game manuals, Patchouli books loaded when the game loads, see {@link OCRegistrate#manual}. */
public class OCManuals {

    public static final RegisteredManual MANUAL = OCRegistration.REGISTRATE.manual("manual", ManualContent::define);

    public static void init() {}
}
