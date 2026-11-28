package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.api.manual.ManualLocationProvider;
import io.pengudev.opencomputers.api.module.ManualAPI;
import io.pengudev.opencomputers.common.recipe.RecipeSet;
import io.pengudev.opencomputers.common.registry.OCManuals;
import io.pengudev.opencomputers.integration.patchouli.PatchouliIntegration;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The manual API: opens Patchouli books, through {@link PatchouliIntegration} so nothing touches Patchouli when it
 * isn't installed, and finds the location for items and blocks, from addons' providers and then the mod's manual.
 */
public final class ManualAPIImpl implements ManualAPI {

    public static final ManualAPIImpl INSTANCE = new ManualAPIImpl();

    private final List<ManualLocationProvider> providers = new CopyOnWriteArrayList<>();

    private ManualAPIImpl() {}

    @Override
    public ResourceLocation book() {
        return OCManuals.MANUAL.id();
    }

    @Override
    public boolean isAvailable() {
        return Constants.Integrations.isModLoaded(Constants.Integrations.PATCHOULI);
    }

    @Override
    public void open(Player player) {
        if (!isAvailable()) {
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            PatchouliIntegration.open(serverPlayer, book());
        } else if (player.level().isClientSide()) {
            PatchouliIntegration.openClient(book());
        }
    }

    @Override
    public void open(Player player, ManualLocation location) {
        if (!isAvailable()) {
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            PatchouliIntegration.open(serverPlayer, location);
        } else if (player.level().isClientSide()) {
            PatchouliIntegration.openClient(location);
        }
    }

    @Override
    public boolean openFor(Player player, ItemStack stack) {
        return openIfFound(player, locate(stack));
    }

    @Override
    public boolean openFor(Player player, Level level, BlockPos pos) {
        return openIfFound(player, locate(level, pos));
    }

    private boolean openIfFound(Player player, Optional<ManualLocation> location) {
        location.ifPresent(found -> open(player, found));
        return location.isPresent();
    }

    @Override
    public Optional<ManualLocation> locate(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return fromProviders(provider -> provider.locate(stack))
                .or(() -> OCManuals.MANUAL.get().locate(stack.getItem()));
    }

    @Override
    public Optional<ManualLocation> locate(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return Optional.empty();
        }
        return fromProviders(provider -> provider.locate(level, pos))
                .or(() -> locate(state.getBlock().getCloneItemStack(level, pos, state)));
    }

    private Optional<ManualLocation> fromProviders(Function<ManualLocationProvider, Optional<ManualLocation>> query) {
        for (ManualLocationProvider provider : providers) {
            Optional<ManualLocation> location = query.apply(provider);
            if (location != null && location.isPresent()) {
                return location;
            }
        }
        return Optional.empty();
    }

    /**
     * The recipe set the manual shows pages for: the server's, on clients (see {@code RecipeSetPacket}). Not part of
     * the API: only Open Computers' manual depends on it.
     */
    public void setRecipeSet(RecipeSet set) {
        if (isAvailable()) {
            PatchouliIntegration.setRecipeFlags(set);
        }
    }

    @Override
    public void addLocationProvider(ManualLocationProvider provider) {
        providers.add(provider);
    }

    @Override
    public void addContent(Consumer<ManualContentBuilder> content) {
        OCManuals.MANUAL.addContent(content);
    }
}
