package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_robot",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/robot")
public class RobotConfig {

    @Configurable
    @Configurable.Comment("Whether robots may 'activate' blocks in the world, e.g. use doors, levers and buttons.")
    public boolean allowActivateBlocks = true;

    @Configurable
    @Configurable.Comment("Whether robots may use items for a specified duration, e.g. eat food or draw bows.")
    public boolean allowUseItemsWithDuration = true;

    @Configurable
    @Configurable.Comment("Whether robots may damage players when swinging at them.")
    public boolean canAttackPlayers = false;

    @Configurable
    @Configurable.Comment("Whether robots break cobwebs with any tool, or even without one.")
    public boolean notAfraidOfSpiders = true;

    @Configurable
    @Configurable.Comment({
            "How far robots reach when swinging, from the block in front of them: the default only reaches into the",
            "block in front of them."
    })
    @Configurable.DecimalRange(min = 0, max = 5)
    public double swingRange = 0.49;

    @Configurable
    @Configurable.Comment("How far robots reach when using items or placing blocks, from the block in front of them.")
    @Configurable.DecimalRange(min = 0, max = 5)
    public double useAndPlaceRange = 0.65;

    @Configurable
    @Configurable.Comment({
            "The rate at which items used as tools by robots take damage, in [0, 1]: 1 like for players, 0 never."
    })
    @Configurable.DecimalRange(min = 0, max = 1)
    public double itemDamageRate = 0.1;

    @Configurable
    @Configurable.Comment({
            "The name robots use as players, e.g. in chat and for permissions. $player$ is the name of the player",
            "who placed the robot, $random$ a random number."
    })
    public String nameFormat = "$player$.robot";

    @Configurable
    @Configurable.Comment({
            "The UUID robots use as players. $player$ is the UUID of the player who placed the robot, $random$ a",
            "random UUID."
    })
    public String uuidFormat = "$player$";

    @Configurable
    @Configurable.Comment("The time in seconds a robot takes to turn.")
    @Configurable.DecimalRange(min = 0.05, max = 10)
    public double turnDelay = 0.4;

    @Configurable
    @Configurable.Comment("The time in seconds a robot takes to move.")
    @Configurable.DecimalRange(min = 0.05, max = 10)
    public double moveDelay = 0.4;

    @Configurable
    @Configurable.Comment("The time in seconds to pause after a robot swung its tool at something, unless it broke a block.")
    @Configurable.DecimalRange(min = 0, max = 10)
    public double swingDelay = 0.4;

    @Configurable
    @Configurable.Comment("The time in seconds to pause after a robot used something.")
    @Configurable.DecimalRange(min = 0, max = 10)
    public double useDelay = 0.4;

    @Configurable
    @Configurable.Comment("The time in seconds to pause after a robot placed a block.")
    @Configurable.DecimalRange(min = 0, max = 10)
    public double placeDelay = 0.4;

    @Configurable
    @Configurable.Comment("The time in seconds to pause after a robot dropped an item.")
    @Configurable.DecimalRange(min = 0, max = 10)
    public double dropDelay = 0.5;

    @Configurable
    @Configurable.Comment("The time in seconds to pause after a robot picked up an item.")
    @Configurable.DecimalRange(min = 0, max = 10)
    public double suckDelay = 0.5;

    @Configurable
    @Configurable.Comment({
            "How long robots take to break blocks, relative to players with the same tool: 1 like players, 0 instantly."
    })
    @Configurable.DecimalRange(min = 0, max = 10)
    public double harvestRatio = 1;

    /** The original subtracts a tick-ish from delays, since the call itself takes a moment. */
    public static double delay(double seconds) {
        return Math.max(0, seconds - 0.06);
    }

    @Configurable
    @Configurable.Comment({
            "How high robots can fly without a hover upgrade: positions up to this many blocks above a block are",
            "valid, as are those next to a solid block side, and moving down. -1 for no limit."
    })
    @Configurable.Range(min = -1, max = 1024)
    public int limitFlightHeight = 8;

    @Configurable
    @Configurable.Comment("How high robots can fly with a tier 1 hover upgrade.")
    @Configurable.Range(min = 0, max = 1024)
    public int hoverFlightHeight0 = 64;

    @Configurable
    @Configurable.Comment("How high robots can fly with a tier 2 hover upgrade.")
    @Configurable.Range(min = 0, max = 1024)
    public int hoverFlightHeight1 = 256;

    @Configurable
    @Configurable.Comment("How far away villagers can be for robots with a trading upgrade to trade with them.")
    @Configurable.DecimalRange(min = 0, max = 64)
    public double tradingRange = 8;

    @Configurable
    @Configurable.Comment({
            "Experience upgrades. The experience needed for a level is: baseValue + (level * constantGrowth) ^",
            "exponentialGrowth"
    })
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double xpBaseValue = 50;

    @Configurable
    @Configurable.DecimalRange(min = 1, max = 100000)
    public double xpConstantGrowth = 8;

    @Configurable
    @Configurable.DecimalRange(min = 1, max = 10)
    public double xpExponentialGrowth = 2;

    @Configurable
    @Configurable.Comment("The experience gained by actions: breaking or placing blocks, killing with the tool.")
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double xpActionXp = 0.05;

    @Configurable
    @Configurable.Comment("The experience gained per point of exhaustion, e.g. from breaking blocks or moving.")
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double xpExhaustionXpRate = 1.0;

    @Configurable
    @Configurable.Comment("The experience gained per experience point the broken block (e.g. an ore) drops.")
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double xpOreXpRate = 4.0;

    @Configurable
    @Configurable.Comment("The energy buffer an experience upgrade adds per level.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double xpBufferPerLevel = 5000;

    @Configurable
    @Configurable.Comment("How much less tools wear per level: the damage rate is multiplied by 1 - level * this.")
    @Configurable.DecimalRange(min = 0, max = 1)
    public double xpToolEfficiencyPerLevel = 0.01;

    @Configurable
    @Configurable.Comment("How much faster blocks are broken per level: the time is multiplied by 1 - level * this.")
    @Configurable.DecimalRange(min = 0, max = 1)
    public double xpHarvestSpeedBoostPerLevel = 0.02;

    /** How high robots fly with a hover upgrade of the tier. */
    public int hoverFlightHeight(int tier) {
        return tier <= 0 ? hoverFlightHeight0 : hoverFlightHeight1;
    }
}
