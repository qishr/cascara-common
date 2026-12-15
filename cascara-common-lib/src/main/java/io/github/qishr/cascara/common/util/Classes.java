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

package io.github.qishr.cascara.common.util;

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
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.qishr.cascara.common.annotation.Experimental;
import io.github.qishr.cascara.common.annotation.NonNull;
import io.github.qishr.cascara.common.diagnostic.Diagnostic.Level;
import io.github.qishr.cascara.common.diagnostic.format.PlainLogFormatter;
import io.github.qishr.cascara.common.exception.UnexpectedNullValueException;
import io.github.qishr.cascara.common.service.ServiceProvider;
import io.github.qishr.cascara.common.service.SplConfig;
import io.github.qishr.cascara.common.type.TypeConfig;
import io.github.qishr.cascara.common.util.ModulePath.DiscoveredModule;
import io.github.qishr.cascara.common.util.internal.Performance;

@Experimental
public final class Classes {
    private static final int THREAD_SLEEP = 200;
    private static final Set<String> EXCLUDED = TypeConfig.get().getIgnore();
    private static ClassPath classPath;
    private static Instant timestamp = Instant.now();

    private static boolean discoveredInitialModuleClasses;
    private static boolean discoveredInitialClasspathClasses;
    private static boolean discoveredInitialProviders;

    private static Map<String,DiscoveredModule> allModules;
    private static Map<String,Class<?>> classCache = new ConcurrentHashMap<>();
    private static Map<String,String> classToModule = new ConcurrentHashMap<>();

    private static AtomicBoolean startedDiscoveringSystemClasses = new AtomicBoolean();
    private static AtomicBoolean finishedDiscoveringSystemClasses = new AtomicBoolean();


    private Classes (){}

    @SuppressWarnings("null")
    @NonNull
    public static Instant getTimestamp() {
        return timestamp;
    }

    //
    //
    //

    public static DiscoveredModule moduleForClass(String className) {
        ensureAllClasses();

        String moduleName = classToModule.get(className);
        if (moduleName == null) {
            // TODO
            // Class<?> clazz = classForName(className);
            Class<?> clazz = classCache.get(className);

            if (clazz == null || !clazz.getModule().isNamed()) {
                // System.out.println("No module for " + className);
                return null;
            }

            moduleName = clazz.getModule().getName();
            classToModule.put(className, moduleName);

        }
        DiscoveredModule dm = allModules.get(moduleName);
        if (dm == null) {
            System.out.println("No dm for " + className);
            return null;
        }
        return dm;
    }

    // TODO: Replace all Class.forName calls with this
    public static Class<?> classForName(String className) {
        ensureAllClasses();
        Class<?> clazz = classCache.get(className);
        if (clazz == null) {
            DiscoveredModule dm = moduleForClass(className);
            if (dm != null) {
                clazz = loadClass(dm.getModule(), className);
                if (clazz != null) {
                    classCache.put(className, clazz);
                }
            } else {
                clazz = loadClass(null, className);
                if (clazz != null) {
                    classCache.put(className, clazz);
                }
            }
        }
        return clazz;
    }

    public static Set<String> getInitialProviders() {
        if (!discoveredInitialProviders) {
            ensureInitialClasses();
            discoverProviders(allModules.values());
        }
        Set<String> result = new HashSet<>();
        for (DiscoveredModule dm : allModules.values()) {
            if (dm.presentAtBoot()) {
                Set<String> providers = dm.getProviders();
                if (providers != null) {
                    result.addAll(dm.getProviders());
                }
            }
        }
        return result;
    }

