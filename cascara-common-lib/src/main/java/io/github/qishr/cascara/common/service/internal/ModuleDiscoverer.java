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

package io.github.qishr.cascara.common.service.internal;

import java.io.File;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReader;
import java.lang.module.ModuleReference;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import io.github.qishr.cascara.common.text.StringUtils;
import io.github.qishr.cascara.common.type.TypeConfig;
import io.github.qishr.cascara.common.util.ClassPath;
import io.github.qishr.cascara.common.util.ModulePath;
import io.github.qishr.cascara.common.util.ModulePath.DiscoveredModule;

public class ModuleDiscoverer {

    public static Set<DiscoveredModule> discoverModulesAndClasses() {

        Set<String> excludePackages = TypeConfig.get().getIgnore();

        Set<DiscoveredModule> modules = new LinkedHashSet<>();

        ModulePath modulePath = new ModulePath(null, excludePackages);
        modules.addAll(modulePath.getDiscoveredModules());

        // 1. Discover modules already loaded in the boot layer (e.g., from a jlink runtime image)
        for (Module module : ModuleLayer.boot().modules()) {
            String name = module.getName();
            if (isJreModule(name)) {
                continue;
            }

            Path jarPath = resolveJarPath(module);

            Set<String> classes = findModuleClasses(module).stream().filter(n -> isExcluded(excludePackages, n)).collect(Collectors.toSet());
            modules.add(new DiscoveredModule(name, classes, jarPath));
        }

        // 2. Discover non-modular classpath entries if java.class.path is present
        Set<Path> modulePathSet = StringUtils.parsePathSet(System.getProperty("jdk.module.path"));
        Set<Path> classPathSet = StringUtils.parsePathSet(System.getProperty("java.class.path"));
        classPathSet.removeAll(modulePathSet);

        if (!classPathSet.isEmpty()) {
            ClassPath classPath = new ClassPath(classPathSet, excludePackages);
            modules.addAll(classPath.getDiscoveredModules());
        }

        return modules;
    }

    private static boolean isJreModule(String name) {
        return name.startsWith("java.") ||
               name.startsWith("jdk.");
    }

    private static Set<String> findModuleClasses(Module module) {
        Set<String> classes = new LinkedHashSet<>();
        String name = module.getName();

        ModuleFinder.ofSystem().find(name).ifPresent(ref -> {
            try (ModuleReader reader = ref.open()) {
                reader.list().forEach(entry -> {
                    if (entry.endsWith(".class") && !entry.equals("module-info.class")) {
                        String className = entry
                                .substring(0, entry.length() - ".class".length())
                                .replace('/', '.');
                        classes.add(className);
                    }
                });
            } catch (Throwable ignored) {}
        });

        return classes;
    }

    protected static boolean isExcluded(Set<String> excludePrefixes, String classOrPkgName) {
        String name = classOrPkgName + ".";
        if (excludePrefixes != null) {
            for (String prefix : excludePrefixes) {
                if (name.startsWith(prefix)) {
                    return true;
                }
            }
        }
        return false;
    }

    @SuppressWarnings("null")
    private static Path resolveJarPath(Module module) {
        return ModuleFinder.ofSystem()
            .find(module.getName())
            .flatMap(ModuleReference::location)
            .map(uri -> {
                String scheme = uri.getScheme();
                if ("file".equalsIgnoreCase(scheme)) {
                    return Path.of(uri);
                }
                // if ("jrt".equalsIgnoreCase(scheme)) {
                //     // try {
                //         FileSystem jrtFs = FileSystems.getFileSystem(URI.create("jrt:/"));
                //         // jrt:/<module-name> -> strip leading slash for getPath(...)
                //         String rawPath = uri.getRawPath();
                //         if (rawPath != null && !rawPath.isEmpty()) {
                //             String relPath = rawPath.startsWith("/") ? rawPath.substring(1) : rawPath;
                //             return jrtFs.getPath(relPath);
                //         }
                //         return jrtFs.getPath("modules", module.getName());
                //     // THis isn't thrown so can't be caught
                //     // } catch (IOException e) {
                //     //     throw new UncheckedIOException("Failed to access jrt filesystem for " + module.getName(), e);
                //     // }
                // }
                return null;
            })
            .orElse(null);
    }

    // private static Set<Path> pathSet(String paths) {
    //     Set<Path> pathSet = new HashSet<>();
    //     if (paths != null) {
    //         String[] pathStrings = paths.split(File.pathSeparator, -1);
    //         for (String pathString : pathStrings) {
    //             pathSet.add(Path.of(pathString).toAbsolutePath());
    //         }
    //     }
    //     return pathSet;
    // }
}
