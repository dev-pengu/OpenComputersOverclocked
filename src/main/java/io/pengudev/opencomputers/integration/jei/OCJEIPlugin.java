package io.pengudev.opencomputers.integration.jei;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.resources.ResourceLocation;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
@JeiPlugin
public class OCJEIPlugin implements IModPlugin {

    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return Constants.resource("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (Constants.Integrations.isModLoaded(Constants.Integrations.REI) ||
                Constants.Integrations.isModLoaded(Constants.Integrations.EMI))
            return;
        OpenComputers.log().info("JEI compat: category registration");
        IJeiHelpers jeiHelpers = registration.getJeiHelpers();
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (Constants.Integrations.isModLoaded(Constants.Integrations.REI) ||
                Constants.Integrations.isModLoaded(Constants.Integrations.EMI))
            return;
        OpenComputers.log().info("JEI compat: catalyst registration");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Constants.Integrations.isModLoaded(Constants.Integrations.REI) ||
                Constants.Integrations.isModLoaded(Constants.Integrations.EMI))
            return;
        OpenComputers.log().info("JEI compat: recipe registration");
    }
}
