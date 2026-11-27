package io.github.qishr.cascara.common.color;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

// ./gradlew :cascara-common-lib:test --tests "*ConvertHsbaToRgbaTests*"

public class RgbaToHsbaConversionTests {

    //
    // Primary colors
    //

    @Test
    void test_rgbToHsb_black() {
        HsbaColor hsb = new HsbaColor(0, 0, 0);
        RgbaColor rgb = new RgbaColor(0, 0, 0);
        assertEquals(hsb, ColorUtils.toHsbaColor(rgb));
    }

    @Test
    void test_rgbToHsb_red() {
        HsbaColor hsb = new HsbaColor(0, 1, 1);
        RgbaColor rgb = new RgbaColor(255, 0, 0);
        assertEquals(hsb, ColorUtils.toHsbaColor(rgb));
    }

    @Test
    void test_rgbToHsb_green() {
        HsbaColor hsb = new HsbaColor(120, 1, 1);
        RgbaColor rgb = new RgbaColor(0, 255, 0);
        assertEquals(hsb, ColorUtils.toHsbaColor(rgb));
    }

    @Test
    void test_rgbToHsb_blue() {
        HsbaColor hsb = new HsbaColor(240, 1, 1);
        RgbaColor rgb = new RgbaColor(0, 0, 255);
        assertEquals(hsb, ColorUtils.toHsbaColor(rgb));
    }

    //
    //
    //

    // TODO: Mixed colors
}
