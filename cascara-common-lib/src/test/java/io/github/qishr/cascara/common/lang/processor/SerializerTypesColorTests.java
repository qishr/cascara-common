package io.github.qishr.cascara.common.lang.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.github.qishr.cascara.common.color.Ansi16Color;
import io.github.qishr.cascara.common.color.ColorPrimitive;
import io.github.qishr.cascara.common.color.ColorUtils;
import io.github.qishr.cascara.common.color.HsbaColor;
import io.github.qishr.cascara.common.color.RgbaColor;
import io.github.qishr.cascara.common.diagnostic.Diagnostic;
import io.github.qishr.cascara.common.diagnostic.Diagnostic.Level;
import io.github.qishr.cascara.common.diagnostic.DiagnosticBuilder;
import io.github.qishr.cascara.common.diagnostic.message.GenericMessage;
import io.github.qishr.cascara.common.i18n.DetailedMessage;
import io.github.qishr.cascara.common.i18n.LocalizableMessage;
import io.github.qishr.cascara.common.lang.ast.AstNode;
import io.github.qishr.cascara.common.lang.ast.ScalarAstNode;
import io.github.qishr.cascara.common.lang.diagnostic.LangMessage;

/// Testing of Serialier with Cascara common color types
public class SerializerTypesColorTests extends SerializerTestBase {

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

    @Disabled
    @Test
    void test_roundTrip_RgbaColor_to_HsbaColor() {
        Serializer<?> serializer = newSerializer();
        RgbaColor original = new RgbaColor(0x49, 0x80, 0x32, 1.0);
        AstNode ast = serializer.toAst(original);
        assertInstanceOf(ScalarAstNode.class, ast);

        // HsbaColor hsba = ColorUtils.toHsbaColor(original);
        HsbaColor expected = new HsbaColor(102.307, 0.609, 0.501, 1.0);

        String stringValue = ((ScalarAstNode<?>)ast).asString();
        // assertEquals("#498032", stringValue);

        HsbaColor result = serializer.fromAst(ast, HsbaColor.class);
        assertEquals(expected, result);
    }
}
