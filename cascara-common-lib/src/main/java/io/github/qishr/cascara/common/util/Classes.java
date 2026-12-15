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

import java.lang.annotation.Annotation;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import io.github.qishr.cascara.common.annotation.NonNull;
import io.github.qishr.cascara.common.util.internal.ClassLibrary;

public final class Classes {
    public static ModuleInfo moduleForClass(String className) {
        return ClassLibrary.moduleForClass(className);
    }

    @NonNull
    public static Class<?> classForName(String className) throws ClassNotFoundException {
        return ClassLibrary.classForName(className);
    }

    public static Set<String> getAll() {
        return ClassLibrary.getAll();
    }

    public static Set<String> annotatedWith(Class<? extends Annotation> annotation) {
        return ClassLibrary.classesAnnotatedWith(annotation);
    }

    public static List<String> getSubclasses(String className) {
        return ClassLibrary.getSubclasses(className);
    }

    public static interface ModuleInfo {
        static final String UNNAMED = "UNNAMED";
        String getName();
        Module getModule();
        Set<String> getClasses();
        Set<String> getProviders();
        Path getJarPath();
        boolean isFromClasspath();
        boolean presentAtBoot();
        int hashCode();
        boolean equals(Object obj);
    }
}
