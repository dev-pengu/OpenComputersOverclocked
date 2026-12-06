package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.common.manual.ManualContent;
import io.pengudev.opencomputers.common.manual.RegisteredManual;

/** The in-game manual, which the Data Pad shows, see {@link OCRegistrate#manual}. */
public class OCManuals {

    public static final RegisteredManual MANUAL = OCRegistration.REGISTRATE.manual("manual", ManualContent::define);

    public static void init() {}
}
