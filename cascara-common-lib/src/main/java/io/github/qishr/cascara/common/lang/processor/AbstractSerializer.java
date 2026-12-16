// # License & Terms
//
// This file is part of **Cascara**.
//
// **Cascara** is free software: you can redistribute it and/or modify
// it under the terms of the GNU General Public License as published by
// the Free Software Foundation, either version 3 of the License, or
// (at your option) any later version.
//
// This program is distributed in the hope that it will be useful,
// but WITHOUT ANY WARRANTY; without even the implied warranty of
// MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
// GNU General Public License for more details.
//
// You should have received a copy of the GNU General Public License
// along with this program. If not, see <https://www.gnu.org/licenses/>.
//
// ---
//
// ## Special Runtime Exception
//
// As a special exception, the copyright holders of this library give you
// permission to link this library with independent modules to produce an
// executable, regardless of the license terms of these independent modules,
// and to copy and distribute the resulting executable under terms of your
// choice, provided that you also meet, for each linked independent module,
// the terms and conditions of the license of that module.
//
// An independent module is a module which is not derived from or based on
// this library. If you modify this library, you may extend this exception
// to your version of the library, but you are not obligated to do so. If
// you do not wish to do so, delete this exception statement from your
// version.

package io.github.qishr.cascara.common.lang.processor;

import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.InaccessibleObjectException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.net.URI;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.qishr.cascara.common.annotation.AnyGetter;
import io.github.qishr.cascara.common.annotation.AnySetter;
import io.github.qishr.cascara.common.annotation.Experimental;
import io.github.qishr.cascara.common.annotation.FormatPresentation;
import io.github.qishr.cascara.common.annotation.NonNull;
import io.github.qishr.cascara.common.annotation.Nullable;
import io.github.qishr.cascara.common.annotation.SchemaDefinition;
import io.github.qishr.cascara.common.annotation.SchemaID;
import io.github.qishr.cascara.common.diagnostic.Diagnostic.Level;
import io.github.qishr.cascara.common.diagnostic.message.DiagnosticMessage;
import io.github.qishr.cascara.common.diagnostic.message.GenericMessage;
import io.github.qishr.cascara.common.diagnostic.report.NoOpReporter;
import io.github.qishr.cascara.common.diagnostic.report.Reporter;
import io.github.qishr.cascara.common.exception.UnexpectedNullReturnException;
import io.github.qishr.cascara.common.i18n.LocalizableMessage;
import io.github.qishr.cascara.common.lang.ast.AstNode;
import io.github.qishr.cascara.common.lang.ast.AstNodeFactory;
import io.github.qishr.cascara.common.lang.ast.MapAstNode;
import io.github.qishr.cascara.common.lang.ast.MapEntryAstNode;
import io.github.qishr.cascara.common.lang.ast.ScalarAstNode;
import io.github.qishr.cascara.common.lang.ast.SequenceAstNode;
import io.github.qishr.cascara.common.lang.diagnostic.LangMessage;
import io.github.qishr.cascara.common.lang.diagnostic.SerializerException;
import io.github.qishr.cascara.common.lang.internal.TypeResolver;
import io.github.qishr.cascara.common.lang.util.LanguageConfig;
import io.github.qishr.cascara.common.lang.util.QuoteStyle;
import io.github.qishr.cascara.common.property.Properties;
import io.github.qishr.cascara.common.service.ServiceProviderFactory;
import io.github.qishr.cascara.common.service.SPL.ProviderProperty;
import io.github.qishr.cascara.common.type.PresentationDescriptor;
import io.github.qishr.cascara.common.type.PrimitiveType;
import io.github.qishr.cascara.common.type.ScalarDescriptor;
import io.github.qishr.cascara.common.type.ScalarPresentation;
import io.github.qishr.cascara.common.type.TypeConfig;
import io.github.qishr.cascara.common.type.TypeDescriptor;
import io.github.qishr.cascara.common.type.TypeReference;
import io.github.qishr.cascara.common.type.TypeSerializer;
import io.github.qishr.cascara.common.util.Cascara;
import io.github.qishr.cascara.common.util.Classes;
import io.github.qishr.cascara.common.util.JarFile;
import io.github.qishr.cascara.common.util.JarManifest;
import io.github.qishr.cascara.common.util.JreUtils;
import io.github.qishr.cascara.common.util.ReflectionUtils;

public abstract class AbstractSerializer<
    T extends Serializer<N>,
    N extends AstNode,
    S extends ScalarAstNode<N>,
    L extends SequenceAstNode<N>,
    M extends MapAstNode<K,N,E>,
    E extends MapEntryAstNode<K,N>,
    K // Key type