    public static DiscoveredModule register(ModuleLayer moduleLayer, JarFile jar) {
        // TODO: Try/catch

        Path[] jarPathsArray = new Path[]{ jar.getPath() };
        ModuleFinder finder = ModuleFinder.of(jarPathsArray);

        // System.out.println("Debug: Jar path = " + jar.getPath());
        // System.out.println("Debug: Jar absolute path = " + jar.getPath().toAbsolutePath());

        ModuleReference mr = finder.findAll().stream().findFirst().orElse(null);
        if (mr == null) {
            // System.out.println("Debug: no ref ");
            return null;
        }

        String moduleName = mr.descriptor().name();
        Set<String> classes = findModuleClasses(mr);
        // System.out.println("Debug: moduleNam = " + moduleName);
        // System.out.println("Debug: classes = " + classes.size());

        Module module = moduleLayer.findModule(moduleName).orElse(null);

        DiscoveredModule dm = new DiscoveredModule(moduleName, module, jar.getPath());
        dm.getClasses().addAll(classes);

        discoverProviders(Set.of(dm));

        allModules.put(moduleName, dm);

        return dm;
    }

    // To be called by SPL when no layer has this module loaded any longer
    public static void unregisterModule(String moduleName) {
        DiscoveredModule dm = allModules.get(moduleName);
        for (String className : dm.getClasses()) {
            classCache.remove(className);
            classToModule.remove(className);
        }
        allModules.remove(moduleName);
    }

    public static Set<String> getAll() {
        ensureAllClasses();
        Set<String> result = new HashSet<>();
        for (DiscoveredModule dm : allModules.values()) {
            Set<String> classes = dm.getClasses();
            if (classes != null) {
                result.addAll(classes);
            }
        }
        return result;
    }

    public static Path getJarPath(String className) {
        ensureInitialClasses();
        DiscoveredModule module = moduleForClass(className);
        return module == null
            ? null
            : module.getJarPath();
    }

    //
    // Private methods
    //

    private static void ensureAllClasses() {
        ensureInitialClasses();
        if (!finishedDiscoveringSystemClasses.get()) {
            discoverSystemClasses();
            while (!finishedDiscoveringSystemClasses.get()) {
                try {
                    Thread.sleep(THREAD_SLEEP);
                } catch (InterruptedException ignore) {
                }
            }
        }
    }

    private static void ensureInitialClasses() {
        if (allModules == null) {
            allModules = new ConcurrentHashMap<>();
        }

        if (!discoveredInitialModuleClasses) {
            discoverInitialModuleClasses();
        }
        if (!discoveredInitialClasspathClasses) {
            discoverInitialClasspathClasses();
        }

        // TODO:
        //     - Class hierarchy

        Annotated.discover();
    }

