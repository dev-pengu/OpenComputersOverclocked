package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.PowerAcceptorBlockEntity;
import io.pengudev.opencomputers.common.item.ItemTooltips;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/** The power acceptor, see {@link PowerAcceptorBlockEntity}. Its tooltip shows the conversion rate. */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PowerAcceptorBlock extends BaseEntityBlock implements NetworkBlock {

    public static final String RATE = "tooltip." + Constants.MOD_ID + ".power_acceptor.rate";

    public PowerAcceptorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PowerAcceptorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OCBlockEntities.POWER_ACCEPTOR.get(),
                (l, pos, s, blockEntity) -> blockEntity.serverTick());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip,
                                TooltipFlag flag) {
        double ratio = ConfigModules.get(PowerConfig.class).rfPerEnergy;
        DecimalFormat format = new DecimalFormat("#.#");
        String rf = ratio >= 1 ? format.format(ratio) : "1";
        String oc = ratio >= 1 ? "1" : format.format(1 / ratio);
        tooltip.add(ItemTooltips.line(RATE, rf, oc));
    }
}
