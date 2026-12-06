package io.pengudev.opencomputers.integration.tconstruct;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.event.RobotToolDurabilityEvent;
import io.pengudev.opencomputers.api.event.RobotUsedToolEvent;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;
import io.pengudev.opencomputers.integration.vanilla.ModVanilla;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.tools.TinkerToolParts;
import slimeknights.tconstruct.tools.TinkerTools;

import java.util.List;
import java.util.Map;

/** Tinkers' tools in robots and item tables, against the real mod. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TinkersConstructGameTests {

    private static final MaterialVariantId IRON = MaterialVariantId.parse("tconstruct:iron");

    private TinkersConstructGameTests() {}

    private static ItemStack ironPickaxe() {
        return ToolBuildHandler.createSingleMaterial(TinkerTools.pickaxe.get(), MaterialVariant.of(IRON));
    }

    @GameTest(template = "empty")
    public static void converter(GameTestHelper helper) {
        Map<?, ?> table = (Map<?, ?>) new ConverterTool().convert(ironPickaxe()).get("tconstruct");
        helper.assertTrue(Boolean.FALSE.equals(table.get("broken")), "broken " + table.get("broken"));
        int max = ((Number) table.get("maxDurability")).intValue();
        helper.assertTrue(max > 0 && ((Number) table.get("durability")).intValue() == max,
                "durability " + table.get("durability") + "/" + max);
        helper.assertTrue(table.get("materials") instanceof List<?> materials && !materials.isEmpty() &&
                materials.stream().allMatch(IRON.toString()::equals), "materials " + table.get("materials"));
        helper.assertTrue(table.get("modifiers") instanceof Map<?, ?> modifiers && !modifiers.isEmpty(),
                "modifiers " + table.get("modifiers"));
        helper.assertTrue(table.get("freeSlots") instanceof Map<?, ?> slots &&
                ((Number) slots.get("upgrades")).intValue() > 0, "slots " + table.get("freeSlots"));
        Map<?, ?> stats = (Map<?, ?>) table.get("stats");
        helper.assertTrue(stats.get("tconstruct:mining_speed") instanceof Number &&
                stats.get("tconstruct:harvest_tier") instanceof String, "stats " + stats);

        ItemStack head = TinkerToolParts.pickHead.get().withMaterial(IRON);
        Map<?, ?> part = (Map<?, ?>) new ConverterTool().convert(head).get("tconstruct");
        helper.assertTrue(IRON.toString().equals(part.get("material")), "part " + part);
        helper.assertTrue(new ConverterTool().convert(new ItemStack(Items.STICK)) == null,
                "stick");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void damageRateMultiplier(GameTestHelper helper) {
        // Config modules are shared live instances: read the multiplier rather than set it.
        double multiplier = ConfigModules.get(IntegrationConfig.class).tinkersDamageRateMultiplier;
        ItemStack pickaxe = ironPickaxe();
        var tinkers = new RobotUsedToolEvent.ComputeDamageRate(null, pickaxe, pickaxe.copy(), 0.5);
        ModTinkersConstruct.onComputeDamageRate(tinkers);
        helper.assertTrue(Math.abs(tinkers.getDamageRate() - 0.5 * multiplier) < 1e-9,
                "rate " + tinkers.getDamageRate() + " with multiplier " + multiplier);
        ItemStack iron = new ItemStack(Items.IRON_PICKAXE);
        var other = new RobotUsedToolEvent.ComputeDamageRate(null, iron, iron.copy(), 0.5);
        ModTinkersConstruct.onComputeDamageRate(other);
        helper.assertTrue(other.getDamageRate() == 0.5, "other tool's rate " + other.getDamageRate());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void robotWearAndBreaking(GameTestHelper helper) {
        ItemStack before = ironPickaxe();
        ItemStack after = before.copy();
        after.setDamageValue(10);
        ModVanilla.onApplyDamageRate(new RobotUsedToolEvent.ApplyDamageRate(null, before, after, 0.1));
        helper.assertTrue(after.getDamageValue() == 1, "damage " + after.getDamageValue());

        // Broken by the use, then mended by the damage rate.
        int max = before.getMaxDamage();
        before.setDamageValue(max - 1);
        after = before.copy();
        after.setDamageValue(max);
        helper.assertTrue(ToolDamageUtil.isBroken(after), "not broken");
        var event = new RobotToolDurabilityEvent(null, after,
                (after.getMaxDamage() - after.getDamageValue()) / (double) after.getMaxDamage());
        helper.assertTrue(event.getDurability() > 0, "Tinkers reports no extra max damage any more");
        ModTinkersConstruct.onToolDurability(event);
        helper.assertTrue(event.getDurability() == 0, "durability " + event.getDurability());

        ModVanilla.onApplyDamageRate(new RobotUsedToolEvent.ApplyDamageRate(null, before, after, 0));
        helper.assertTrue(!ToolDamageUtil.isBroken(after) && after.getDamageValue() == max - 1,
                "mended " + after.getDamageValue());
        helper.succeed();
    }
}
