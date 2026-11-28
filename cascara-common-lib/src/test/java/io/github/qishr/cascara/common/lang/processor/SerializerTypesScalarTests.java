package io.github.qishr.cascara.common.lang.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.CharBuffer;
import org.junit.jupiter.api.Test;

import io.github.qishr.cascara.common.lang.ast.AstNode;
import io.github.qishr.cascara.common.lang.ast.MapAstNode;
import io.github.qishr.cascara.common.lang.ast.ScalarAstNode;

/// Testing of Serialier with JVM types that map directly to JSON Schema scalars
public class SerializerTypesScalarTests extends SerializerTestBase {
    public static class JavaPrimitiveTest {
        public boolean p_boolean;
        public long    p_long;
        public int     p_int;
        public double  p_double;
        public float   p_float;
        public short   p_short;
        public char    p_char;
        public byte    p_byte;
    }

    @Test
    void test_lang_primitiveClassMembers() {
        Serializer<?> serializer = newSerializer();
        JavaPrimitiveTest types = new JavaPrimitiveTest();
        types.p_boolean = true;
        types.p_long = 42L;
        types.p_int = 53;
        types.p_float = 12.011f;
        types.p_double = 15.999;
        types.p_short = 4;
        types.p_byte = 0x3;
        types.p_char = 'c';

        AstNode root = serializer.toAst(types);
        JavaPrimitiveTest r = serializer.fromAst(root, JavaPrimitiveTest.class);

        assertNotNull(r);
        assertEquals(types.p_boolean, r.p_boolean);
        assertEquals(types.p_long, r.p_long);
        assertEquals(types.p_int, r.p_int);
        assertEquals(types.p_float, r.p_float);
        assertEquals(types.p_double, r.p_double);
        assertEquals(types.p_short, r.p_short);
        assertEquals(types.p_byte, r.p_byte);
        assertEquals(types.p_char, r.p_char);
    }

    public static class JavaReferenceTest {
        public Long    p_long;
        public Integer p_integer;
        public Double  p_double;
        public Float   p_float;
        public Short   p_short;
        public Byte    p_byte;
        public Character p_character;
        public String  p_string;
        public CharSequence  p_charSequence;
        public CharBuffer    p_charBuffer;
        public StringBuffer  p_stringBuffer;
        public StringBuilder p_stringBuilder;
    }

    @Test
    void test_lang_referenceClassMembers() {
        Serializer<?> serializer = newSerializer();
        JavaReferenceTest types = new JavaReferenceTest();
        types.p_long = 42L;
        types.p_integer = 53;
        types.p_float = 12.011f;
        types.p_double = 15.999;
        types.p_short = 4;
        types.p_byte = 0x3;
        types.p_character = 'c';
        types.p_string = "banana";
        types.p_charSequence = "avocado";
        types.p_charBuffer = CharBuffer.wrap("kiwi");
        types.p_stringBuffer = new StringBuffer("watermelon");
        types.p_stringBuilder = new StringBuilder("rubiaceae");

        AstNode root = serializer.toAst(types);
        JavaReferenceTest r = serializer.fromAst(root, JavaReferenceTest.class);

        assertNotNull(r);
        assertEquals(types.p_long, r.p_long);
        assertEquals(types.p_integer, r.p_integer);
        assertEquals(types.p_float, r.p_float);
        assertEquals(types.p_double, r.p_double);
        assertEquals(types.p_short, r.p_short);
        assertEquals(types.p_byte, r.p_byte);
        assertEquals(types.p_character, r.p_character);
        assertEquals(types.p_string, r.p_string);
        assertEquals(types.p_charSequence, r.p_charSequence);
        assertEquals(types.p_charBuffer, r.p_charBuffer);
        assertEquals(types.p_stringBuffer, r.p_stringBuffer);
        assertEquals(types.p_stringBuilder, r.p_stringBuilder);
    }

    public static class JavaPrimitiveArrayTypeDescriptorTest {
        public char[] p_char;
        public byte[] p_byte;
    }

    @Test
    void test_lang_primitiveArray_TypeDescriptors() {
        Serializer<?> serializer = newSerializer();
        JavaPrimitiveArrayTypeDescriptorTest types = new JavaPrimitiveArrayTypeDescriptorTest();
        types.p_byte = new byte[]{0x3};
        types.p_char = new char[]{'c'};

        AstNode root = serializer.toAst(types);
        assertInstanceOf(MapAstNode.class, root);
        MapAstNode<?, ?, ?> mapNode = (MapAstNode<?, ?, ?>) root;

        // Verify 'p_byte' and 'p_char' are serialized as ScalarAstNode
        AstNode byteNode = mapNode.get("p_byte");
        AstNode charNode = mapNode.get("p_char");

        assertInstanceOf(ScalarAstNode.class, byteNode, "p_byte should serialize to a scalar (Base64 string)");
        assertInstanceOf(ScalarAstNode.class, charNode, "p_char should serialize to a scalar string");

        JavaPrimitiveArrayTypeDescriptorTest r = serializer.fromAst(root, JavaPrimitiveArrayTypeDescriptorTest.class);

        assertNotNull(r);
        assertEquals(types.p_byte[0], r.p_byte[0]);
        assertEquals(types.p_char[0], r.p_char[0]);
    }

    public static class JavaReferenceArrayTypeDescriptorTest {
        public Byte[] p_byte;
        public Character[] p_character;
    }

    @Test
    void test_lang_referenceArray_typeDescriptors() {
        Serializer<?> serializer = newSerializer();
        JavaReferenceArrayTypeDescriptorTest types = new JavaReferenceArrayTypeDescriptorTest();
        types.p_byte = new Byte[]{0x3};
        types.p_character = new Character[]{'c'};

        AstNode root = serializer.toAst(types);
        assertInstanceOf(MapAstNode.class, root);
        MapAstNode<?, ?, ?> mapNode = (MapAstNode<?, ?, ?>) root;

        // Verify 'p_byte' and 'p_char' are serialized as ScalarAstNode
        AstNode byteNode = mapNode.get("p_byte");
        AstNode charNode = mapNode.get("p_character");

        assertInstanceOf(ScalarAstNode.class, byteNode, "p_byte should serialize to a scalar (Base64 string)");
        assertInstanceOf(ScalarAstNode.class, charNode, "p_character should serialize to a scalar string");

        JavaReferenceArrayTypeDescriptorTest r = serializer.fromAst(root, JavaReferenceArrayTypeDescriptorTest.class);

        assertNotNull(r);
        assertEquals(types.p_byte[0], r.p_byte[0]);
        assertEquals(types.p_character[0], r.p_character[0]);
    }
}