    private static void discoverSystemClasses() {
        if (startedDiscoveringSystemClasses.compareAndSet(false, true)) {
            Thread worker = new Thread(() -> {
                Performance.reportBegin("Classes.discoverSystemClasses");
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
                                        DiscoveredModule dm = allModules.get(moduleName);
                                        if (dm == null) {
                                            Set<String> classes = new HashSet<>();
                                            classes.add(className);
                                            Module module = ModuleLayer.boot().findModule(moduleName).orElse(null);
                                            classToModule.put(className, moduleName);
                                            dm = new DiscoveredModule(moduleName, module, null);
                                            dm.getClasses().addAll(classes);
                                            dm.setFromClasspath(true);
                                            dm.setPresentAtBoot(true);
                                            allModules.put(moduleName, dm);
                                        } else {
                                            dm.getClasses().add(className);
                                        }
                                    }
                                }
                            }
                        }
                    });
                } catch (Exception e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                } finally {
                    finishedDiscoveringSystemClasses.set(true);
                    Performance.reportEnd("Classes.discoverSystemClasses");
                }
            });
            worker.setName("System-Disco");
            worker.setDaemon(true);
            worker.start();
        }
    }

    private static void discoverInitialClasspathClasses() {
        // TODO: This could be more efficient
        // We will need to have the module name and preferable the full DiscoveredModule
        // and set dm.setFromClasspath

        classPath = new ClassPath();

        Set<String> cpClasses = classPath.getClasses();
        for (String className : cpClasses) {
            String moduleName = classPath.getModuleForClass(className);


            // System.out.println("  m: " + moduleName + " c: " + className);

            if (moduleName != null) {
                DiscoveredModule dm = allModules.get(moduleName);
                if (dm == null) {
                    Path jarPath = classPath.getPathForModule(moduleName);
                    Set<String> classes = new HashSet<>();
                    classes.add(className);
                    dm = new DiscoveredModule(moduleName, null, jarPath);
                    // dm.getClasses().addAll(cpClasses);
                    dm.setFromClasspath(true);
                    dm.setPresentAtBoot(true);
                    allModules.put(moduleName, dm);
                // } else {
                //     dm.getClasses().add(className);
                }
                dm.getClasses().add(className);
                if (moduleName != null) {
                    classToModule.put(className, moduleName);
                }
            }
        }
        discoveredInitialClasspathClasses = true;
    }

    private static void discoverInitialModuleClasses() {
        if (Classes.class.getModule().isNamed()) {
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

                for (String className : classes) {
                    classToModule.put(className, module.getName());
                }

                DiscoveredModule dm = new DiscoveredModule(module.getName(), module, jarPath);
                dm.getClasses().addAll(classes);
                dm.setPresentAtBoot(true);
                allModules.put(name, dm);
            }
        }
        discoveredInitialModuleClasses = true;
    }

    private static Class<?> loadClass(Module module, String className) {
        try {
            Class<?> clazz = module == null
                ? Class.forName(className, false, ClassLoader.getSystemClassLoader())
                : Class.forName(module, className);
            return clazz;
        // } catch (ClassNotFoundException | NoClassDefFoundError e) {
        //     loadFailed(e, "  Class not found", module, className);
        //     return null;
        } catch (ClassNotFoundException e) {
            loadFailed(e, "  Class not found", module, className);
            return null;
        } catch (NoClassDefFoundError e) {
            loadFailed(e, "  No class def found", module, className);
            return null;
        } catch (Exception e) {
            loadFailed(e, "  Error", module, className);
            return null;
        }
    }

    private static void loadFailed(Throwable cause, String message, Module module, String className) {
        // TODO
        StringBuilder sb = new StringBuilder()
            .append(message)
            .append(": loadClass failed for \"")
            .append(className)
            .append("\"");

        if (module != null) {
            sb.append(" in module ");
            sb.append(module.getName());
        }

        sb.append(": ");
        sb.append(cause.getClass().getName());

        // if (true) {
        //     sb.append(": \n");
        //     sb.append(cause.getClass().getName());
        //     sb.append(": ");
        //     sb.append(cause.getMessage());
        //     sb.append("\n");

        //     sb.append(new PlainLogFormatter().formatStackTrace(
        //         Level.ERROR, cause.getStackTrace(), null
        //     ));
        // }

        sb.append("\n");

        System.err.println(sb);
    }

    private static void discoverProviders(Collection<DiscoveredModule> modules) { //, boolean initialProvidersOnly) {
        for (DiscoveredModule dm : modules) {

            // System.out.println("Discovering providers in " + dm.getName());

            if (SplConfig.get().isScanClassesEnabled()) {
                for (String className : dm.getClasses()) {
                    if (isJrePackage(className) || isExcluded(className)) {
                        continue;
                    }
                    if (dm.getProviders() != null && dm.getProviders().contains(className)) {
                        continue;
                    }
                    try {
                        Module module = dm.getModule();
                        Class<?> clazz = loadClass(module, className);

                        // MUST verify class is a concrete ServiceProvider implementation
                        if (clazz != null
                                && ServiceProvider.class.isAssignableFrom(clazz)
                                && !clazz.isInterface()
                                && !java.lang.reflect.Modifier.isAbstract(clazz.getModifiers())) {

                            if (dm.getProviders() == null) {
                                // TODO: Improve this
                                dm.setProviders();
                            }
                            dm.getProviders().add(className);

                            classCache.put(className, clazz);

                            // System.out.println("  Provider " + className);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        // TODO
                    }
                }
            } else {
                // TODO: Read provides
                // ref.descriptor().provides().forEach(p -> classes.addAll(p.providers()));
                System.out.println("TODO: read provides");
            }
        }
        discoveredInitialProviders = true;
    }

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
                // throw new IllegalStateException("Failed to read module entries for " + moduleName, e);
                // System.out.println("Failed to read module entries for " + moduleName);
                // System.out.println("Debug ref location = " + ref.location().orElse(null));
                // System.out.println("Debug ref NameAndVersion = " + ref.descriptor().toNameAndVersion());

                ref.location().ifPresent(uri -> {
                    try {
                        Path path = Path.of(uri);
                        if (Files.isRegularFile(path) && path.toString().endsWith(".jar")) {

                            System.out.println("Using JAR: " + path);

                            try (JarFile jar = JarFile.open(path)) {
                                jar.getClassNames().stream().
                                        filter(className -> !isExcluded(className))
                                        .forEach(classes::add);

                                // jar.stream()
                                //         .map(JarEntry::getName)
                                //         .filter(name -> name.endsWith(".class") && !name.equals("module-info.class"))
                                //         .map(name -> name.substring(0, name.length() - ".class".length()).replace('/', '.'))
                                //         .filter(className -> !isExcluded(className))
                                //         .forEach(classes::add);
                            }
                        } else if (Files.isDirectory(path)) {

                            System.out.println("Scanning files: " + path);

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
                        // If location isn't readable either, leave classes as-is or handle separately
                    }
                });
            }

            for (String className : classes) {
                classToModule.put(className, moduleName);
            }
        }

        return classes;
    }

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
        for (String prefix : EXCLUDED) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static void error(Throwable t, String className) {
        // TODO: No system output
        Class<?> tc = t.getClass();
        if (tc != ClassNotFoundException.class && tc != NoClassDefFoundError.class) {
            System.err.println(className + ": " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    //
    //
    //

    public static class Annotated {

        // TODO Thread safety

        private static Map<String,Set<String>> annoToClasses = null;

        private static AtomicBoolean startedDiscovering = new AtomicBoolean();
        private static AtomicBoolean finishedDiscovering = new AtomicBoolean();

        public static Set<String> with(Class<? extends Annotation> annotation) {
            return with(annotation.getName());
        }

        @SuppressWarnings("null")
        @NonNull
        public static Set<String> with(String annotation) {
            if (!startedDiscovering.get()) {
                discover();
            }

            while (!finishedDiscovering.get()) {
                try {
                    Thread.sleep(THREAD_SLEEP);
                } catch (InterruptedException ignore) {
                }
            }

            Set<String> classes = annoToClasses.get(annotation);
            return classes == null
                ? Set.of()
                : classes;
        }

        static void discover() {
            if (startedDiscovering.compareAndSet(false, true)) {
                Thread worker = new Thread(() -> {
                    Performance.reportBegin("Classes.Annotated.discover");
                    try {
                        Map<String,Set<String>> map = new HashMap<>();
                        Set<String> candidates = Classes.getAll();
                        for (String className : candidates) {
                            if (isJrePackage(className) || isExcluded(className)) {
                                continue;
                            }

                            Class<?> candidate;

                            try {
                                candidate = Classes.classForName(className);
                            } catch (Throwable t) {
                                error(t, className);
                                continue;
                            }

                            if (candidate == null) {
                                continue;
                            }

                            Annotation[] annos = candidate.getAnnotations();
                            for (Annotation anno : annos) {
                                String annoName = anno.annotationType().getName();
                                Set<String> classes = map.get(annoName);
                                if (classes == null) {
                                    classes = new HashSet<>();
                                    map.put(annoName, classes);
                                }
                                classes.add(className);
                            }
                        }
                        annoToClasses = map;
                        timestamp = Instant.now();
                    } finally {
                        finishedDiscovering.set(true);
                        Performance.reportEnd("Classes.Annotated.discover");
                    }
                });
                worker.setName("Annotated-Disco");
                worker.setDaemon(true);
                worker.start();
            }
        }
    }
}
