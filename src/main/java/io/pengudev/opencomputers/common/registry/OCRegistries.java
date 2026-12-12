package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.common.registry.OCRegistry.RLKeyed;
import io.pengudev.opencomputers.common.template.DisassemblerTemplate;
import io.pengudev.opencomputers.common.template.Template;

public final class OCRegistries {

    public static final OCRegistry.RLKeyed<Machine> MACHINES = new OCRegistry.RLKeyed<>(Constants.resource("machine"));
    public static final OCRegistry.RLKeyed<Template> ASSEMBLER_TEMPLATES = new OCRegistry.RLKeyed<>(
            Constants.resource("assembler_templates"));
    public static final OCRegistry.RLKeyed<DisassemblerTemplate> DISASSEMBLER_TEMPLATES = new RLKeyed<>(
            Constants.resource("disassembler_templates"));

    public static void init() {}
}
