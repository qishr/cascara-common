package io.github.qishr.cascara.common.lang.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.qishr.cascara.common.annotation.FormatPresentation;
import io.github.qishr.cascara.common.annotation.SchemaID;
import io.github.qishr.cascara.common.color.Ansi16Color;
import io.github.qishr.cascara.common.color.ColorPrimitive;
import io.github.qishr.cascara.common.color.ColorUtils;
import io.github.qishr.cascara.common.color.HsbaColor;
import io.github.qishr.cascara.common.color.RgbaColor;
import io.github.qishr.cascara.common.lang.ast.AstNode;
import io.github.qishr.cascara.common.lang.ast.MapAstNode;
import io.github.qishr.cascara.common.lang.ast.ScalarAstNode;
import io.github.qishr.cascara.common.lang.ast.SequenceAstNode;
import io.github.qishr.cascara.common.type.TypeConfig;

/// Testing of Serialier with Cascara common color types
public class SerializerTypesColorTests extends SerializerTestBase {

    public static class ColorSerializationTestClass {
        @FormatPresentation("rgba")
        Ansi16Color ansi16;
    }

    public static class ColorArraySerializationTestClass {
        @FormatPresentation("rgba")
        ColorPrimitive[] colors;
    }

    public static class ColorCollectionSerializationTestClass {
        @FormatPresentation("rgba")
        List<ColorPrimitive> colors = new ArrayList<>();
    }

    @Test
    void test_roundTrip_ColorPrimitive() {
        Serializer<?> serializer = newSerializer();
        ColorPrimitive original = Ansi16Color.RED;
        AstNode ast = serializer.toAst(original);
        assertInstanceOf(ScalarAstNode.class, ast);

        String stringValue = ((ScalarAstNode<?>)ast).asString();
        assertEquals("#C00004", stringValue);

        ColorPrimitive result = serializer.fromAst(ast, ColorPrimitive.class);
        assertEquals(new RgbaColor(192, 0, 4, 1.0), result);
    }

    @Test
    void test_roundTrip_RgbaColor() {
        Serializer<?> serializer = newSerializer();
        RgbaColor original = new RgbaColor(0x49, 0x80, 0x32, 1.0);
        AstNode ast = serializer.toAst(original);
        assertInstanceOf(ScalarAstNode.class, ast);

        String stringValue = ((ScalarAstNode<?>)ast).asString();
        assertEquals("#498032", stringValue);

        RgbaColor result = serializer.fromAst(ast, RgbaColor.class);
        assertEquals(new RgbaColor(0x49, 0x80, 0x32, 1.0), result);
    }

    @Test
    void test_roundTrip_RgbaColor_to_HsbaColor() {
        Serializer<?> serializer = newSerializer();
        RgbaColor original = new RgbaColor(0x49, 0x80, 0x32, 1.0);
        AstNode ast = serializer.toAst(original);
        assertInstanceOf(ScalarAstNode.class, ast);

        HsbaColor expected = ColorUtils.toHsbaColor(original);

        HsbaColor result = serializer.fromAst(ast, HsbaColor.class);
        assertEquals(expected, result);
    }

    @Test
    void test_serialize_RgbaColor_specifiedPresentation() {
        Serializer<?> serializer = newSerializer();

        ColorSerializationTestClass input = new ColorSerializationTestClass();
        input.ansi16 = Ansi16Color.GREEN;

        MapAstNode<?,?,?> ast = (MapAstNode<?,?,?>) serializer.toAst(input);

        assertEquals("rgba(27, 199, 2, 1.0)", ast.getString("ansi16"));
    }

    @Test
    void test_serialize_RgbaColor_typeConfig() {
        Serializer<?> serializer = newSerializer();

        TypeConfig config = new TypeConfig();
        config.getPresentations().put("color", "hex");
        serializer.setTypeConfig(config);

        ColorSerializationTestClass input = new ColorSerializationTestClass();
        input.ansi16 = Ansi16Color.GREEN;

        MapAstNode<?,?,?> ast = (MapAstNode<?,?,?>) serializer.toAst(input);

        assertEquals("#1BC702", ast.getString("ansi16"));
    }

    @Test
    void test_serialize_colorPrimitiveArray() {
        Serializer<?> serializer = newSerializer();

        ColorArraySerializationTestClass input = new ColorArraySerializationTestClass();
        input.colors = new ColorPrimitive[]{ Ansi16Color.GREEN };

        MapAstNode<?,?,?> ast = (MapAstNode<?,?,?>) serializer.toAst(input);
        SequenceAstNode<?> colors = ast.getSequence("colors");
        assertEquals("rgba(27, 199, 2, 1.0)", colors.getString(0));
    }

    @Test
    void test_serialize_colorPrimitiveCollection() {
        Serializer<?> serializer = newSerializer();

        ColorCollectionSerializationTestClass input = new ColorCollectionSerializationTestClass();
        input.colors.add(Ansi16Color.GREEN);

        MapAstNode<?,?,?> ast = (MapAstNode<?,?,?>) serializer.toAst(input);
        SequenceAstNode<?> colors = ast.getSequence("colors");
        assertEquals("rgba(27, 199, 2, 1.0)", colors.getString(0));
    }

    // LocalReporter reporter = new LocalReporter().setLevel(Level.DEBUG);
    // serializer.setReporter(reporter);


}
