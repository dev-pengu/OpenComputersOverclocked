package io.pengudev.opencomputers.integration;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public interface IntegrationLocalization {

    String getEnglishText();

    String getTranslationKey();

    default MutableComponent text() {
        return Component.translatable(getTranslationKey());
    }

    default MutableComponent text(Object... args) {
        return Component.translatable(getTranslationKey(), args);
    }

    default MutableComponent append(String text) {
        return text().copy().append(text);
    }

    default MutableComponent append(Component text) {
        return text().copy().append(text);
    }
}
