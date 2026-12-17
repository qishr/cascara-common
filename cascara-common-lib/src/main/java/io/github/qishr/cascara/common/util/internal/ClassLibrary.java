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

package io.github.qishr.cascara.common.util.internal;

import java.io.File;
import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReader;
import java.lang.module.ModuleReference;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.qishr.cascara.common.annotation.NonNull;
import io.github.qishr.cascara.common.annotation.Nullable;
import io.github.qishr.cascara.common.diagnostic.message.GenericMessage;
import io.github.qishr.cascara.common.diagnostic.report.Reporter;
import io.github.qishr.cascara.common.exception.UnexpectedNullValueException;
import io.github.qishr.cascara.common.i18n.LocalizableMessage;
import io.github.qishr.cascara.common.i18n.exception.LocalizableClassNotFoundException;
import io.github.qishr.cascara.common.service.ServiceProvider;
import io.github.qishr.cascara.common.type.TypeConfig;
import io.github.qishr.cascara.common.util.ClassPath;
import io.github.qishr.cascara.common.util.Classes.ModuleInfo;
import io.github.qishr.cascara.common.util.JarFile;
import io.github.qishr.cascara.common.util.JreUtils;
import io.github.qishr.cascara.common.util.UriScheme;

public final class ClassLibrary {
    private static final Reporter REPORTER = Reporter.forClass(ClassLibrary.class);
    private static final int THREAD_SLEEP = 100;
    private static final Set<String> IGNORE = TypeConfig.get().getIgnore();

    private static final Map<String,ModuleInfo> allModules = new ConcurrentHashMap<>();
    private static final Map<String,Class<?>> classCache = new ConcurrentHashMap<>();
    private static final Map<String,String> classToModule = new ConcurrentHashMap<>();
    private static final Map<String,Set<String>> annoToClasses = new ConcurrentHashMap<>();
    private static final Map<String,Set<String>> classHierarchy = new ConcurrentHashMap<>();

    private static final ScanTask discoverInitialProviders = new ScanTask();
    private static final ScanTask scanPathClasses = new ScanTask();
    private static final ScanTask scanSystemClasses = new ScanTask();
    private static final ScanTask scanAnnotations = new ScanTask();
    private static final ScanTask scanHierarchy = new ScanTask();

    private static ClassPath classPath;

    private ClassLibrary(){
        // No public constructor
    }

    @NonNull
    public static Set<String> getAll() {
        ensureAllClasses();
        Set<String> result = new HashSet<>();
        for (ModuleInfo moduleInfo : allModules.values()) {
            Set<String> classes = moduleInfo.getClasses();
            if (classes != null) {
                result.addAll(classes);
            }
        }
        return result;
    }

    @Nullable
    public static ModuleInfo moduleForClass(String className) {
        ensureAllClasses();
        String moduleName = classToModule.get(className);
        if (moduleName == null) {

            // We arrive here for things like the following, but loadClass handles them:
            //
            // [B
            // [Ljava.lang.Byte;
            // [C
            // [Ljava.lang.Character;

            REPORTER.debug("No classToModule for " + className);

            Class<?> clazz = loadClass(null, className);
            if (clazz == null) {
                REPORTER.debug("Failed to load class " + className);
                return null;
            }

            moduleName = clazz.getModule().getName();

            if (moduleName == null || moduleName.isEmpty()) {
                moduleName = JreUtils.getModuleName(clazz);
                if (moduleName == null) {
                    REPORTER.debug("Failed to get module for " + className);
                    return null;
                }
            }

            classToModule.put(className, moduleName);
        }
        ModuleInfo moduleInfo = allModules.get(moduleName);
        if (moduleInfo == null) {
            REPORTER.debug("No moduleInfo for " + moduleName + "/" + className);
            return null;
        }
        return moduleInfo;
    }

