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

package io.github.qishr.cascara.common.lang.internal;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.qishr.cascara.common.annotation.PolymorphicType;
import io.github.qishr.cascara.common.annotation.SchemaID;
import io.github.qishr.cascara.common.annotation.DataIgnore;
import io.github.qishr.cascara.common.annotation.NonNull;
import io.github.qishr.cascara.common.annotation.Nullable;
import io.github.qishr.cascara.common.annotation.SubType;
import io.github.qishr.cascara.common.diagnostic.report.Reporter;
import io.github.qishr.cascara.common.lang.ast.MapAstNode;
import io.github.qishr.cascara.common.lang.diagnostic.LangMessage;
import io.github.qishr.cascara.common.lang.diagnostic.SerializerException;
import io.github.qishr.cascara.common.type.TypeConfig;
import io.github.qishr.cascara.common.util.ClassHierarchy;
import io.github.qishr.cascara.common.util.Classes;
import io.github.qishr.cascara.common.util.ReflectionUtils;

public class TypeResolver {
    private static final Reporter REPORTER = Reporter.forClass(TypeResolver.class);

    private TypeConfig typeConfig = TypeConfig.get();

    private final Map<Class<?>,Boolean> ignoredTypes = new ConcurrentHashMap<>();

    private Map<Class<?>,Set<Class<?>>> permittedSubclassesCache = new HashMap<>();
    private Map<Class<?>,Set<Class<?>>> allSubclassesCache = new HashMap<>();
    private Map<String,Class<?>> specificSubclassCache = new HashMap<>();

    public TypeResolver() {}

    @NonNull
    public TypeResolver setTypeConfig(TypeConfig typeConfig) {
        if (typeConfig == null) {
            this.typeConfig = TypeConfig.get();
        } else {
            this.typeConfig = typeConfig;
        }
        return this;
    }

    /// Retrieves all declared fields for a class and all its superclasses (excluding Object).
    @NonNull
    public List<Field> getAllSerializableFields(Class<?> jvmType) {
        return ReflectionUtils.getFields(jvmType, field -> {

            if (field.isAnnotationPresent(SchemaID.class)) {
                return true;
            }

            // Skip static or transient fields
            int fieldModifiers = field.getModifiers();
            if (Modifier.isStatic(fieldModifiers) || Modifier.isTransient(fieldModifiers)) {
                return false;
            }

            if (field.isAnnotationPresent(DataIgnore.class)) {
                return false;
            }

            if (isExcludeByConfig(jvmType)) {
                return false;
            }

            return true;
        });
    }

    private boolean isExcludeByConfig(Class<?> jvmType) {
        return ignoredTypes.computeIfAbsent(jvmType, type -> {
            String name = type.getName();
            for (String prefix : typeConfig.getIgnore()) {
                if (name.startsWith(prefix)) {
                    return true;
                }
            }
            return false;
        });
    }

