package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_client",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/client")
public class ClientConfig {

    @Configurable
    @Configurable.Comment({
            "The volume multiplier applied to sounds from this mod, like disk access sounds. Disable sounds by",
            "setting this to zero."
    })
    @Configurable.DecimalRange(min = 0, max = 2)
    public double soundVolume = 1.0;

    @Configurable
    @Configurable.Comment("Whether to show robots' names above them.")
    public boolean robotLabels = true;

    @Configurable
    @Configurable.Comment("Whether to not show your special thinger (if you have one you know it).")
    public boolean hideOwnPet = false;

    @Configurable
    @Configurable.Comment({
            "Whether recipe viewers (JEI, REI, EMI) show only one facade (stone's) instead of one per block. The",
            "facades creative tab still has them all. Takes effect when the recipe viewer reloads, e.g. on rejoining."
    })
    public boolean condenseFacades = false;

    @Configurable
    @Configurable.Comment({
            "Where the Data Pad's bug reports are sent: the bug report relay, which opens them as issues on the mod's",
            "GitHub. Modpacks may point it at their own relay, which gets the report as JSON (see ReportSender).",
            "Empty: reports can be written and previewed but not sent."
    })
    // TODO Once the bug report relay (~/git/mod-utils/bug-report-relay) is deployed:
    // - Set this default to
    // "https://bug-report-relay.<subdomain>.workers.dev/v1/projects/open_computers_rebooted/reports"
    // so players don't have to configure anything.
    // - Check the "open_computers_rebooted" entry in the relay's src/projects.json names the real GitHub repo, and
    // that its minecraftAuth still matches DataPadText.REPORT_EXPLAIN (which tells players their account is
    // checked with Mojang).
    // - Send a test report from a client signed in with a real Minecraft account: the issue opens with the right
    // labels, the Data Pad shows "View issue", and the issue says the account was verified.
    public String bugReportUrl = "";

    @Configurable
    @Configurable.Comment("The Discord invite the Data Pad's bug report app links to. Empty: no link.")
    public String discordInvite = "https://discord.gg/bRBsXf74Rx";

    /** {@link #bugReportUrl}, or empty if unset (the config library saves an empty string as "{}"). */
    public String bugReportUrl() {
        return unset(bugReportUrl);
    }

    /** {@link #discordInvite}, or empty if unset. */
    public String discordInvite() {
        return unset(discordInvite);
    }

    private static String unset(String value) {
        return value == null || value.isBlank() || value.strip().equals("{}") ? "" : value.strip();
    }
}