    @NonNull
    public static Class<?> classForName(String className) throws ClassNotFoundException {
        ensureAllClasses();
        Class<?> clazz = classCache.get(className);
        if (clazz == null) {
            ModuleInfo moduleInfo = moduleForClass(className);
            if (moduleInfo != null) {
                clazz = loadClass(moduleInfo.getModule(), className);
            } else {
                clazz = loadClass(null, className);
            }
        }
        if (clazz == null) {
            throw new LocalizableClassNotFoundException(null, className);
        }
        return clazz;
    }

    @NonNull
    public static Set<String> classesAnnotatedWith(Class<? extends Annotation> annotation) {
        return classesAnnotatedWith(annotation.getName());
    }

    @NonNull
    public static Set<String> classesAnnotatedWith(String annotation) {
        ensurePathClasses();
        ensureAnnotations();
        Set<String> classes = annoToClasses.get(annotation);
        return classes == null
            ? Objects.requireNonNull(Set.of())
            : classes;
    }

    @NonNull
    public static List<String> getSubclasses(String className) {
        ensureAllClasses();
        ensureHierarchy();
        Set<String> classes = classHierarchy.get(className);
        return Objects.requireNonNull(classes == null
            ? List.of()
            : classes.stream().sorted().toList()
        );
    }

    @NonNull
    public static Set<String> getInitialProviders() {
        ensureInitialProviders();
        Set<String> result = new HashSet<>();
        for (ModuleInfo moduleInfo : allModules.values()) {
            if (moduleInfo.presentAtBoot()) {
                Set<String> providers = moduleInfo.getProviders();
                if (providers != null) {
                    result.addAll(moduleInfo.getProviders());
                }
            }
        }
        return result;
    }

    @Nullable
    public static ModuleInfo register(ModuleLayer moduleLayer, JarFile jar) {
        Path[] jarPathsArray = new Path[]{ jar.getPath() };
        ModuleFinder finder = ModuleFinder.of(jarPathsArray);

        ModuleReference mr = finder.findAll().stream().findFirst().orElse(null);
        if (mr == null) {
            return null;
        }

        String moduleName = mr.descriptor().name();
        Set<String> classes = findModuleClasses(mr);

        Module module = moduleLayer.findModule(moduleName).orElse(null);

        ModuleInfoImpl moduleInfo = new ModuleInfoImpl(moduleName, module, jar.getPath());
        moduleInfo.getClasses().addAll(classes);

        discoverProviders(Set.of(moduleInfo));

        allModules.put(moduleName, moduleInfo);

        return moduleInfo;
    }

    // To be called by SPL when no layer has this module loaded any longer
    public static void unregister(String moduleName) {
        ModuleInfo moduleInfo = allModules.get(moduleName);
        for (String className : moduleInfo.getClasses()) {
            removeClass(className);
        }
        allModules.remove(moduleName);
    }

    //
    // Private methods
    //

    private static void removeClass(String fqcn) {
        classCache.remove(fqcn);
        classToModule.remove(fqcn);
        for (Entry<String,Set<String>> entry : annoToClasses.entrySet()) {
            entry.getValue().remove(fqcn);
        }
        for (Entry<String,Set<String>> entry : classHierarchy.entrySet()) {
            entry.getValue().remove(fqcn);
        }
        classHierarchy.remove(fqcn);
    }