    @SuppressWarnings("unchecked")
    @NonNull
    public <C> Class<? extends C> resolveTarget(MapAstNode<?,?,?> node, Type jvmType, boolean useHeuristicMatch) {
        // REPORTER.trace("resolveTarget: " + jvmType);
        try {
            Class<C> rawClass = ReflectionUtils.getRawClass(jvmType);
            Class<? extends C> targetClass = null;
            Set<Class<?>> candidates = null;
            String specifiedSubType = null;

            // 1. Overrides specified by TypeConfig
            if (rawClass.isInterface() || Modifier.isAbstract(rawClass.getModifiers())) {
                String concreteName = typeConfig.getMapping(rawClass.getCanonicalName());
                if (concreteName != null) {
                    // TODO: loadClassSafely in ClassHierarchy could be adapted to work better here
                    Class<?> concreteClass = null;
                    try {
                        concreteClass = Classes.classForName(concreteName);
                    } catch (ClassNotFoundException ignored) {
                    }

                    if (concreteClass != null && !Modifier.isAbstract(concreteClass.getModifiers())) {
                        targetClass = (Class<C>) concreteClass;
                    }
                }
            }

            // 2. Check if the base class has an @AbstractType annotation
            if (targetClass == null && node != null) {
                PolymorphicType abstractTypeAnno = rawClass.getAnnotation(PolymorphicType.class);
                if (abstractTypeAnno != null) {
                    String typeFieldName = abstractTypeAnno.property();
                    specifiedSubType = node.getString(typeFieldName);
                }
            }

            // 3. @SubType annotations on concrete subclasses
            if (targetClass == null && specifiedSubType != null) {
                if (rawClass.isSealed()) {
                    candidates = getPermittedSubclasses(rawClass);
                    targetClass = getSubclass(rawClass, specifiedSubType, candidates);
                } else {
                    // For subclasses of sealed classes, we need to use `ClassHierarchy`

                    // `candidates` is *never* set before this
                    candidates = getAllSubclasses(rawClass);

                    targetClass = getSubclass(rawClass, specifiedSubType, candidates);
                }
            }

            // 4. Polymorphic inference / discrimination / heuristics
            if (targetClass == null && useHeuristicMatch) {
                // `candidates` *may* have been set before this
                if (candidates == null) {
                    candidates = getAllSubclasses(rawClass);
                }
                targetClass = resolvePolymorphicTarget(node, rawClass, candidates);
            }

            // 5. If no subclass was found, return the supplied class
            if (targetClass == null) {
                targetClass = rawClass;
            }

            if (Modifier.isAbstract(targetClass.getModifiers())) {
                if (targetClass.isInterface()) {
                    throw new SerializerException(LangMessage.AMBIGUOUS_POLYMORPHIC_INTERFACE, targetClass.getName());
                } else {
                    throw new SerializerException(LangMessage.AMBIGUOUS_POLYMORPHIC_CLASS, targetClass.getName());
                }
            }

            return targetClass;
        } finally {
            // REPORTER.trace("resolveTarget finished");
        }
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private <C> Class<? extends C> resolvePolymorphicTarget(MapAstNode<?,?,?> map, Class<C> rawClass, Set<Class<?>> candidates) {
        if (map == null) {
            return null;
        }

        Set<String> keys = map.keyStringSet();
        Class<? extends C> best = rawClass;
        int bestScore = -1;
        boolean hasTie = false;

        for (Class<?> candidate : candidates) {
            try {
                if (rawClass.isAssignableFrom(candidate)) {
                    Set<String> candidateFields = getSerializableFieldNames(candidate);
                    int score = intersectionSize(keys, candidateFields);

                    if (score > bestScore) {
                        bestScore = score;
                        best = (Class<C>) candidate;
                        hasTie = false; // New leader found, reset tie flag
                    } else if (score == bestScore && score > 0) {
                        hasTie = true; // Duplicate highest score encountered

                        // TODO: Remove this
                        System.out.println("Class    : " + candidate.getName());
                        System.out.println("Tied with: " + best.getName());

                    }
                }
            } catch (Exception e) {
                // Ignore and continue
            }
        }

        if (hasTie) {
            if (rawClass.isInterface()) {
                throw new SerializerException(LangMessage.AMBIGUOUS_POLYMORPHIC_INTERFACE, rawClass.getName());
            } else {
                throw new SerializerException(LangMessage.AMBIGUOUS_POLYMORPHIC_CLASS, rawClass.getName());
            }
        }

        return best;
    }

    private Set<Class<?>> getPermittedSubclasses(Class<?> baseClass) {
        synchronized (permittedSubclassesCache) {
            return permittedSubclassesCache.computeIfAbsent(baseClass, c -> {
                Class<?>[] permitted = baseClass.getPermittedSubclasses();
                Set<Class<?>> subclasses = new HashSet<>();
                for (Class<?> clazz : permitted) {
                    if (baseClass.isAssignableFrom(clazz)) {
                        subclasses.add((Class<?>)clazz);
                    }
                }
                return subclasses;
            });
        }
    }

    private Set<Class<?>> getAllSubclasses(Class<?> baseClass) {
        synchronized (allSubclassesCache) {
            return allSubclassesCache.computeIfAbsent(baseClass, c -> {

                // This is slow, so these trace reports will let us see how slow it is
                REPORTER.trace("ClassHierarchy.getSubclasses for " + baseClass.getName());
                List<String> subclassNames = ClassHierarchy.getSubclasses(baseClass.getName());
                REPORTER.trace("ClassHierarchy.getSubclasses found " + subclassNames.size());

                Set<Class<?>> subclasses = new HashSet<>();
                for (String fqcn : subclassNames) {
                    Class<?> candidate;
                    try {
                        candidate = Classes.classForName(fqcn);
                        subclasses.add(candidate);
                    } catch (ClassNotFoundException ignored) {}
                }
                return subclasses;
            });
        }
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private <C> Class<? extends C> getSubclass(Class<C> baseClass, String specifiedSubType, Set<Class<?>> candidates) {
        synchronized(specificSubclassCache) {
            String key = baseClass.getName() + "#" + specifiedSubType;
            return (Class<C>) specificSubclassCache.computeIfAbsent(key, k -> {
                for (Class<?> candidate : candidates) {
                    SubType subTypeAnno = candidate.getAnnotation(SubType.class);
                    if (subTypeAnno != null) {
                        String name = subTypeAnno.name();
                        if (name.equals(specifiedSubType)) {
                            if (baseClass.isAssignableFrom(candidate)) {
                                return (Class<C>) candidate;
                            }
                        }
                    }
                }
                return null;
            });
        }
    }

    @NonNull
    private Set<String> getSerializableFieldNames(Class<?> jvmClass) {
        List<Field> fields = getAllSerializableFields(jvmClass);
        Set<String> names = new HashSet<>();
        for (Field f : fields) {
            names.add(f.getName());
        }
        return names;
    }

    // /// Retrieves all declared fields for a class and all its superclasses (excluding Object).
    // @NonNull
    // private static List<Field> getAllSerializableFields(Class<?> jvmType) {
    //     return ReflectionUtils.getFields(jvmType, f -> !f.isAnnotationPresent(DataIgnore.class));
    // }

    private static int intersectionSize(Set<String> a, Set<String> b) {
        int count = 0;
        for (String k : a) {
            if (b.contains(k)) {
                count++;
            }
        }
        return count;
    }
}