> implements Serializer<N> {

    // Service
    private Properties properties;
    private final String contentType;

    //
    private final TypeResolver targetResolver = new TypeResolver();
    private final Map<Class<?>,TypeDescriptor<?>> typeDescriptors = new HashMap<>();
    private final Set<String> classesWithNoTypeDescriptors = new HashSet<>();
    private final AstNodeFactory<N,S,L,M,E,K> astFactory;
    private final AstConverter<?> astConverter;

    // Config
    private TypeConfig typeConfig = TypeConfig.get();
    private LanguageConfig<?> config;
    private ServiceProviderFactory providerFactory;
    private boolean providerFactoryEnabled = true;
    private boolean heuristicMatchEnabled = false;
    private boolean allowConcurrentUse = false;
    protected int depthLimit = 500;
    protected Reporter reporter = new NoOpReporter();

    // State
    private Context context;
    private Set<String> previousWarnings = new HashSet<>();
    private long initialThreadId = -1;
    private String initialThreadName;
    protected int depth = 0;

    protected AbstractSerializer(String contentType, AstNodeFactory<N,S,L,M,E,K> astFactory, LanguageConfig<?> config) {
        this(contentType, astFactory, null, config);
    }

    protected AbstractSerializer(String contentType, AstNodeFactory<N,S,L,M,E,K> astFactory, AstConverter<?> astConverter, LanguageConfig<?> config) {
        this.contentType = contentType;
        this.astFactory = astFactory;
        this.astConverter = astConverter;
        this.config = config;
    }

    @NonNull
    protected abstract T self();

    protected abstract K serializeKey(Object key);

    // TODO: Add to interface or remove
    // @Override
    @Experimental
    @NonNull
    public T setAllowConcurrentUse(boolean b) {
        allowConcurrentUse = b;
        return self();
    }

    @Experimental
    @Override
    @NonNull
    public T setHeuristicMatchEnabled(boolean b) {
        heuristicMatchEnabled = b;
        return self();
    }

    @Override
    @NonNull
    public T setProviderFactoryEnabled(boolean b) {
        providerFactoryEnabled = b;
        return self();
    }

    @Override
    @NonNull
    public T setTypeConfig(TypeConfig typeConfig) {
        if (typeConfig == null) {
            this.typeConfig = TypeConfig.get();
        } else {
            this.typeConfig = typeConfig;
        }
        targetResolver.setTypeConfig(typeConfig);
        return self();
    }

    @SuppressWarnings("null")
    @NonNull
    private Context getContext() {
        if (context == null) {
            context = new Context(this::serialize, this::deserialize, this::deserializeEnum, reporter);
        }
        return context;
    }

    //
    // Serialization Methods
    //

    /// Creates the appropriate AstNode (Scalar, Sequence, or Map) based on the Java value type.
    @NonNull
    protected N serialize(Object jvmInstance) {
        return serialize(jvmInstance, null, null);
    }

    /// Creates the appropriate AstNode (Scalar, Sequence, or Map) based on the Java value type.
    @SuppressWarnings("unchecked")
    @NonNull
    private N serialize(Object jvmInstance, Type jvmType, ScalarPresentation<?> presentation) {
        if (jvmInstance == null) {
            return createScalar(null);
        }

        if (isOptional(jvmInstance)) {
            return serialize(unwrapOptional(jvmInstance));
        }

        depth++;
        if (depth > depthLimit) {
            throw new SerializerException(LangMessage.FAILED_SERIALIZE, "Depth limit exceeded");
        }

        try {
            // JVM primitive -> scalar
            if (isStandardScalar(jvmInstance)) {
                return createScalar(jvmInstance);
            }

            TypeDescriptor<?> typeDescriptor = getTypeDescriptor(jvmInstance.getClass());

            if (typeDescriptor != null) {

                // Custom serializer
                if (typeDescriptor instanceof TypeSerializer typeSerializer) {
                    AstNode rawNode = typeSerializer.serialize(jvmInstance, jvmType, getContext());
                    if (rawNode == null) {
                        return createScalar(null);
                    }
                    if (astConverter == null) {
                        return castToNode(rawNode);
                    } else {
                        AstNode node = astConverter.fromAst(rawNode);
                        if (node == null) {
                            return createScalar(null);
                        } else {
                            return castToNode(node);
                        }
                    }
                }

                // ScalarDescriptor -> ScalarValue -> ScalarNode
                if (typeDescriptor instanceof ScalarDescriptor descriptor) {
                    Object scalarValue;
                    try {
                        if (descriptor instanceof PresentationDescriptor multiPresDesc) {
                            scalarValue = multiPresDesc.toPrimitive(jvmInstance, jvmType, presentation);
                        } else {
                            scalarValue = descriptor.toPrimitive(jvmInstance, jvmType);
                        }
                    } catch (Exception e) {
                        throw new SerializerException(
                            e,
                            LangMessage.FAILED_TO_MAP_AST,
                            jvmInstance.getClass().getName(),
                            e.getMessage()
                        );
                    }
                    return createScalar(scalarValue);
                }
            }

            if (jvmInstance instanceof Enum enumValue) {
                return (N) serializeEnum(enumValue, jvmType);
            }

            if (jvmInstance.getClass().isArray()) {
                return (N) serializeArray(jvmInstance, jvmType, presentation);
            }

            // Lists, Sets, etc
            if (jvmInstance instanceof Collection<?> list) {
                return (N) serializeCollection(list, jvmType, presentation);
            }

            // Maps
            if (jvmInstance instanceof Map<?, ?> map) {
                return (N) serializeMap(map, jvmType, presentation);
            }

            return (N) serializeObject(jvmInstance);
        } finally {
            depth--;
        }
    }

    @NonNull
    private M serializeObject(Object jvmInstance) {
        Class<?> jvmType = jvmInstance.getClass();
        M objectMap = astFactory.createMapNode();
        if (objectMap == null) {
            throw new SerializerException(LangMessage.AST_FACTORY_FAIL_MAP);
        }

        List<Field> fields = targetResolver.getAllSerializableFields(jvmType);

        String schemaId = getSchemaId(jvmInstance, fields);

        if (!schemaId.isEmpty()) {
            K keyNode = astFactory.createKey("$schema");
            N valueNode = createScalar(schemaId);
            objectMap.put(keyNode, valueNode);
        }

        for (Field field : fields) {
            String fieldName = ReflectionUtils.getEffectiveName(field);
            Object value;

            // Try to make the field accessible. If this fails, continue to the next field.
            try {
                field.setAccessible(true);
            } catch (InaccessibleObjectException e) {
                warnInaccessible(jvmType, field, e);
                continue;
            }

            if (field.isAnnotationPresent(SchemaID.class)) {
                continue;
            }

            if (field.isAnnotationPresent(AnySetter.class)) {
                Map<?, ?> map;
                try {
                    map = (Map<?, ?>) field.get(jvmInstance);
                } catch (IllegalAccessException e) {
                    throw new SerializerException(e, LangMessage.FIELD_NOT_ACCESSIBLE, fieldName);
                }
                if (map != null) {
                    for (Map.Entry<?, ?> entry : map.entrySet()) {
                        K keyNode = serializeKey(entry.getKey());
                        N valueNode = serialize(entry.getValue());
                        objectMap.put(keyNode, valueNode);
                    }
                }
                continue;
            }

			try {
				value = field.get(jvmInstance);
			} catch (IllegalAccessException e) {
                throw new SerializerException(e, LangMessage.FIELD_NOT_ACCESSIBLE, field.getName());
			}
            if (value != null) {
                K keyNode = astFactory.createKey(fieldName);
                if (keyNode == null) {
                    throw new SerializerException(LangMessage.AST_FACTORY_FAIL_KEY);
                }
                N valueNode = serialize(value, field.getGenericType(), getPresentation(field));
                objectMap.put(keyNode, valueNode);
            }
        }

        // 2. Process dynamic properties (@AnyGetter)
        for (Method method : ReflectionUtils.getAllMethods(jvmType)) {
            if (method.isAnnotationPresent(AnyGetter.class)) {
                // Try to make the method accessible. If this fails, continue to the next field.
                try {
                    method.setAccessible(true);
                } catch (InaccessibleObjectException e) {
                    warnInaccessible(jvmType, method, e);
                    continue;
                }

                // Invoke the method to get the Map
                Object result;

				try {
					result = method.invoke(jvmInstance);
                } catch (Exception e) {
                    throw error(e, method.getName());
                }

                if (result instanceof Map<?, ?> map) {
                    for (Map.Entry<?, ?> entry : map.entrySet()) {
                        K keyNode = serializeKey(entry.getKey());
                        N valueNode = serialize(entry.getValue());
                        objectMap.put(keyNode, valueNode);
                    }
                }
            }
        }
        return objectMap;
    }

    @NonNull
    private N serializeEnum(Enum<?> enumValue, Type jvmType) {
        if (jvmType != null) {
            Type enumType = ReflectionUtils.getEnumType(jvmType);
            if (!ReflectionUtils.isConcreteType(enumType)) {
                String typeName = enumValue.getClass().getName();
                String stringValue = typeName + "#" + enumValue.name();
                return createScalar(stringValue);
            }
        }
        String stringValue = enumValue.name();
        return createScalar(stringValue);
    }

    @NonNull
    private L serializeArray(Object jvmInstance, Type arrayType, ScalarPresentation<?> elementPresentation) {
        L sequence = astFactory.createSequenceNode();
        if (sequence == null) {
            throw new SerializerException(LangMessage.AST_FACTORY_FAIL_SEQUENCE);
        }

        Type declaredElementType = ReflectionUtils.getElementTypeOfArrayType(arrayType);

        int length = Array.getLength(jvmInstance);
        for (int i = 0; i < length; i++) {
            Object item = Array.get(jvmInstance, i);
            N element = item == null ? null : serialize(item, declaredElementType, elementPresentation);
            sequence.add(element);
        }
        return sequence;
    }

    /// Serializes a collection into a Sequence.
    @NonNull
    private L serializeCollection(Collection<?> collection, Type collectionType, ScalarPresentation<?> elementPresentation) {
        L sequence = astFactory.createSequenceNode();
        if (sequence == null) {
            throw new SerializerException(LangMessage.AST_FACTORY_FAIL_SEQUENCE);
        }

        Type declaredElementType = ReflectionUtils.getElementTypeOfCollectionType(collectionType);

        for (Object item : collection) {
            N element = item == null ? null : serialize(item, declaredElementType, elementPresentation);
            sequence.add(element);
        }
        return sequence;
    }

    @NonNull
    private M serializeMap(Map<?, ?> map, Type mapType, ScalarPresentation<?> valuePresentation) {
        M mapNode = astFactory.createMapNode();
        if (mapNode == null) {
            throw new SerializerException(LangMessage.AST_FACTORY_FAIL_MAP);
        }

        Type declaredValueType = ReflectionUtils.getValueTypeOfMapType(mapType);

        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            K keyNode = astFactory.createKey(entry.getKey());
            if (keyNode == null) {
                throw new SerializerException(LangMessage.AST_FACTORY_FAIL_KEY);
            }
            N valueNode = (entry.getValue() == null)
                ? createScalar(null)
                : serialize(entry.getValue(), declaredValueType, valuePresentation);
            mapNode.put(keyNode, valueNode);
        }
        return mapNode;
    }

    //
    // Deserialization Methods
    //

    /// Converts an AST structure back into a Java object of the generic type referenced by typeRef.
    @SuppressWarnings("unchecked")
    @Nullable
    protected <C> C deserialize(AstNode node, TypeReference<C> typeRef) {
        return (C) deserialize(node, typeRef.getType(), "", null);
    }

    /// Converts an AST structure back into a Java object of the specified type.
    /// @param node The AST node to convert.
    /// @param targetType The class type to convert to.
    @Nullable
    protected <C> C deserialize(AstNode node, Type targetType) {
        return deserialize(node, targetType, "", null);
    }

    /// Converts an AST structure back into a Java object of the specified type.
    /// @param node The AST node to convert.
    /// @param targetType The class type to convert to.
    /// @param fieldName Name of the field of the parent object.
    ///              This is used for annotations and field name for error reporting.
    /// @param annotations Annotations on the field.
    @SuppressWarnings("unchecked")
    @Nullable
    private <C> C deserialize(AstNode node, Type targetType, String fieldName, Annotation[] annotations) {
        trace(depth, "> deserialize targetType=" + targetType + ", field=" + fieldName);
        depth++;
        try {
            // If the node is null, or it's a scalar representing a null value, we return null immediately.
            if (node == null || (node instanceof ScalarAstNode s && s.getPrimitive() == null)) {
                return null;
            }

            Class<?> rawClass = ReflectionUtils.getRawClass(targetType);
            TypeDescriptor<?> typeDescriptor = getTypeDescriptor(targetType);

            // 1. Custom type serializers
            if (typeDescriptor instanceof TypeSerializer<?> typeSerializer) {
                trace(depth, "1");
                return (C) typeSerializer.deserialize(node, targetType, getContext());
            }

            // 2. Scalar type descriptor with potentially non-scalar targetType
            if (typeDescriptor instanceof ScalarDescriptor descriptor) {
                if (node instanceof ScalarAstNode scalar) {
                    trace(depth, "2");
                    return (C) deserializeScalarWithDescriptor(scalar, targetType, descriptor);
                }
            }

            // 3. Optional targetType
            if (isOptionalType(rawClass)) {
                trace(depth, "3");
                return (C) wrapOptional(node, targetType, fieldName, annotations);
            }

            // 4. Array targetType
            if (rawClass.isArray()) {
                trace(depth, "4");
                return (C) deserializeArray(node, targetType, fieldName, annotations);
            }

            // 5. Map targetType
            if (ReflectionUtils.canAssign(targetType, Map.class)) {
                trace(depth, "5");
                return (C) deserializeMap(node, targetType, fieldName, annotations);
            }

            // 6. Collection targetType
            if (ReflectionUtils.canAssign(targetType, Collection.class)) {
                trace(depth, "6");
                return (C) deserializeCollection(node, targetType, fieldName, annotations);
            }

            // 7. Scalar node with scalar targetType
            if (targetType instanceof Class<?> cls) {
                if (PrimitiveType.of(cls).isScalar()) {
                    if (node instanceof ScalarAstNode scalar) {
                        trace(depth, "7");
                        return (C) deserializeScalar(scalar, targetType, fieldName, annotations);
                    }

                    trace(depth, "7 - error");
                    // We reach here if targetType is scalar but the node is a collection.
                    // This is not possible to resolve.
                    if (fieldName == null) {
                        throw new SerializerException(
                            node,
                            LangMessage.EXPECTED_SCALAR,
                            fieldName,
                            node.getClass().getSimpleName()
                        );
                    } else {
                        throw new SerializerException(
                            node,
                            LangMessage.EXPECTED_SCALAR_NAMED,
                            fieldName,
                            node.getClass().getSimpleName()
                        );
                    }
                }
            }

            // 8. Scalar node with non-scalar targetType and no type descriptor
            if (node instanceof ScalarAstNode scalar) {
                trace(depth, "8");
                String text = scalar.asString();
                Enum<?> enumValue = deserializeEnum(text, targetType);
                if (enumValue != null) {
                    return (C) enumValue;
                }

                // Without a TypeDescriptor to do the conversion, the only
                // non-scalar targetType we can safely put a scalar value in is Object.
                if (rawClass == Object.class) {
                    trace(depth, "8.1");
                    return (C) deserializeScalar(scalar, targetType, fieldName, annotations);
                }

                trace(depth, "8 - error");
                if (fieldName == null) {
                    throw new SerializerException(
                        node,
                        LangMessage.FAILED_DESERIALIZE_SCALAR_TO_NON_SCALAR,
                        fieldName,
                        ReflectionUtils.getTypeName(targetType)
                    );
                } else {
                    throw new SerializerException(
                        node,
                        LangMessage.FAILED_DESERIALIZE_SCALAR_TO_NON_SCALAR_NAMED,
                        fieldName,
                        ReflectionUtils.getTypeName(targetType)
                    );
                }
            }

            // 9. node is a map or collection, but the targetType didn't match at stage #4 or #5
            //    targetType is just Object
            if (targetType == Object.class) {
                trace(depth, "9");
                if (node instanceof MapAstNode mapNode) {
                    trace(depth, "9.1");
                    return (C) convertAstMapToStandardMap(mapNode);
                }
                if (node instanceof SequenceAstNode seqNode) {
                    trace(depth, "9.2");
                    return (C) convertAstSequenceToStandardCollection(seqNode);
                }
                if (node instanceof ScalarAstNode scalar) {
                    trace(depth, "9.3");
                    return (C) scalar.getPrimitive();
                }
                // It's only possible to reach here if the node
                // was not scalar, map, or sequence. That means the node
                // is not YAML or JSON and we don't know how to handle it.
                throw new SerializerException(node, LangMessage.FAILED_TO_MAP_AST, node, targetType);
            }

            // Likely cause of arriving here is that the target type either:
            //   - Is a POJO
            //   - Is in a package that's not opened to cascara.common

            if (!(node instanceof MapAstNode mapNode)) {
                throw new SerializerException(node, LangMessage.EXPECTED_MAP_STRUCTURE, targetType);
            }

            trace(depth, "10 - instantiating");
            C jvmInstance = newTypeInstance(mapNode, targetType);

            trace(depth, "10 - instantiated");
            return deserializeObject(mapNode, jvmInstance, targetType);
        } finally {
            depth--;
            trace(depth, "< deserialize");
        }
    }

    @SuppressWarnings("unchecked")
    @NonNull
    private <C> C deserializeObject(AstNode node, C jvmInstance, Type targetType) {
        trace(depth, "> deserializeObject jvmInstance=" + jvmInstance.getClass());
        depth++;
        try {
            Class<?> jvmType = jvmInstance.getClass();
            Set<String> claimedKeys = new HashSet<>();

            // 1. Check against the generic MapAstNode interface
            if (!(node instanceof MapAstNode mapNode)) {
                throw new SerializerException(node, LangMessage.EXPECTED_MAP_STRUCTURE, jvmInstance.getClass()); //jvmType.getName());
            }

            // 2. Process Declared Fields
            for (Field field : targetResolver.getAllSerializableFields(jvmType)) {
                // Try to make the field accessible. If this fails, continue to the next field.
                try {
                    field.setAccessible(true);
                } catch (InaccessibleObjectException e) {
                    warnInaccessible(targetType, jvmType, field, e);
                    continue;
                }

                // Determine the key for this field
                String keyName = ReflectionUtils.getEffectiveName(field);

                claimedKeys.add(keyName);

                // Use the new generic 'get' method
                AstNode valueNode = mapNode.get(keyName);

                if (valueNode != null) {
                    // We pass field.getGenericType() so it knows this is a List, a String, etc.
                    Object convertedValue = deserialize(valueNode, field.getGenericType(), field.getName(), field.getAnnotations());
                    if (convertedValue != null) {
                        try {
                            field.set(jvmInstance, convertedValue);
                        } catch (Exception e) {
                            throw error(e, field.getName());
                        }
                    }
                }
            }

            // 3. Handle dynamic properties via @AnySetter
            processAnySetter(jvmInstance, (M)node, claimedKeys, jvmType);

            return jvmInstance;
        } finally {
            depth--;
            trace(depth, "< deserializeObject");
        }
    }

    @SuppressWarnings("null")
    @NonNull
    private Object deserializeArray(AstNode node, Type targetType, String fieldName, Annotation[] annotations) {
        if (node == null) {
            Class<?> componentType = ReflectionUtils.getArrayComponentType(targetType);
            return Array.newInstance(componentType, 0);
        }

        Type itemType = ReflectionUtils.getArrayComponentType(targetType);

        if (itemType == null) {
            // This should not be possible as this method is only calle when targetType
            // is an array, therefore ReflectionUtils should not return null.
            throw new UnexpectedNullReturnException("ReflectionUtils", "getArrayComponentType");
        }

        // Fallback for single values in YAML where an array was expected
        if (node instanceof ScalarAstNode scalar) {
            Object val = deserializeScalar(scalar, itemType, fieldName, annotations);

            if (val == null) {
                return Array.newInstance((Class<?>) itemType, 0);
            }

            Object array = Array.newInstance((Class<?>) itemType, 1);
            Array.set(array, 0, val);
            return array;
        }

        if (!(node instanceof SequenceAstNode sequence)) {
            throw new SerializerException(node, LangMessage.EXPECTED_SEQUENCE, ReflectionUtils.getTypeName(targetType));
        }

        Object array = Array.newInstance((Class<?>) itemType, sequence.getChildren().size());

        int index = 0;
        for (AstNode item : sequence.getChildren()) {
            Object val = deserialize(item, itemType, fieldName, annotations);
            Array.set(array, index++, val);
        }

        return array;
    }

    @NonNull
    private Collection<?> deserializeCollection(AstNode node, Type targetType, String fieldName, Annotation[] annotations) {
        Class<?> rawClass = ReflectionUtils.getRawClass(targetType);
        Collection<Object> result = newTypeInstance(null, rawClass);

        if (node == null) {
            return result;
        }

        Type itemIype = ReflectionUtils.getElementTypeOfCollectionType(targetType);

        // Fallback for single values in YAML where a list was expected
        if (node instanceof ScalarAstNode scalar) {
            Object val = deserializeScalar(scalar, itemIype, fieldName, annotations);
            // If the value is null (like an empty key), return an empty mutable list
            if (val == null) return result;

            result.add(val);
            return result;
        }

        if (!(node instanceof SequenceAstNode sequence)) {
            throw new SerializerException(node, LangMessage.EXPECTED_SEQUENCE, ReflectionUtils.getTypeName(targetType));
        }

        for (AstNode item : sequence.getChildren()) {
            Object val = deserialize(item, itemIype, "", null);
            // YAML sequences can have null entries (- ), we should decide if we allow them.
            // Usually, for a list of strings/objects, we skip nulls or add them.
            result.add(val);
        }
        return result;
    }

    @NonNull
    private Map<?, ?> deserializeMap(AstNode node, Type targetType, String fieldName, Annotation[] annotations) {
        if (!(node instanceof MapAstNode)) return new LinkedHashMap<>();
        @SuppressWarnings("unchecked")
		M mapNode = (M)node;
        Class<?> rawClass = ReflectionUtils.getRawClass(targetType);
        Map<Object, Object> result = newTypeInstance(null, rawClass);
        Type valType = ReflectionUtils.getValueTypeOfMapType(targetType);

        for (E entry : mapNode.getEntries()) {
            String key;
            if (entry.getKey() instanceof ScalarAstNode) {
                key = entry.getKeyString();
            } else if (entry.getKey() instanceof String string) {
                key = string;
            } else {
                throw new SerializerException(node, LangMessage.NON_SCALAR_KEY, entry.getKey());
            }
            Object val = deserialize(entry.getValue(), valType, key, null);
            try {
                if (key != null) result.put(key, val);
            } catch(ClassCastException e) {
                throw new SerializerException(node, e, GenericMessage.CLASS_CAST_EXCEPTION, ReflectionUtils.getTypeName(targetType));
            }
        }

        return result;
    }

    /// Converts a primitive value (already inferred by the AST) or a raw string into the target Java type.
    @SuppressWarnings("rawtypes")
    @Nullable
    private Object deserializeScalar(ScalarAstNode scalar, Type targetType, String fieldName, Annotation[] annotations) {
        Object jvmInstance = scalar.getPrimitive();

        if (jvmInstance == null) return null;

        // 1. Exact Match / Wrapper Match
        if ((ReflectionUtils.isInstance(jvmInstance, targetType) && !(targetType instanceof WildcardType)) ||
           (isJvmPrimitive(targetType) && getWrapperClass(targetType).isInstance(jvmInstance))) {
            return jvmInstance;
        }

        // 2. Numeric Narrowing (If AST already inferred a Number but target is different)
        if (jvmInstance instanceof Number num) {
            // Booleans are always caught by the exact match above.
            if (targetType == int.class || targetType == Integer.class) return num.intValue();
            if (targetType == long.class || targetType == Long.class) return num.longValue();
            if (targetType == double.class || targetType == Double.class) return num.doubleValue();
            if (targetType == float.class || targetType == Float.class) return num.floatValue();
            if (targetType == byte.class || targetType == Byte.class) return num.byteValue();
            if (targetType == short.class || targetType == Short.class) return num.shortValue();
        }

        // 3. ScalarDescriptor
        String text = jvmInstance.toString().trim();
        TypeDescriptor typeDescriptor = getTypeDescriptor(targetType);
        if (typeDescriptor instanceof ScalarDescriptor descriptor) {
            try {
                return descriptor.toJvmType(text, targetType);
            } catch (Exception e) {
                throw new SerializerException(scalar, e, LangMessage.FAILED_DESERIALIZE_SCALAR, jvmInstance.getClass(), e.getMessage());
            }
        }

        // 4. String-related Types
        Class<?> rawClass = ReflectionUtils.getRawClass(targetType);
        if (rawClass.isAssignableFrom(CharSequence.class)) {
            return text;
        }

        // 5. Characters
        if (rawClass.isAssignableFrom(Character.class) || rawClass.isAssignableFrom(char.class)) {
            if (text.length() > 0) {
                return text.charAt(0);
            } else {
                return '\0';
            }
        }

        // 5. Enumerations
        if (isEnum(targetType)) {
            return deserializeEnum(text, targetType);
        }

        throw new SerializerException(scalar, LangMessage.UNSUPPORTED_TYPE, ReflectionUtils.getTypeName(targetType));
    }

    @Nullable
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private Enum<?> deserializeEnum(String text, Type targetType) {
        int hash = text.indexOf("#");
        if (hash == -1) {
            if (targetType instanceof Class<?>) {
                try {
                    return Enum.valueOf((Class<Enum>) targetType, text);
                } catch (Exception e) {
                    return null;
                }
            }
            return null;
        }
        String typeName = text.substring(0, hash);
        String valueString = text.substring(hash + 1);
        try {
            Class<?> rawClass = Classes.classForName(typeName);
            if (rawClass.isEnum()) {
                Class<Enum> enumClass = (Class<Enum>) rawClass;
                try {
                    return Enum.valueOf(enumClass, valueString);
                } catch (Exception e) {
                    return null;
                }
            }
        } catch (ClassNotFoundException e) {
            return null;
        }
        return null;
    }

    @Nullable
    private Object deserializeScalarWithDescriptor(ScalarAstNode<?> scalar, Type targetType, ScalarDescriptor<?> descriptor) {
        Object val = scalar.getPrimitive();
        String stringValue = val != null ? val.toString() : "";
        try {
            return descriptor.toJvmType(stringValue, targetType);
        } catch (Exception e) {
            throw new SerializerException(scalar, e, LangMessage.FAILED_TO_MAP_TYPE_REASON, descriptor.getJvmType().getName(), e.getMessage());
        }
    }

    //
    // Deserialization Helpers
    //

    @SuppressWarnings("unchecked")
    @NonNull
    private <C> C newTypeInstance(MapAstNode<?,?,?> node, Type jvmType) {
        Class<? extends C> targetClass = targetResolver.resolveTarget(node, jvmType, heuristicMatchEnabled);
        try {

            if (targetClass == ArrayList.class) {
                return (C) new ArrayList<>();
            } else if (targetClass == HashSet.class) {
                return (C) new HashSet<>();
            } else if (targetClass == HashMap.class) {
                return (C) new HashMap<>();
            } else if (targetClass == ConcurrentHashMap.class) {
                return (C) new ConcurrentHashMap<>();
            }

            // TODO: This potentially uses unsafe instantiation.
            // There should perhaps be an option to disable that globally.
            C instance = ReflectionUtils.createInstance(targetClass);
            return instance;
        } catch (Exception e) {
            throw error(e, targetClass.getTypeName());
        }
    }

    /// Converting an MapAstNode to a Map when the target type is just Object.
    @NonNull
    private Map<String, Object> convertAstMapToStandardMap(MapAstNode<?,?,?> mapNode) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (MapEntryAstNode<?,?> entry : mapNode.getEntries()) {
            String key = entry.getKeyString();
            // Recursively convert the value
            Object value = deserialize(entry.getValue(), Object.class, key, null);
            result.put(key, value);
        }
        return result;
    }

    /// Converting a SequenceAstNode to a Collection when the target type is just Object.
    @NonNull
    private Collection<Object> convertAstSequenceToStandardCollection(SequenceAstNode<?> seqNode) {
        Collection<Object> result = new ArrayList<>();
        for (AstNode child : seqNode.getChildren()) {
            // Recursively convert each item in the list
            result.add(deserialize(child, Object.class, "", null));
        }
        return result;
    }

    @NonNull
    private Class<?> getWrapperClass(Type jvmType) {
        if (jvmType instanceof Class<?> jvmClass) {
            if (jvmClass == int.class) return Integer.class;
            if (jvmClass == boolean.class) return Boolean.class;
            if (jvmClass == long.class) return Long.class;
            if (jvmClass == double.class) return Double.class;
            return jvmClass;
        }
        throw new SerializerException(LangMessage.UNSUPPORTED_TYPE, ReflectionUtils.getTypeName(jvmType));
    }

    private void processAnySetter(Object instance, M rootMap, Set<String> claimedKeys, Class<?> jvmType) {
        for (Method method : ReflectionUtils.getAllMethods(jvmType)) {
            if (method.isAnnotationPresent(AnySetter.class)) {
                // Try to make the method accessible. If this fails, continue to the next field.
                try {
                    method.setAccessible(true);
                } catch (InaccessibleObjectException e) {
                    warnInaccessible(jvmType, method, e);
                    continue;
                }

                for (E entry : rootMap.getEntries()) {
                    String key = entry.getKeyString();

                    if (!claimedKeys.contains(key) && !isSchemaOrId(key)) {
                        Object value;
                        AstNode valueNode = entry.getValue();
                        if (valueNode instanceof ScalarAstNode scalar) {
                            value = scalar.getPrimitive();
                        } else if (valueNode instanceof MapAstNode map) {
                            value = convertAstMapToStandardMap(map);
                        } else if (valueNode instanceof SequenceAstNode seq) {
                            value = convertAstSequenceToStandardCollection(seq);
                        } else {
                            // If it's a complex object (Map/List), for now we pass the AST node
                            // or we'd need a recursive "astToMap" helper.
                            value = valueNode;
                        }
                        try {
                            method.invoke(instance, key, value);
                        } catch (IllegalAccessException e) {
                            throw new SerializerException(e, LangMessage.FIELD_NOT_ACCESSIBLE, method.getName());
                        } catch (InvocationTargetException e) {
                            throw new SerializerException(e.getCause(), GenericMessage.METHOD_EXEC_FAILED, method.getName(), e.getCause().getLocalizedMessage());
                        }
                    }
                }
            }
        }
    }

    private boolean isJvmPrimitive(Type jvmType) {
        if (jvmType instanceof Class<?> jvmClass) {
            return jvmClass.isPrimitive();
        }
        return false;
    }

    private boolean isEnum(Type jvmType) {
        if (jvmType instanceof Class<?> jvmClass) {
            return jvmClass.isEnum();
        }
        return false;
    }

    private boolean isSchemaOrId(String key) {
        return "$schema".equals(key) || "$id".equals(key);
    }

    private boolean isOptionalType(Class<?> jvmType) {
        return Optional.class == jvmType ||
               OptionalInt.class == jvmType ||
               OptionalLong.class == jvmType ||
               OptionalDouble.class == jvmType;
    }

    private Type getWrappedType(Type jvmType) {
        Class<?> rawClass = ReflectionUtils.getRawClass(jvmType);
        if (Optional.class.equals(rawClass)) {
            Type paramType = ReflectionUtils.getTypeArgumentTypeOfGenericType(jvmType, 0);
            return paramType;
        }
        if (OptionalInt.class.equals(rawClass)) {
            return Integer.class;
        }
        if (OptionalLong.class.equals(rawClass)) {
            return Long.class;
        }
        if (OptionalDouble.class.equals(rawClass)) {
            return Double.class;
        }
        // This point cannot be reached due to the isOptionalType check
        throw new SerializerException(LangMessage.UNSUPPORTED_OPTIONAL_TYPE, rawClass.getName());
    }

    private Object wrapOptional(AstNode node, Type jvmType, String fieldName, Annotation[] annotations) {
        Type wrappedType = getWrappedType(jvmType);
        Object wrappedValue = deserialize(node, wrappedType, fieldName, annotations);
        Class<?> rawClass = ReflectionUtils.getRawClass(jvmType);
        if (Optional.class.equals(rawClass)) {
            return Optional.of(wrappedValue);
        }
        if (OptionalInt.class.equals(rawClass) && wrappedValue instanceof Integer value) {
            return OptionalInt.of(value);
        }
        if (OptionalLong.class.equals(rawClass) && wrappedValue instanceof Long value) {
            return OptionalLong.of(value);
        }
        if (OptionalDouble.class.equals(rawClass) && wrappedValue instanceof Double value) {
            return OptionalDouble.of(value);
        }
        // This point cannot be reached due to the isOptionalType check
        throw new SerializerException(LangMessage.UNSUPPORTED_OPTIONAL_TYPE, rawClass.getName());
    }

    //
    // Serialization Helpers
    //

    private boolean isOptional(Object jvmInstance) {
        return jvmInstance instanceof Optional<?> ||
               jvmInstance instanceof OptionalInt ||
               jvmInstance instanceof OptionalLong ||
               jvmInstance instanceof OptionalDouble;
    }

    @Nullable
    private Object unwrapOptional(Object jvmInstance) {
        if (jvmInstance instanceof Optional<?> optional) {
            return optional.orElse(null);
        }
        if (jvmInstance instanceof OptionalInt optional) {
            return optional.isPresent()
                ? optional.getAsInt()
                : null;
        }
        if (jvmInstance instanceof OptionalLong optional) {
            return optional.isPresent()
                ? optional.getAsLong()
                : null;
        }
        if (jvmInstance instanceof OptionalDouble optional) {
            return optional.isPresent()
                ? optional.getAsDouble()
                : null;
        }
        // This point cannot be reached due to the isOptionalType check
        throw new SerializerException(LangMessage.UNSUPPORTED_OPTIONAL_TYPE, jvmInstance.getClass().getName());
    }

    @SuppressWarnings("unchecked")
    @NonNull
    private <V extends AstNode> N castToNode(@NonNull  V node) {
        return (N) node;
    }

    @SuppressWarnings("unchecked")
    @NonNull
    private N createScalar(Object jvmInstance) {
        N scalarNode = (N) astFactory.createScalarNode(
            jvmInstance,
            QuoteStyle.UNDETERMINED, // Only the ScalarAstNode implementation knows what it should be.
            config
        );
        if (scalarNode == null) {
            throw new SerializerException(LangMessage.AST_FACTORY_FAIL_SCALAR);
        }
        return scalarNode;
    }

    private boolean isStandardScalar(Object jvmInstance) {
        return !jvmInstance.getClass().isEnum() && PrimitiveType.of(jvmInstance).isScalar();
    }

    @NonNull
    private String getSchemaId(Object jvmInstance, List<Field> fields) {
        // TODO: This must be slow, so cache the result and cache anything else useful

        Class<?> jvmType = jvmInstance.getClass();
        for (Field field : fields) {
            // Try to make the field accessible. If this fails, continue to the next field.
            try {
                field.setAccessible(true);
            } catch (InaccessibleObjectException e) {
                warnInaccessible(jvmType, field, e);
                continue;
            }

            if (field.isAnnotationPresent(SchemaID.class)) {
                try {
                    Object value = field.get(jvmInstance);
                    if (value != null) {

                        // TODO: Remove this
                        // System.out.println("SCHEMA ID: " + value);

                        return Objects.requireNonNull(value.toString());
                    }
                } catch (IllegalAccessException e) {
                    throw new SerializerException(e, LangMessage.FIELD_NOT_ACCESSIBLE, field.getName());
                }
                continue;
            }
        }
        if (jvmType.isAnnotationPresent(SchemaDefinition.class)) {
            SchemaDefinition def = jvmType.getAnnotation(SchemaDefinition.class);

            // TODO: This has a lot in common with JreUtils.getRawModuleVersion
            // Unify them

            String moduleName = jvmType.getModule().getName();
            if (moduleName == null || moduleName.isEmpty()) {

                System.out.println("Trying code source");

                try {
                    ProtectionDomain pd = jvmType.getProtectionDomain();
                    CodeSource cs = pd.getCodeSource();
                    URI uri = cs.getLocation().toURI();

                    System.out.println("URI " + uri);

                    try (JarFile jar = JarFile.open(Path.of(uri))) {
                        moduleName = jar.getModuleName();
                    }
                } catch (Exception e) {
                }
            }

            if (moduleName == null || moduleName.isEmpty()) {
                try {
                    JarManifest manifest = JarManifest.parse(JreUtils.getResourceAsString(jvmType, "/META-INF/MANIFEST.MF"));
                    moduleName = manifest.getString("Module-Name");
                    // return manifest.getString("Implementation-Version");
                } catch (IOException e) {
                }
            }

            if (moduleName == null || moduleName.isEmpty()) {
                System.err.println("ERROR: Unable to get module name");
            }

            String schemaName = def.name();
            String schemaVersion = def.version();

            if (def.name().isEmpty()) {
                return Cascara.SCHEMA_SERVICE_URI +
                        "/" + moduleName +
                        "/dynamic/" + jvmType.getName();
            } else {
                if (schemaVersion.isBlank()) {
                    schemaVersion = JreUtils.getRawModuleVersion(jvmType);
                    if (schemaVersion == null) {
                        // TODO: Exception
                        System.err.println("NO VERSION");
                        return "";
                    }
                }
                return Cascara.SCHEMA_SERVICE_URI +
                        "/" + moduleName +
                        "/draft/" + schemaName +
                        "/" + schemaVersion;
            }
        }
        return "";
    }

    //
    // Type Descriptors and Presentation
    //

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private ScalarPresentation<?> getPresentation(Field field) {
        Type valueType;
        Type fieldType = field.getGenericType();
        if (ReflectionUtils.isArray(fieldType)) {
            valueType = ReflectionUtils.getElementTypeOfArrayType(fieldType);
        } else if (ReflectionUtils.isCollection(fieldType)) {
            valueType = ReflectionUtils.getElementTypeOfCollectionType(fieldType);
        } else if (ReflectionUtils.isMap(fieldType)) {
            valueType = ReflectionUtils.getValueTypeOfMapType(fieldType);
        } else {
            valueType = fieldType;
        }

        TypeDescriptor<?> typeDescriptor = getTypeDescriptor(valueType);

        if (typeDescriptor instanceof PresentationDescriptor mpsd) {
            Class<?> presentationClass = mpsd.getPresentationClass();
            if (presentationClass == null) {
                reporter.warn(LangMessage.NO_PRESENTATION_CLASS, mpsd.getClass().getName());
            } else {
                String presSetting = typeConfig.getPresentation(mpsd.getFormat());
                if (presSetting == null) {
                    FormatPresentation presentationAnnotation = field.getAnnotation(FormatPresentation.class);
                    if (presentationAnnotation != null) {
                        presSetting = presentationAnnotation.value();
                    }
                }

                if (presSetting != null) {
                    // Get enum constant from enumClass with name == stringValue
                    if (presentationClass.isEnum()) {
                        Class<Enum> enumClass = (Class<Enum>) presentationClass;
                        try {
                            return (ScalarPresentation) Enum.valueOf(enumClass, presSetting.toUpperCase(Locale.ROOT));
                        } catch (Exception e) {
                            reporter.warn(LangMessage.NOT_ENUM_CONSTANT, presSetting, presentationClass.getName());
                        }
                    } else {
                        reporter.warn(LangMessage.NOT_ENUM, presentationClass.getName());
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    private TypeDescriptor<?> getTypeDescriptor(Type jvmType) {
        if (jvmType == null) {
            return null;
        }
        return getTypeDescriptor(ReflectionUtils.getRawClass(jvmType));
    }

    @Nullable
    private TypeDescriptor<?> getTypeDescriptor(Class<?> jvmType) {
        if (jvmType == null) {
            return null;
        }

        if (classesWithNoTypeDescriptors.contains(jvmType.getName())) {
            return null;
        }

        // 1. Check direct local cache / registry
        if (typeDescriptors.containsKey(jvmType)) {
            return typeDescriptors.get(jvmType);
        }

        // 2. If provider factory is not enabled, do not attempt to use it.
        // This avoids infinite recusion in things like GlobalReporter, where
        // using SPL for TypeDescriptor lookups would result in calls back to
        // to GlobalReporter.
        if (!providerFactoryEnabled) {

            // Non-exact match
            for (Entry<Class<?>,TypeDescriptor<?>> entry : typeDescriptors.entrySet()) {
                if (ReflectionUtils.canAssign(jvmType, entry.getKey())) {
                    return entry.getValue();
                }
            }

            classesWithNoTypeDescriptors.add(jvmType.getName());
            return null;
        } else {
            if (providerFactory == null) {
                providerFactory = new ServiceProviderFactory();
            }
        }

        // 3. PRIORITIZE EXACT MATCH: Use service provider layer for the exact class first
        TypeDescriptor<?> descriptor = providerFactory.createExactTypeDescriptor(jvmType);
        if (descriptor != null) {
            typeDescriptors.put(jvmType, descriptor);
            return descriptor;
        }

        // 4. FALLBACK: Check superclasses and interfaces up the hierarchy only if no exact match exists
        descriptor = findDescriptorInHierarchy(jvmType);
        if (descriptor != null) {
            typeDescriptors.put(jvmType, descriptor);
            return descriptor;
        }

        // 5. No descriptor found anywhere
        classesWithNoTypeDescriptors.add(jvmType.getName());
        return null;
    }

    @Nullable
    private TypeDescriptor<?> findDescriptorInHierarchy(Class<?> jvmType) {
        // Check superclass
        Class<?> superClass = jvmType.getSuperclass();
        while (superClass != null && superClass != Object.class) {
            if (typeDescriptors.containsKey(superClass)) {
                return typeDescriptors.get(superClass);
            }
            TypeDescriptor<?> desc = providerFactory.createTypeDescriptor(superClass);
            if (desc != null) {
                return desc;
            }
            superClass = superClass.getSuperclass();
        }

        // Check interfaces
        for (Class<?> iface : jvmType.getInterfaces()) {
            if (typeDescriptors.containsKey(iface)) {
                return typeDescriptors.get(iface);
            }
            TypeDescriptor<?> desc = providerFactory.createTypeDescriptor(iface);
            if (desc != null) {
                return desc;
            }
            // Recurse into sub-interfaces
            desc = findDescriptorInHierarchy(iface);
            if (desc != null) {
                return desc;
            }
        }

        return null;
    }

    //
    // Setup
    //

    /// Called before each serialize or deserialize operation
    protected void setupSerializer() {
        depth = 0;
        previousWarnings = new HashSet<>();

        long threadId = Thread.currentThread().threadId();
        if (initialThreadId == -1) {
            initialThreadId = threadId;
            initialThreadName = Thread.currentThread().getName();
        } else {
            if (!allowConcurrentUse && threadId != initialThreadId) {
                throw new SerializerException(
                    LangMessage.CONCURRENT_USE,
                    initialThreadId +" ("+initialThreadName + ")",
                    threadId +" ("+ Thread.currentThread().getName() +")"
                );
            }
        }
    }

    @NonNull
    public T setConfig(LanguageConfig<?> config) {
        this.config = config;
        return self();
    }

    @SuppressWarnings("null")
    @Override
    @NonNull
    public Properties getServiceProperties() {
        if (properties == null) {
            properties = new Properties();
            properties.set(ProviderProperty.CONTENT_TYPE, contentType);
        }
        return properties;
    }

    @Override
    @NonNull
    public T registerTypeDescriptor(TypeDescriptor<?> typeDescriptor) {
        typeDescriptors.put(typeDescriptor.getJvmType(), typeDescriptor);
        return self();
    }

    //
    // Diagnostics
    //

    protected SerializerException error(Throwable t, Object... details) {
        DiagnosticMessage d = DiagnosticMessage.forException(t);
        if (d == null) {
            return new SerializerException(t, GenericMessage.ERROR, t.getMessage());
        } else {
            return new SerializerException(t, d, details);
        }
    }

    protected void warn(LocalizableMessage message, Object... details) {
        reporter.warn(message, details);
    }

    protected void warnInaccessible(Class<?> resolvedType, Method method, Throwable t) {
        warnInaccessible(t, null, resolvedType, resolvedType.getName() + "." + method.getName());
    }

    protected void warnInaccessible(Class<?> resolvedType, Field field, Throwable t) {
        warnInaccessible(t, null, resolvedType, resolvedType.getName() + "." + field.getName());
    }

    protected void warnInaccessible(Type declaredType, Class<?> resolvedType, Field field, Throwable t) {
        warnInaccessible(t, declaredType, resolvedType, resolvedType.getName() + "." + field.getName());
    }

    private void warnInaccessible(Throwable t, Type declaredType, Class<?> resolvedType, String fullMemberName) {
        if (previousWarnings.contains(fullMemberName)) return;
        previousWarnings.add(fullMemberName);

        Class<?> declaredClass = declaredType == null
            ? null
            : ReflectionUtils.getRawClass(declaredType);

        if (declaredClass == null || declaredClass == resolvedType) {
            warn(LangMessage.FIELD_NOT_ACCESSIBLE_REASON, fullMemberName, t.getMessage());
        } else {
            warn(LangMessage.FIELD_RESOLVED_NOT_ACCESSIBLE_REASON, fullMemberName, declaredClass.getName(), t.getMessage());
        }
    }

    protected void debug(String message, Object... details) {
        if (!reporter.reportsDebug()) return;
        report(Level.DEBUG, message, details);
    }

    protected void trace(String message, Object... details) {
        if (!reporter.reportsTrace()) return;
        report(Level.TRACE, message, details);
    }

    protected void trace(int depth, String message, Object... details) {
        if (!reporter.reportsTrace()) return;
        report(Level.TRACE, "  ".repeat(depth) + message, details);
    }

    protected void report(Level level, String message, Object... details) {
        if (level == Level.TRACE) {
            reporter.trace(message, details);
        } else {
            reporter.debug(message, details);
        }
    }
}