    private static void ensureInitialProviders() {
        if (!discoverInitialProviders.finished.get()) {
            ensurePathClasses();
            if (discoverInitialProviders.started.compareAndSet(false, true)) {
                discoverProviders(allModules.values());
                discoverInitialProviders.finished.set(true);
            }
            while (!discoverInitialProviders.finished.get()) {
                try {
                    Thread.sleep(THREAD_SLEEP);
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    private static void ensurePathClasses() {
        if (!scanPathClasses.finished.get()) {
            scanPathClasses();
            while (!scanPathClasses.finished.get()) {
                try {
                    Thread.sleep(THREAD_SLEEP);
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    private static void ensureAllClasses() {
        if (!scanSystemClasses.finished.get()) {
            ensurePathClasses();
            scanSystemClasses();
            while (!scanSystemClasses.finished.get()) {
                try {
                    Thread.sleep(THREAD_SLEEP);
                } catch (InterruptedException ignored) {
                }
            }

            ensureAnnotations();
            ensureHierarchy();
        }
    }

    private static void ensureAnnotations() {
        if (!scanAnnotations.finished.get()) {
            scanAnnotations();
            while (!scanAnnotations.finished.get()) {
                try {
                    Thread.sleep(THREAD_SLEEP);
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    private static void ensureHierarchy() {
        if (!scanHierarchy.finished.get()) {
            scanHierarchy();
            while (!scanHierarchy.finished.get()) {
                try {
                    Thread.sleep(THREAD_SLEEP);
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    private static void scanPathClasses() {
        if (scanPathClasses.started.compareAndSet(false, true)) {
            Thread worker = new Thread(() -> {
                Performance.reportBegin("Classes.scanPathClasses");
                try {
                    scanInitialModuleClasses();
                    scanInitialClasspathClasses();
                } catch (Exception ignored) {
                } finally {
                    scanPathClasses.finished.set(true);
                    Performance.reportEnd("Classes.scanPathClasses");
                }
            });
            worker.setName("Path-Scan");
            worker.setDaemon(true);
            worker.start();
        }
    }

    private static void scanSystemClasses() {
        if (scanSystemClasses.started.compareAndSet(false, true)) {
            Thread worker = new Thread(() -> {
                Performance.reportBegin("Classes.scanSystemClasses");
                try {
                    FileSystem jrt = FileSystems.getFileSystem(URI.create("jrt:/"));
                    Files.walk(jrt.getPath("/modules")).forEach(p -> {
                        if (p.toString().endsWith(".class")) {
                            int count = p.getNameCount();
                            if (count > 3) {
                                String moduleName = p.subpath(1, 2).toString();
                                String pkgDir = p.subpath(2, count - 1).toString();
                                String pkgName = pkgDir.replace('/', '.');
                                if (!isExcluded(pkgName)) {
                                    String clsFileName = p.getFileName().toString();
                                    if (!clsFileName.equals("module-info.class")) {
                                        String className = pkgName + "." + clsFileName.substring(0, clsFileName.length() - 6);
                                        ModuleInfo moduleInfo = allModules.get(moduleName);
                                        if (moduleInfo == null) {
                                            Set<String> classes = new HashSet<>();
                                            classes.add(className);
                                            Module module = ModuleLayer.boot().findModule(moduleName).orElse(null);
                                            ModuleInfoImpl newInfo = new ModuleInfoImpl(moduleName, module, null);
                                            newInfo.getClasses().addAll(classes);
                                            newInfo.setFromClasspath(true);
                                            newInfo.setPresentAtBoot(true);
                                            allModules.put(moduleName, newInfo);
                                        } else {
                                            moduleInfo.getClasses().add(className);
                                        }
                                        classToModule.put(className, moduleName);
                                    }
                                }
                            }
                        }
                    });
                } catch (Exception ignored) {
                } finally {
                    scanSystemClasses.finished.set(true);
                    Performance.reportEnd("Classes.scanSystemClasses");
                }
            });
            worker.setName("System-Scan");
            worker.setDaemon(true);
            worker.start();
        }
    }

    private static void scanInitialClasspathClasses() {
        // TODO: If we avoid using ClassPath we can make this more efficient
        classPath = new ClassPath();
        Set<String> cpClasses = classPath.getClasses();
        for (String className : cpClasses) {
            if (isExcluded(className)) {
                continue;
            }
            String moduleName = classPath.getModuleForClass(className);

            if (moduleName == null || moduleName.isEmpty()) {
                //
                // REPORTER.debug("No classpath module cache for " + className);
                Class<?> clazz = loadClass(null, className);
                if (clazz != null) {
                    moduleName = JreUtils.getModuleName(clazz);
                }
            }

            if (moduleName != null && !moduleName.isEmpty()) {
                ModuleInfo moduleInfo = allModules.get(moduleName);
                if (moduleInfo == null) {
                    Path jarPath = classPath.getPathForModule(moduleName);
                    Set<String> classes = new HashSet<>();
                    classes.add(className);
                    ModuleInfoImpl newInfo = new ModuleInfoImpl(moduleName, null, jarPath);
                    newInfo.setFromClasspath(true);
                    newInfo.setPresentAtBoot(true);
                    allModules.put(moduleName, newInfo);
                    moduleInfo = newInfo;
                }
                moduleInfo.getClasses().add(className);
                classToModule.put(className, moduleName);
            }
        }
    }

    private static void scanInitialModuleClasses() {
        if (ClassLibrary.class.getModule().isNamed()) {
            for (Module module : ModuleLayer.boot().modules()) {
                String name = module.getName();
                if (isJreModule(name)) {
                    continue;
                }

                ModuleReference ref = findModuleReference(module);

                Path path = resolvePath(ref);
                Path jarPath = (
                        path != null &&
                        Files.isRegularFile(path) &&
                        path.toString().endsWith(".jar")
                    ) ? path : null;

                Set<String> classes = findModuleClasses(ref);

                ModuleInfoImpl moduleInfo = new ModuleInfoImpl(module.getName(), module, jarPath);
                moduleInfo.setPresentAtBoot(true);

                for (String className : classes) {
                    if (isExcluded(className)) {
                        continue;
                    }
                    classToModule.put(className, module.getName());
                    moduleInfo.getClasses().add(className);
                }

                allModules.put(name, moduleInfo);
            }
        }
    }

    private static void scanAnnotations() {
        if (scanAnnotations.started.compareAndSet(false, true)) {
            Thread worker = new Thread(() -> {
                Performance.reportBegin("Classes.scanAnnotations");
                try {
                    Set<String> candidates = ClassLibrary.getAll();
                    for (String className : candidates) {
                        if (isJrePackage(className) || isExcluded(className)) {
                            continue;
                        }

                        Class<?> candidate;

                        try {
                            candidate = ClassLibrary.classForName(className);
                        } catch (Throwable t) {
                            error(t, GenericMessage.CLASS_LOAD_FAILED, className);
                            continue;
                        }

                        Annotation[] annos = candidate.getAnnotations();
                        for (Annotation anno : annos) {
                            String annoName = anno.annotationType().getName();
                            Set<String> classes = annoToClasses.get(annoName);
                            if (classes == null) {
                                classes = new HashSet<>();
                                annoToClasses.put(annoName, classes);
                            }
                            classes.add(className);
                        }
                    }
                } finally {
                    scanAnnotations.finished.set(true);
                    Performance.reportEnd("Classes.scanAnnotations");
                }
            });
            worker.setName("Annotated-Scan");
            worker.setDaemon(true);
            worker.start();
        }
    }

    private static void scanHierarchy() {
        if (scanHierarchy.started.compareAndSet(false, true)) {
            Thread worker = new Thread(() -> {
                Performance.reportBegin("Classes.scanHierarchy");
                try {
                    for (String className : getAll()) {
                        if (isExcluded(className)) {
                            continue;
                        }
                        List<Class<?>> ancestry = new ArrayList<>();

                        try {
                            Class<?> jvmClass = classForName(className);
                            collectAncestry(jvmClass, ancestry);
                            for (Class<?> superType : ancestry) {
                                classHierarchy.computeIfAbsent(superType.getName(), key -> ConcurrentHashMap.newKeySet()).add(className);
                            }
                        } catch (ClassNotFoundException ignored) {
                        }
                    }
                } finally {
                    scanHierarchy.finished.set(true);
                    Performance.reportEnd("Classes.scanHierarchy");
                }
            });
            worker.setName("Hierarchy-Scan");
            worker.setDaemon(true);
            worker.start();
        }
    }

    private static void discoverProviders(Collection<ModuleInfo> modules) {
        for (ModuleInfo moduleInfo : modules) {
            for (String fqcn : moduleInfo.getClasses()) {
                if (isJrePackage(fqcn) || isExcluded(fqcn)) {
                    continue;
                }
                if (moduleInfo.getProviders() != null && moduleInfo.getProviders().contains(fqcn)) {
                    continue;
                }
                try {
                    Module module = moduleInfo.getModule();
                    Class<?> clazz = loadClass(module, fqcn);

                    // verify class is a concrete ServiceProvider implementation
                    if (clazz != null
                            && ServiceProvider.class.isAssignableFrom(clazz)
                            && !clazz.isInterface()
                            && !java.lang.reflect.Modifier.isAbstract(clazz.getModifiers())) {

                        if (moduleInfo.getProviders() == null) {
                            ((ModuleInfoImpl)moduleInfo).providers = new ConcurrentSkipListSet<>();
                        }
                        moduleInfo.getProviders().add(fqcn);
                        classCache.put(fqcn, clazz);
                    }
                } catch (Exception ignored) {
                }
            }
        }
    }

    //
    //
    //

    private static void collectAncestry(Class<?> type, List<Class<?>> collected) {
        if (type == null || type == Object.class) return;

        // Collect all interfaces recursively
        for (Class<?> iface : type.getInterfaces()) {
            collected.add(iface);
            collectAncestry(iface, collected);
        }

        // Collect superclass recursively
        Class<?> superClass = type.getSuperclass();
        if (superClass != null && superClass != Object.class) {
            collected.add(superClass);
            collectAncestry(superClass, collected);
        }
    }

    @Nullable
    private static Class<?> loadClass(Module module, String className) {
        Class<?> clazz = classCache.get(className);
        if (clazz != null) {
            return clazz;
        }
        ClassLoader cl = JreUtils.getEffectiveClassLoader();
        try {
            clazz = module == null
                ? Class.forName(className, false, cl)
                : Class.forName(module, className);
            classCache.put(className, clazz);
            return clazz;
        } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
        } catch (Exception ignored) {
        }
        try {
            // Fallback to caller classloader (covers test runner frameworks)
            clazz = Class.forName(className, false, ClassLibrary.class.getClassLoader());
            classCache.put(className, clazz);
            return clazz;
        } catch (NoClassDefFoundError | ClassNotFoundException ignored) {
        } catch (Exception ignored) {
        }
        return null;
    }

    @NonNull
    private static Set<String> findModuleClasses(ModuleReference ref) {
        Set<String> classes = new LinkedHashSet<>();
        if (ref != null) {
            String moduleName = ref.descriptor().name();
            try (ModuleReader reader = ref.open()) {
                reader.list()
                        .filter(entry -> entry.endsWith(".class") && !entry.equals("module-info.class"))
                        .map(entry -> entry.substring(0, entry.length() - ".class".length()).replace('/', '.'))
                        .filter(entry -> !isExcluded(entry))
                        .forEach(classes::add);
            } catch (IOException e) {
                ref.location().ifPresent(uri -> {
                    try {
                        Path path = Path.of(uri);
                        if (Files.isRegularFile(path) && path.toString().endsWith(".jar")) {
                            try (JarFile jar = JarFile.open(path)) {
                                jar.getClassNames().stream().
                                        filter(className -> !isExcluded(className))
                                        .forEach(classes::add);
                            }
                        } else if (Files.isDirectory(path)) {
                            try (var stream = Files.walk(path)) {
                                stream.filter(Files::isRegularFile)
                                        .map(p -> path.relativize(p).toString().replace(File.separatorChar, '/'))
                                        .filter(name -> name.endsWith(".class") && !name.equals("module-info.class"))
                                        .map(name -> name.substring(0, name.length() - ".class".length()).replace('/', '.'))
                                        .filter(className -> !isExcluded(className))
                                        .forEach(classes::add);
                            }
                        }
                    } catch (IOException ignored) {
                        // If location isn't readable either, leave classes as-is
                    }
                });
            }

            for (String className : classes) {
                classToModule.put(className, moduleName);
            }
        }
        return classes;
    }

    @Nullable
    private static ModuleReference findModuleReference(Module module) {
        ModuleLayer layer = module.getLayer();
        if (layer != null) {
            var resolved = layer.configuration().findModule(module.getName());
            if (resolved.isPresent()) {
                return resolved.get().reference();
            }
        }
        return ModuleFinder.ofSystem().find(module.getName()).orElse(null);
    }

    @Nullable
    private static Path resolvePath(ModuleReference ref) {
        return ref.location().map(uri -> {
            UriScheme scheme = UriScheme.of(uri);
            if (scheme == UriScheme.FILE) {
                return Path.of(uri);
            } else if (scheme == UriScheme.JRT) {
                FileSystem jrtFs = FileSystems.getFileSystem(URI.create("jrt:/"));
                // jrt:/<module-name> -> strip leading slash for getPath(...)
                String rawPath = uri.getRawPath();
                if (rawPath != null && !rawPath.isEmpty()) {
                    String relPath = rawPath.startsWith("/") ? rawPath.substring(1) : rawPath;
                    return jrtFs.getPath(relPath);
                }
                return (Path) jrtFs.getPath("modules", ref.descriptor().name());
            } else {
                return (Path)null;
            }
        }).orElse(null);
    }

    private static boolean isJreModule(String name) {
        if (name == null) {
            throw new UnexpectedNullValueException("name");
        }
        return name.startsWith("java.") ||
               name.startsWith("jdk.");
    }

    private static boolean isJrePackage(String name) {
        if (name == null) {
            throw new UnexpectedNullValueException("name");
        }
        return name.startsWith("java.")
            || name.startsWith("javax.")
            || name.startsWith("jdk.")
            || name.startsWith("netscape.javascript")
            || name.startsWith("org.ietf.jgss")
            || name.startsWith("org.w3c.dom.")
            || name.startsWith("org.xml.sax.");
    }

    protected static boolean isExcluded(String classOrPkgName) {
        String name = classOrPkgName + ".";
        for (String prefix : IGNORE) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static void error(Throwable t, LocalizableMessage message, Object... details) {
        Class<?> tc = t.getClass();
        if (tc != ClassNotFoundException.class && tc != NoClassDefFoundError.class) {
            REPORTER.error(t, message, details);
        }
    }

    //
    //
    //

    private static class ScanTask {
        final AtomicBoolean started = new AtomicBoolean();
        final AtomicBoolean finished = new AtomicBoolean();
    }

    //
    //
    //

    public static class ModuleInfoImpl implements ModuleInfo {
        private final Module module;
        private final String name;

        @NonNull
        private final Set<String> classes = new ConcurrentSkipListSet<>();

        private Set<String> providers;
        private final Path jarPath;

        private boolean isFromClasspath;
        private boolean presentAtBoot;

        public ModuleInfoImpl(String name, Module module, Path jarPath) {
            this.name = name;
            this.module = module;
            this.jarPath = jarPath;
        }

        @Nullable
        public Module getModule() {
            return module;
        }

        @Nullable
        public String getName() {
            return name;
        }

        @NonNull
        public Set<String> getClasses() {
            return classes;
        }

        @Nullable
        public Set<String> getProviders() {
            return providers;
        }

        public boolean isFromClasspath() {
            return isFromClasspath;
        }

        public void setFromClasspath(boolean v) {
            isFromClasspath = v;
        }

        public boolean presentAtBoot() {
            return presentAtBoot;
        }

        public void setPresentAtBoot(boolean v) {
            presentAtBoot = v;
        }

        @Nullable
        public Path getJarPath() {
            return jarPath;
        }

        @Override
        public int hashCode() {
            // TODO: Do these methods need to care about module version?
            // Only one version of a module can be loaded at a time.
            return Objects.hash(name);
        }

        @Override
        public boolean equals(Object obj) {
            // TODO: use module version too?
            if (!(obj instanceof ModuleInfoImpl other)) {
                return false;
            }
            return module.getName().equals(other.name);
        }

        @NonNull
        @Override
        public String toString() {
            // TODO: use module version too?
            return "Module " + name;
        }
    }
}
