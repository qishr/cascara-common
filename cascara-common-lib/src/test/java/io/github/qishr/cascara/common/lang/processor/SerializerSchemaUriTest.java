package io.github.qishr.cascara.common.lang.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;

import io.github.qishr.cascara.common.annotation.SchemaDefinition;
import io.github.qishr.cascara.common.annotation.SchemaID;
import io.github.qishr.cascara.common.lang.ast.AstNode;
import io.github.qishr.cascara.common.lang.ast.MapAstNode;
import io.github.qishr.cascara.common.util.JreUtils;

// @Disabled()
public class SerializerSchemaUriTest extends SerializerTestBase {
    public static class SchemaFieldTestClass {
        @SchemaID
        static String SCHEMA = "cascara://core/schema-service/draft/cascara.common/schema-field-test/0.1.0";
    }

    @Test
    void test_staticSchemaFieldIsSerialized() {
        Serializer<?> serializer = newSerializer();
        SchemaFieldTestClass sft = new SchemaFieldTestClass();
        AstNode rootNode = serializer.toAst(sft);
        assertInstanceOf(MapAstNode.class, rootNode);
        MapAstNode<?,?,?> rootMap = (MapAstNode<?,?,?>) rootNode;
        String schemaUri = rootMap.getString("$schema");
        assertEquals(SchemaFieldTestClass.SCHEMA, schemaUri);
    }

    @SchemaDefinition(name = "schema-field-test")
    public static class SchemaDefTestClass {
    }

    @Test
    void test_schemaDefIdIsSerialized() {
        // GlobalReporter.get().setLevel(ClassLibrary.class, Level.DEBUG);

        String expectedVersion = JreUtils.getRawModuleVersion(getClass());
        String expectedUri = "cascara://core/schema-service/cascara.common/draft/schema-field-test/" + expectedVersion;
        Serializer<?> serializer = newSerializer();
        SchemaDefTestClass sft = new SchemaDefTestClass();
        AstNode rootNode = serializer.toAst(sft);
        assertInstanceOf(MapAstNode.class, rootNode);
        MapAstNode<?,?,?> rootMap = (MapAstNode<?,?,?>) rootNode;
        String schemaUri = rootMap.getString("$schema");
        assertEquals(expectedUri, schemaUri);
    }
}
