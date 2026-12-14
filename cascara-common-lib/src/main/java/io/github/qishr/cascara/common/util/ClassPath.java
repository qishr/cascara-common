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

import java.io.IOException;
import java.lang.module.ModuleDescriptor;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import io.github.qishr.cascara.common.text.StringUtils;
import io.github.qishr.cascara.common.util.ModulePath.DiscoveredModule;
import io.github.qishr.cascara.common.util.internal.AbstractClassFinder;
import io.github.qishr.cascara.common.util.internal.Performance;

public final class ClassPath extends AbstractClassFinder {
    private static final String PATHS = System.getProperty("java.class.path");

    /// Constructs a new `ClassPath` using the class path argument supplied to the JVM.
    public ClassPath() {
        this(StringUtils.parsePathSet(PATHS));
    }

    /// Constructs a new `ClassPath` using the supplied class path string.
    /// @param classPath A string containing elements of the class path.
    ///    The elements of a class path can be directories, JAR files, or ZIP archives to search for class files.
    ///    On Windows, semicolons (;) separate path elements in this list; on other platforms it is a colon (:).
    public ClassPath(String classPath) {
        this(StringUtils.parsePathSet(classPath));
    }

    /// Constructs a new `ClassPath` using the supplied set of paths.
    /// @param classPaths A set of paths specifying class path elements.
    ///    The elements of this set can be directories, JAR files, or ZIP archives to search for class files.
    public ClassPath(Set<Path> classPaths) {
        this(classPaths, null);
    }

    /// Constructs a new `ClassPath` using the supplied set of paths.
    /// @param classPaths A set of paths specifying class path elements.
    ///    The elements of this set can be directories, JAR files, or ZIP archives to search for class files.
    /// @param exclude A set of fully qualified class names to exclude.
    public ClassPath(Set<Path> classPaths, Set<String> exclude) {
        this.excluded = exclude;
        loadClassPath(classPaths);
    }

    public Set<String> getClasses() {
        return super.getClasses();
    }

    public boolean containsClass(String className) {
        return super.containsClass(className);
    }

    public Set<DiscoveredModule> getDiscoveredModules() {
        return super.getDiscoveredModules();
    }


    public Set<String> getModuleNames() {
        return discoveredModules.keySet()
            .stream()
            .filter(s -> !s.equals("UNNAMED"))
            .collect(Collectors.toSet());
    }

    public ModuleDescriptor getDescriptor(String moduleName) {
        return descriptors.get(moduleName);
    }

    public Path getPathForModule(String moduleName) {
        DiscoveredModule mod;
        if (moduleName == null) {
            mod = discoveredModules.get(DiscoveredModule.UNNAMED);
        } else {
            mod = discoveredModules.get(moduleName);
        }
        if (mod == null) {
            throw new IllegalArgumentException("No module named " + moduleName);
        }
        return mod.getJarPath();
    }

    public String getModuleForClass(String className) {
        return classToModule.get(className);
    }

    public boolean containsModule(String moduleName) {
        return discoveredModules.keySet().contains(moduleName);
    }

    //
    // Private Methods
    //

    private void loadClassPath(Set<Path> classPaths) {
        Performance.reportBegin("ClassPath.loadClassPath");

        classToModule = new HashMap<>();

        if (classPaths == null || classPaths.isEmpty()) {
            classPaths = new HashSet<>();
            if (PATHS != null) {
                classPaths.addAll(StringUtils.parsePathSet(PATHS));
            }
        }

        for (Path path : classPaths) {
            if (!Files.exists(path)) {
                continue;
            }
            String moduleName = "";
            if (Files.isDirectory(path)) {
                moduleName = scanDirectory(path, moduleName);
            } else if (path.toString().toLowerCase().endsWith(DOT_JAR)) {
                moduleName = scanJar(path, moduleName);
            }
        }

        Performance.reportEnd("ClassPath.loadClassPath");
    }

    protected String scanDirectoryUrl(Path directory, URL[] urls, String moduleName) {
        // TODO: Why not this...
        // ClassLoader cl = JreUtils.getEffectiveClassLoader();
        // Enumeration<URL> roots = cl.getResources("");
        // while (roots.hasMoreElements()) {
        //     URL root = roots.nextElement();
        //     if ("file".equals(root.getProtocol())) {
        //         Path dirPath = Path.of(root.toURI());
        //         if (Files.isDirectory(dirPath)) {
        //             scanDirectory(dirPath, "", classNames);
        //         }
        //     }
        // }

        try (URLClassLoader classLoader = new URLClassLoader(urls)) {
            try(Stream<Path> classFiles = Files.walk(directory)) {
                Set<String> discovered = new HashSet<>();
                for (Path classFile : classFiles.toList()) {
                    if (classFile.toString().endsWith(DOT_CLASS)) {
                        moduleName = scanClassFile(directory, classFile, classLoader, moduleName, discovered);
                    }
                }
                register(discovered, moduleName, null);
            }
        } catch (IOException e) {
            error(e);
        }
        return moduleName;
    }
}
