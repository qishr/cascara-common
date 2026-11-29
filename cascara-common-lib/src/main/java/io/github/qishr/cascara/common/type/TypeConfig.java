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

package io.github.qishr.cascara.common.type;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import io.github.qishr.cascara.common.annotation.ConfigExtends;
import io.github.qishr.cascara.common.annotation.ConfigNamespace;
import io.github.qishr.cascara.common.annotation.ConfigSetting;
import io.github.qishr.cascara.common.annotation.ConfigSetting.Op;
import io.github.qishr.cascara.common.annotation.NonNull;
import io.github.qishr.cascara.common.annotation.Nullable;
import io.github.qishr.cascara.common.util.Cascara;
import io.github.qishr.cascara.common.util.Config;

@ConfigExtends(Cascara.class)
@ConfigNamespace("cascara.type")
public class TypeConfig extends Config {
    @NonNull
    @ConfigSetting()
    private Map<String,String> mapping = Objects.requireNonNull(Map.ofEntries(
        // Core Java Collections & Interfaces Defaults
        Map.entry(java.util.List.class.getName(), java.util.ArrayList.class.getName()),
        Map.entry(java.util.Set.class.getName(), java.util.HashSet.class.getName()),
        Map.entry(java.util.Map.class.getName(), java.util.LinkedHashMap.class.getName()),
        Map.entry(java.util.Queue.class.getName(), java.util.ArrayDeque.class.getName()),
        Map.entry(java.util.Deque.class.getName(), java.util.ArrayDeque.class.getName()),
        Map.entry(java.util.AbstractQueue.class.getName(), java.util.PriorityQueue.class.getName()),
        Map.entry(java.util.SortedSet.class.getName(), java.util.TreeSet.class.getName()),
        Map.entry(java.util.NavigableSet.class.getName(), java.util.TreeSet.class.getName()),
        Map.entry(java.util.SortedMap.class.getName(), java.util.TreeMap.class.getName()),
        Map.entry(java.util.NavigableMap.class.getName(), java.util.TreeMap.class.getName()),
        Map.entry(java.util.Calendar.class.getName(), java.util.GregorianCalendar.class.getName()),
        Map.entry(java.util.Dictionary.class.getName(), java.util.Hashtable.class.getName()),
        Map.entry(java.util.SequencedCollection.class.getName(), ArrayList.class.getName())
    ));

    @NonNull
    @ConfigSetting(delimiter = ",", operation = Op.ADD)
    private Set<String> ignore = Objects.requireNonNull(Set.of(
        "org.mockito.", "jdk.", "sun.", "com.sun.", "net.bytebuddy.",
        "worker.org.gradle.", "org.objenesis.", "org.opentest4j.",
        "org.jcp.xml.dsig.internal.", "org.junit",
        "com.apple", "apple.laf", "apple.security",
        "java.awt.", "javax.swing.", "jfx.", "javafx."
    ));

    @NonNull
    @ConfigSetting()
    private Map<String,String> presentation = Objects.requireNonNull(Map.of());

    private TypeConfig() {
    }

    public TypeConfig mutableCopy() {
        TypeConfig config = new TypeConfig();
        config.mapping = new LinkedHashMap<>(mapping);
        config.ignore = new HashSet<>(ignore);
        config.presentation = new LinkedHashMap<>(presentation);
        return config;
    }

    @NonNull
    public static TypeConfig get() {
        return get(TypeConfig.class);
    }

    /// Returns the mappings of abstract names to concrete names.
    @NonNull
    public Map<String,String> getMappings() {
        return mapping;
    }

    /// Returns the preferred concrete class name for an abstarct class or interface.
    @Nullable
    public String getMapping(String abstractName) {
        return mapping.get(abstractName);
    }

    @NonNull
    public Set<String> getIgnore() {
        // TODO: Immutable
        return ignore;
    }

    @NonNull
    public Map<String,String> getPresentations() {
        // TODO: Immutable
        return presentation;
    }

    @Nullable
    public String getPresentation(String format) {
        return presentation.get(format);
    }
}
