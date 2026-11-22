package io.pengudev.opencomputers.client.input;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import static org.junit.jupiter.api.Assertions.*;

class KeyCodesTest {

    @Test
    void mapsToLwjgl2Codes() {
        // Values from OpenOS's keyboard.keys.
        assertEquals(0x1E, KeyCodes.toLwjgl(GLFW.GLFW_KEY_A));
        assertEquals(0x1C, KeyCodes.toLwjgl(GLFW.GLFW_KEY_ENTER));
        assertEquals(0x0E, KeyCodes.toLwjgl(GLFW.GLFW_KEY_BACKSPACE));
        assertEquals(0xC8, KeyCodes.toLwjgl(GLFW.GLFW_KEY_UP));
        assertEquals(0x1D, KeyCodes.toLwjgl(GLFW.GLFW_KEY_LEFT_CONTROL));
        assertEquals(0x44, KeyCodes.toLwjgl(GLFW.GLFW_KEY_F10));
        assertEquals(0, KeyCodes.toLwjgl(GLFW.GLFW_KEY_UNKNOWN));
    }

    @Test
    void charactersComeSeparatelyForTypingKeys() {
        assertTrue(KeyCodes.typesCharacter(GLFW.GLFW_KEY_A));
        assertTrue(KeyCodes.typesCharacter(GLFW.GLFW_KEY_SPACE));
        assertFalse(KeyCodes.typesCharacter(GLFW.GLFW_KEY_ENTER));
        assertEquals('\r', KeyCodes.controlCharacter(GLFW.GLFW_KEY_ENTER));
        assertEquals('\b', KeyCodes.controlCharacter(GLFW.GLFW_KEY_BACKSPACE));
    }
}
