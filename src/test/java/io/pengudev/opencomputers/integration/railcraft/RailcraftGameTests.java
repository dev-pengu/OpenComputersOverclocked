package io.pengudev.opencomputers.integration.railcraft;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import mods.railcraft.world.level.block.entity.SteamTurbineBlockEntity;
import mods.railcraft.world.level.block.entity.steamboiler.SteamBoilerBlockEntity;
import mods.railcraft.world.level.block.entity.worldspike.WorldSpikeBlockEntity;

/** The Railcraft Reborn drivers and crowbar against the real mod, mainly to catch API changes. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RailcraftGameTests {

    private RailcraftGameTests() {}

    private static ArgumentsImpl args() {
        return new ArgumentsImpl(new Object[0]);
    }

    private static Block block(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("railcraft", id));
    }

    @GameTest(template = "empty")
    public static void steamBoiler(GameTestHelper helper) {
        BlockPos firebox = new BlockPos(1, 1, 1);
        helper.setBlock(firebox, block("solid_fueled_firebox"));
        var unformed = new DriverSteamBoiler.Environment(
                (SteamBoilerBlockEntity) helper.getBlockEntity(firebox));
        helper.assertTrue(Boolean.FALSE.equals(unformed.isFormed(null, args())[0]), "formed alone");
        helper.assertTrue(unformed.getTemperature(null, args())[0] == null, "temperature while not formed");
        helper.setBlock(firebox.above(), block("low_pressure_steam_boiler_tank"));

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(
                        ((SteamBoilerBlockEntity) helper.getBlockEntity(firebox.above())).isFormed(), "not formed"))
                .thenExecute(() -> {
                    // From the tank, not the firebox: any of the boiler's blocks works.
                    var env = new DriverSteamBoiler.Environment(
                            (SteamBoilerBlockEntity) helper.getBlockEntity(firebox.above()));
                    helper.assertTrue(((Number) env.getTemperature(null, args())[0]).floatValue() >= 0,
                            "temperature");
                    helper.assertTrue(((Number) env.getMaxHeat(null, args())[0]).floatValue() == 500,
                            "max heat " + env.getMaxHeat(null, args())[0]);
                    helper.assertTrue(Boolean.FALSE.equals(env.isBurning(null, args())[0]), "burning");
                    helper.assertTrue(Boolean.FALSE.equals(env.hasFuel(null, args())[0]), "fuel");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void steamTurbine(GameTestHelper helper) {
        for (int x = 0; x < 3; x++) {
            for (int y = 1; y < 3; y++) {
                for (int z = 0; z < 2; z++) {
                    helper.setBlock(new BlockPos(x, y, z), block("steam_turbine"));
                }
            }
        }
        BlockPos corner = new BlockPos(0, 1, 0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(
                        ((SteamTurbineBlockEntity) helper.getBlockEntity(corner)).isFormed(), "not formed"))
                .thenExecute(() -> {
                    var env = new DriverSteamTurbine.Environment(
                            (SteamTurbineBlockEntity) helper.getBlockEntity(corner));
                    helper.assertTrue(((Number) env.getTurbineOutput(null, args())[0]).floatValue() == 0, "output");
                    helper.assertTrue(Integer.valueOf(0).equals(env.getTurbineRotorStatus(null, args())[0]),
                            "rotor");
                    helper.assertTrue(Boolean.TRUE.equals(env.needsMaintenance(null, args())[0]), "maintenance");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void worldSpike(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, block("personal_world_spike"));
        var env = new DriverWorldSpike.Environment((WorldSpikeBlockEntity) helper.getBlockEntity(pos));
        helper.assertTrue("personal".equals(env.getType(null, args())[0]), "type");
        helper.assertTrue(env.getOwner(null, args())[0] == null, "owner");
        helper.setBlock(pos, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crowbarIsAWrench(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, OCBlocks.CASE_0.get());
        BlockPos pos = helper.absolutePos(relative);
        Direction facing = helper.getLevel().getBlockState(pos).getValue(BlockStateProperties.HORIZONTAL_FACING);

        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        ItemStack crowbar = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("railcraft",
                "iron_crowbar")));
        player.setItemInHand(InteractionHand.MAIN_HAND, crowbar);
        helper.assertTrue(Wrenches.isWrench(crowbar), "crowbar is not a wrench");

        // The crowbar's own rotation is skipped on our blocks; the case rotates itself, as with any wrench.
        PlayerInteractEvent.RightClickBlock event = ForgeHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND,
                pos, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertTrue(event.getUseItem() == Event.Result.DENY, "crowbar's own use not denied");
        helper.getLevel().getBlockState(pos).use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertTrue(helper.getLevel().getBlockState(pos).getValue(BlockStateProperties.HORIZONTAL_FACING) !=
                facing, "case not rotated");
        helper.assertTrue(crowbar.getDamageValue() == 1, "damage " + crowbar.getDamageValue());
        helper.succeed();
    }
}
