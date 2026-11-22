package io.pengudev.opencomputers.integration.jei;

import io.pengudev.opencomputers.integration.IntegrationLocalization;

import lombok.Getter;

import java.util.Locale;

public enum JeiLocalization implements IntegrationLocalization {
    ;

    @Getter
    private final String englishText;

    JeiLocalization(String englishText) {
        this.englishText = englishText;
    }

    @Override
    public String getTranslationKey() {
        return "oc.jei." + name().toLowerCase(Locale.ROOT);
    }
}
