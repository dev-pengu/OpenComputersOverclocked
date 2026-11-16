package io.pengudev.opencomputers.integration.emi;

import io.pengudev.opencomputers.Constants;

import net.minecraft.network.chat.Component;

import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;

public class OCRecipeCategory extends EmiRecipeCategory {

    private final Component name;

    public OCRecipeCategory(String id, EmiRenderable icon, EmiLocalization name) {
        super(Constants.resource(id), icon);
        this.name = name.text();
    }

    @Override
    public Component getName() {
        return name;
    }
}
