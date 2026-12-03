package io.pengudev.opencomputers.integration.bloodmagic;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import wayoftime.bloodmagic.altar.IBloodAltar;
import wayoftime.bloodmagic.common.block.BloodMagicBlocks;
import wayoftime.bloodmagic.common.item.BloodMagicItems;
import wayoftime.bloodmagic.common.tile.TileMasterRitualStone;
import wayoftime.bloodmagic.core.data.Binding;
import wayoftime.bloodmagic.util.helper.BindableHelper;
import wayoftime.bloodmagic.util.helper.NetworkHelper;

import java.util.Map;
import java.util.UUID;

/** The Blood Magic drivers and converter against the real mod, mainly to catch API changes. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BloodMagicGameTests {

    private BloodMagicGameTests() {}

    private static ArgumentsImpl args() {
        return new ArgumentsImpl(new Object[0]);
    }

    private static BlockPos place(GameTestHelper helper, net.minecraft.world.level.block.Block block) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, block);
        BlockPos pos = helper.absolutePos(relative);
        helper.assertTrue(DriverRegistry.INSTANCE.driverFor(helper.getLevel(), pos, Direction.UP) != null,
                "no driver for " + block);
        return pos;
    }

    @GameTest(template = "empty")
    public static void bloodAltar(GameTestHelper helper) {
        BlockPos pos = place(helper, BloodMagicBlocks.BLOOD_ALTAR.get());
        helper.assertTrue(new DriverBloodAltar().worksWith(helper.getLevel(), pos, Direction.UP), "altar driver");
        IBloodAltar altar = (IBloodAltar) helper.getLevel().getBlockEntity(pos);
        altar.fillMainTank(1000);
        var env = new DriverBloodAltar.Environment(altar);
        helper.assertTrue(((Number) env.getTier(null, args())[0]).intValue() == 1, "tier");
        helper.assertTrue(((Number) env.getCapacity(null, args())[0]).intValue() > 0, "capacity");
        helper.assertTrue(((Number) env.getCurrentBlood(null, args())[0]).intValue() == 1000, "blood");
        helper.assertTrue(Boolean.FALSE.equals(env.isActive(null, args())[0]), "active");
        helper.assertTrue(((Number) env.getSacrificeMultiplier(null, args())[0]).floatValue() ==
                altar.getSacrificeMultiplier(), "sacrifice multiplier");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void masterRitualStone(GameTestHelper helper) {
        BlockPos pos = place(helper, BloodMagicBlocks.MASTER_RITUAL_STONE.get());
        helper.assertTrue(new DriverMasterRitualStone().worksWith(helper.getLevel(), pos, Direction.UP),
                "ritual stone driver");
        TileMasterRitualStone stone = (TileMasterRitualStone) helper.getLevel().getBlockEntity(pos);
        var env = new DriverMasterRitualStone.Environment(stone);
        helper.assertTrue(env.getOwner(null, args())[0] == null, "no owner");
        helper.assertTrue(env.getCurrentRitual(null, args())[0] == null, "no ritual");
        helper.assertTrue(Boolean.FALSE.equals(env.isActive(null, args())[0]), "active");

        UUID owner = UUID.randomUUID();
        stone.setOwner(owner);
        helper.assertTrue(owner.toString().equals(env.getOwner(null, args())[1]), "owner uuid");
        NetworkHelper.getSoulNetwork(owner).setCurrentEssence(123);
        helper.assertTrue(((Number) env.getOwnerEssence(null, args())[0]).intValue() == 123, "owner essence");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bloodOrbs(GameTestHelper helper) {
        ItemStack orb = BloodMagicItems.APPRENTICE_BLOOD_ORB.get().getDefaultInstance();
        Map<Object, Object> unbound = new ConverterBloodOrb().convert(orb);
        helper.assertTrue(unbound != null && Integer.valueOf(2).equals(unbound.get("orbTier")) &&
                Integer.valueOf(25000).equals(unbound.get("maxEssence")) && !unbound.containsKey("ownerName"),
                "unbound " + unbound);

        UUID owner = UUID.randomUUID();
        BindableHelper.applyBinding(orb, new Binding(owner, "someone"));
        NetworkHelper.getSoulNetwork(owner).setCurrentEssence(4000).setOrbTier(1);
        Map<Object, Object> bound = new ConverterBloodOrb().convert(orb);
        helper.assertTrue(bound != null && "someone".equals(bound.get("ownerName")) &&
                Integer.valueOf(4000).equals(bound.get("networkEssence")) &&
                Integer.valueOf(1).equals(bound.get("networkOrbTier")) &&
                Integer.valueOf(5000).equals(bound.get("maxNetworkEssence")), "bound " + bound);
        helper.assertTrue(new ConverterBloodOrb().convert(Blocks.STONE.asItem().getDefaultInstance()) == null,
                "stone");
        helper.succeed();
    }
}
