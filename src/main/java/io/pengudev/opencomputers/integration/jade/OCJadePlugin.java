package io.pengudev.opencomputers.integration.jade;

import io.pengudev.opencomputers.integration.probe.BlockProbe;
import io.pengudev.opencomputers.integration.probe.BlockProbe.Kind;
import io.pengudev.opencomputers.integration.probe.BlockProbe.Line;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.IElementHelper;

import java.util.List;

/**
 * Jade integration, see {@link BlockProbe}. The server sends the lines; the client shows them, leaving out the
 * kinds turned off in Jade's settings (address, energy, component name).
 */
@WailaPlugin
public class OCJadePlugin implements IWailaPlugin {

    private static final ResourceLocation BLOCK_INFO = JadeConfig.BLOCK_INFO;
    private static final ResourceLocation ADDRESS = JadeConfig.ADDRESS;
    private static final ResourceLocation ENERGY = JadeConfig.ENERGY;
    private static final ResourceLocation COMPONENT_NAME = JadeConfig.COMPONENT_NAME;

    private static final String TAG_LINES = "oc:probe";

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(ServerProvider.INSTANCE, BlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.addConfig(ADDRESS, true);
        registration.addConfig(ENERGY, true);
        registration.addConfig(COMPONENT_NAME, true);
        registration.registerBlockComponent(ClientProvider.INSTANCE, Block.class);
    }

    private enum ServerProvider implements IServerDataProvider<BlockAccessor> {

        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return BLOCK_INFO;
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            List<Line> lines = BlockProbe.lines(accessor.getLevel(), accessor.getPosition(), accessor.getSide(),
                    accessor.getHitResult().getLocation());
            if (!lines.isEmpty()) {
                data.put(TAG_LINES, BlockProbe.save(lines));
            }
        }
    }

    private enum ClientProvider implements IBlockComponentProvider {

        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return BLOCK_INFO;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (!data.contains(TAG_LINES, Tag.TAG_LIST)) {
                return;
            }
            IElementHelper elements = IElementHelper.get();
            for (Line line : BlockProbe.load(data.getList(TAG_LINES, Tag.TAG_COMPOUND))) {
                if (!shown(line.kind(), config)) {
                    continue;
                }
                if (line.isProgress()) {
                    tooltip.add(elements.progress(line.progress(), line.text(), elements.progressStyle(),
                            BoxStyle.DEFAULT, true));
                } else {
                    tooltip.add(line.text());
                }
            }
        }

        private static boolean shown(Kind kind, IPluginConfig config) {
            return switch (kind) {
                case ADDRESS -> config.get(ADDRESS);
                case ENERGY -> config.get(ENERGY);
                case COMPONENT_NAME -> config.get(COMPONENT_NAME);
                case INFO -> true;
            };
        }
    }
}
