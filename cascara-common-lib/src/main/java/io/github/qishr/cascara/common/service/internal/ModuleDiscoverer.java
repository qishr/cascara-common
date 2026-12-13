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

import java.io.IOException;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReader;
import java.lang.module.ModuleReference;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

import io.github.qishr.cascara.common.service.SplConfig;
import io.github.qishr.cascara.common.text.StringUtils;
import io.github.qishr.cascara.common.type.TypeConfig;
import io.github.qishr.cascara.common.util.ClassPath;
import io.github.qishr.cascara.common.util.UriScheme;
import io.github.qishr.cascara.common.util.ModulePath.DiscoveredModule;

public class ModuleDiscoverer {
    private static final Set<String> excludePrefixes = TypeConfig.get().getIgnore();

    public static Set<DiscoveredModule> discoverModulesAndClasses() {
        Set<DiscoveredModule> modules = new LinkedHashSet<>();

        // 1. Modules already loaded in the boot layer
        for (Module module : ModuleLayer.boot().modules()) {
            String name = module.getName();
            if (isJreModule(name)) {
                continue;
            }

            ModuleReference ref = findModuleReference(module);

            Path path = resolvePath(ref);
            Path jarPath = (
                    Files.isRegularFile(path) &&
                    path.toString().endsWith(".jar")
                ) ? path : null;

            Set<String> classes = findModuleClasses(ref);
            modules.add(new DiscoveredModule(name, classes, jarPath));
        }

        // 2. Classpath entries not already covered by the module path
        Set<Path> modulePathSet = StringUtils.parsePathSet(System.getProperty("jdk.module.path"));
        Set<Path> classPathSet = StringUtils.parsePathSet(System.getProperty("java.class.path"));
        classPathSet.removeAll(modulePathSet);

        if (!classPathSet.isEmpty()) {
            // TODO: Use SplConfig.get().isScanClassesEnabled() to decide if
            // we do a full class scan here or just look at the services files
            ClassPath classPath = new ClassPath(classPathSet, excludePrefixes);
            modules.addAll(classPath.getDiscoveredModules());
        }

        return modules;
    }

    private static Set<String> findModuleClasses(ModuleReference ref) {
        Set<String> classes = new LinkedHashSet<>();

        if (ref != null) {

            if (SplConfig.get().isScanClassesEnabled()) {
                try (ModuleReader reader = ref.open()) {
                    reader.list()
                            .filter(entry -> entry.endsWith(".class") && !entry.equals("module-info.class"))
                            .map(entry -> entry.substring(0, entry.length() - ".class".length()).replace('/', '.'))
                            .filter(entry -> !isExcluded(entry))
                            .forEach(classes::add);
                } catch (IOException e) {
                    throw new IllegalStateException("Failed to read module entries for " + ref.descriptor().name(), e);
                }
            } else {
                ref.descriptor().provides().forEach(p -> classes.addAll(p.providers()));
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
        return name.startsWith("java.") ||
               name.startsWith("jdk.");
    }

    protected static boolean isExcluded(String classOrPkgName) {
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
}
