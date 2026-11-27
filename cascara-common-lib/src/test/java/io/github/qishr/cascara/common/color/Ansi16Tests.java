package io.github.qishr.cascara.common.color;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class Ansi16Tests {
    // private static final String RESET = "\u001B[0m";
    private static final String BLACK = "\u001B[30m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String BLUE = "\u001B[34m";
    private static final String MAGENTA = "\u001B[35m";
    private static final String CYAN = "\u001B[36m";
    private static final String WHITE = "\u001B[37m";

    @Test
    void test_Ansi16Color_foreground() {
        assertEquals(BLACK, Ansi16Color.BLACK.foreground());
        assertEquals(RED, Ansi16Color.RED.foreground());
        assertEquals(GREEN, Ansi16Color.GREEN.foreground());
        assertEquals(YELLOW, Ansi16Color.YELLOW.foreground());
        assertEquals(BLUE, Ansi16Color.BLUE.foreground());
        assertEquals(MAGENTA, Ansi16Color.MAGENTA.foreground());
        assertEquals(CYAN, Ansi16Color.CYAN.foreground());
        assertEquals(WHITE, Ansi16Color.WHITE.foreground());
    }

    // TODO: background, bright



    @Test
    void test_Ansi16Color_to_RgbaColor() {
        assertEquals(new RgbaColor(0, 0, 0), Ansi16Color.BLACK.toRgbaColor());
        assertEquals(new RgbaColor(192, 0, 4), Ansi16Color.RED.toRgbaColor());
        assertEquals(new RgbaColor(27, 199, 2), Ansi16Color.GREEN.toRgbaColor());
        assertEquals(new RgbaColor(14, 0, 233), Ansi16Color.BLUE.toRgbaColor());
    }
}
