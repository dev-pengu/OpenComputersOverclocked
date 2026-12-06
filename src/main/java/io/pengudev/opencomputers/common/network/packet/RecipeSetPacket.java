package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.client.ClientPacketHandler;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.recipe.RecipeSet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/**
 * Tells a client which recipe set the server uses, when it joins and after {@code /reload}, so the manual shows the
 * pages for it.
 */
public record RecipeSetPacket(RecipeSet set) implements NetworkService.NetPacket {

    public static RecipeSetPacket decode(FriendlyByteBuf buffer) {
        return new RecipeSetPacket(buffer.readEnum(RecipeSet.class));
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeEnum(set);
    }

    @Override
    public void execute(NetworkEvent.Context context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onRecipeSet(this));
    }
}
