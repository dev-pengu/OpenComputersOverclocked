package io.pengudev.opencomputers.client.input;

import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * Translates GLFW key codes to the LWJGL 2 key codes OpenComputers programs expect (OpenOS's {@code keyboard.keys}
 * uses them).
 */
public final class KeyCodes {

    private static final Map<Integer, Integer> CODES = new HashMap<>();

    static {
        map(GLFW.GLFW_KEY_ESCAPE, 0x01);
        map(GLFW.GLFW_KEY_1, 0x02);
        map(GLFW.GLFW_KEY_2, 0x03);
        map(GLFW.GLFW_KEY_3, 0x04);
        map(GLFW.GLFW_KEY_4, 0x05);
        map(GLFW.GLFW_KEY_5, 0x06);
        map(GLFW.GLFW_KEY_6, 0x07);
        map(GLFW.GLFW_KEY_7, 0x08);
        map(GLFW.GLFW_KEY_8, 0x09);
        map(GLFW.GLFW_KEY_9, 0x0A);
        map(GLFW.GLFW_KEY_0, 0x0B);
        map(GLFW.GLFW_KEY_MINUS, 0x0C);
        map(GLFW.GLFW_KEY_EQUAL, 0x0D);
        map(GLFW.GLFW_KEY_BACKSPACE, 0x0E);
        map(GLFW.GLFW_KEY_TAB, 0x0F);
        map(GLFW.GLFW_KEY_Q, 0x10);
        map(GLFW.GLFW_KEY_W, 0x11);
        map(GLFW.GLFW_KEY_E, 0x12);
        map(GLFW.GLFW_KEY_R, 0x13);
        map(GLFW.GLFW_KEY_T, 0x14);
        map(GLFW.GLFW_KEY_Y, 0x15);
        map(GLFW.GLFW_KEY_U, 0x16);
        map(GLFW.GLFW_KEY_I, 0x17);
        map(GLFW.GLFW_KEY_O, 0x18);
        map(GLFW.GLFW_KEY_P, 0x19);
        map(GLFW.GLFW_KEY_LEFT_BRACKET, 0x1A);
        map(GLFW.GLFW_KEY_RIGHT_BRACKET, 0x1B);
        map(GLFW.GLFW_KEY_ENTER, 0x1C);
        map(GLFW.GLFW_KEY_LEFT_CONTROL, 0x1D);
        map(GLFW.GLFW_KEY_A, 0x1E);
        map(GLFW.GLFW_KEY_S, 0x1F);
        map(GLFW.GLFW_KEY_D, 0x20);
        map(GLFW.GLFW_KEY_F, 0x21);
        map(GLFW.GLFW_KEY_G, 0x22);
        map(GLFW.GLFW_KEY_H, 0x23);
        map(GLFW.GLFW_KEY_J, 0x24);
        map(GLFW.GLFW_KEY_K, 0x25);
        map(GLFW.GLFW_KEY_L, 0x26);
        map(GLFW.GLFW_KEY_SEMICOLON, 0x27);
        map(GLFW.GLFW_KEY_APOSTROPHE, 0x28);
        map(GLFW.GLFW_KEY_GRAVE_ACCENT, 0x29);
        map(GLFW.GLFW_KEY_LEFT_SHIFT, 0x2A);
        map(GLFW.GLFW_KEY_BACKSLASH, 0x2B);
        map(GLFW.GLFW_KEY_Z, 0x2C);
        map(GLFW.GLFW_KEY_X, 0x2D);
        map(GLFW.GLFW_KEY_C, 0x2E);
        map(GLFW.GLFW_KEY_V, 0x2F);
        map(GLFW.GLFW_KEY_B, 0x30);
        map(GLFW.GLFW_KEY_N, 0x31);
        map(GLFW.GLFW_KEY_M, 0x32);
        map(GLFW.GLFW_KEY_COMMA, 0x33);
        map(GLFW.GLFW_KEY_PERIOD, 0x34);
        map(GLFW.GLFW_KEY_SLASH, 0x35);
        map(GLFW.GLFW_KEY_RIGHT_SHIFT, 0x36);
        map(GLFW.GLFW_KEY_KP_MULTIPLY, 0x37);
        map(GLFW.GLFW_KEY_LEFT_ALT, 0x38);
        map(GLFW.GLFW_KEY_SPACE, 0x39);
        map(GLFW.GLFW_KEY_CAPS_LOCK, 0x3A);
        for (int i = 0; i < 10; i++) {
            map(GLFW.GLFW_KEY_F1 + i, 0x3B + i);
        }
        map(GLFW.GLFW_KEY_NUM_LOCK, 0x45);
        map(GLFW.GLFW_KEY_SCROLL_LOCK, 0x46);
        map(GLFW.GLFW_KEY_KP_7, 0x47);
        map(GLFW.GLFW_KEY_KP_8, 0x48);
        map(GLFW.GLFW_KEY_KP_9, 0x49);
        map(GLFW.GLFW_KEY_KP_SUBTRACT, 0x4A);
        map(GLFW.GLFW_KEY_KP_4, 0x4B);
        map(GLFW.GLFW_KEY_KP_5, 0x4C);
        map(GLFW.GLFW_KEY_KP_6, 0x4D);
        map(GLFW.GLFW_KEY_KP_ADD, 0x4E);
        map(GLFW.GLFW_KEY_KP_1, 0x4F);
        map(GLFW.GLFW_KEY_KP_2, 0x50);
        map(GLFW.GLFW_KEY_KP_3, 0x51);
        map(GLFW.GLFW_KEY_KP_0, 0x52);
        map(GLFW.GLFW_KEY_KP_DECIMAL, 0x53);
        map(GLFW.GLFW_KEY_F11, 0x57);
        map(GLFW.GLFW_KEY_F12, 0x58);
        map(GLFW.GLFW_KEY_F13, 0x64);
        map(GLFW.GLFW_KEY_F14, 0x65);
        map(GLFW.GLFW_KEY_F15, 0x66);
        map(GLFW.GLFW_KEY_F16, 0x67);
        map(GLFW.GLFW_KEY_F17, 0x68);
        map(GLFW.GLFW_KEY_F18, 0x69);
        map(GLFW.GLFW_KEY_F19, 0x71);
        map(GLFW.GLFW_KEY_KP_EQUAL, 0x8D);
        map(GLFW.GLFW_KEY_KP_ENTER, 0x9C);
        map(GLFW.GLFW_KEY_RIGHT_CONTROL, 0x9D);
        map(GLFW.GLFW_KEY_KP_DIVIDE, 0xB5);
        map(GLFW.GLFW_KEY_PRINT_SCREEN, 0xB7);
        map(GLFW.GLFW_KEY_RIGHT_ALT, 0xB8);
        map(GLFW.GLFW_KEY_PAUSE, 0xC5);
        map(GLFW.GLFW_KEY_HOME, 0xC7);
        map(GLFW.GLFW_KEY_UP, 0xC8);
        map(GLFW.GLFW_KEY_PAGE_UP, 0xC9);
        map(GLFW.GLFW_KEY_LEFT, 0xCB);
        map(GLFW.GLFW_KEY_RIGHT, 0xCD);
        map(GLFW.GLFW_KEY_END, 0xCF);
        map(GLFW.GLFW_KEY_DOWN, 0xD0);
        map(GLFW.GLFW_KEY_PAGE_DOWN, 0xD1);
        map(GLFW.GLFW_KEY_INSERT, 0xD2);
        map(GLFW.GLFW_KEY_DELETE, 0xD3);
        map(GLFW.GLFW_KEY_LEFT_SUPER, 0xDB);
        map(GLFW.GLFW_KEY_RIGHT_SUPER, 0xDC);
        map(GLFW.GLFW_KEY_MENU, 0xDD);
    }

