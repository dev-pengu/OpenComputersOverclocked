package io.pengudev.opencomputers.integration.emi;

import io.pengudev.opencomputers.integration.IntegrationLocalization;

import lombok.Getter;

import java.util.Locale;

public enum EmiLocalization implements IntegrationLocalization {

    ;

    @Getter
    private final String englishText;

    EmiLocalization(String englishText) {
        this.englishText = englishText;
    }

    @Override
    public String getTranslationKey() {
        return "oc.emi." + name().toLowerCase(Locale.ROOT);
    }
}