    private KeyCodes() {}

    private static void map(int glfw, int lwjgl) {
        CODES.put(glfw, lwjgl);
    }

    /** The LWJGL 2 code of the GLFW key, or 0 if there is none. */
    public static int toLwjgl(int glfwKey) {
        return CODES.getOrDefault(glfwKey, 0);
    }

    /** Whether the key types a character, which arrives separately (as a char typed event) after the key. */
    public static boolean typesCharacter(int glfwKey) {
        return (glfwKey >= GLFW.GLFW_KEY_SPACE && glfwKey <= GLFW.GLFW_KEY_GRAVE_ACCENT) ||
                (glfwKey >= GLFW.GLFW_KEY_KP_0 && glfwKey <= GLFW.GLFW_KEY_KP_ADD) ||
                glfwKey == GLFW.GLFW_KEY_KP_EQUAL || glfwKey == GLFW.GLFW_KEY_WORLD_1 ||
                glfwKey == GLFW.GLFW_KEY_WORLD_2;
    }

    /** The character LWJGL 2 reported for keys that don't type one in GLFW. */
    public static char controlCharacter(int glfwKey) {
        return switch (glfwKey) {
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> '\r';
            case GLFW.GLFW_KEY_BACKSPACE -> '\b';
            case GLFW.GLFW_KEY_TAB -> '\t';
            case GLFW.GLFW_KEY_ESCAPE -> 27;
            case GLFW.GLFW_KEY_DELETE -> 127;
            default -> 0;
        };
    }
}
