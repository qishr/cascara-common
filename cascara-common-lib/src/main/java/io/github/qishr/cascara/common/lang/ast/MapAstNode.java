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


package io.github.qishr.cascara.common.lang.ast;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public interface MapAstNode<K, V extends AstNode, E extends MapEntryAstNode<K,V>> extends AstNode, Iterable<E> {
    int size();
    boolean isEmpty();
    boolean containsKey(Object key);
    V get(Object key);
    E getEntry(Object key);
    E getEntry(int i);
    List<E> getEntries();
    Set<E> entrySet();
    Set<K> keySet();
    MapAstNode<K,V,E> put(K key, V value);
    MapAstNode<K,V,E> remove(K key);

    List<V> values();

    default Set<String> keyStringSet() {
        Set<String> keyStrings = new HashSet<>();
        for (E entry : entrySet()) {
            keyStrings.add(entry.getKeyString());
        }
        return keyStrings;
    }

    @Override
    default List<E> getChildren() {
        return getEntries();
    }

    //
    // Convenience Methods
    //

    MapAstNode<K,V,E> put(String key, V value);
    MapAstNode<K,V,E> put(String key, String value);
    MapAstNode<K,V,E> remove(String key);

    MapAstNode<K,V,E> getMap(Object key);
    SequenceAstNode<V> getSequence(Object key);
    ScalarAstNode<V> getScalar(Object key);

    /// @return Returns the string value of the map entry, or null if it doesn't exist.
    default String getString(Object key) {
        V node = get(key);
        return (node instanceof ScalarAstNode scalar) ? scalar.asString() : null;
    }

    default Number getNumber(Object key, Number defaultValue) {
        V node = get(key);
        return (node instanceof ScalarAstNode scalar) ? scalar.asNumber() : defaultValue;
    }

    default long getInteger(Object key, long defaultValue) {
        V node = get(key);
        return (node instanceof ScalarAstNode scalar) ? scalar.asInteger() : defaultValue;
    }

    default int getInt(Object key, int defaultValue) {
        V node = get(key);
        return (node instanceof ScalarAstNode scalar) ? scalar.asInt() : defaultValue;
    }

    default double getDouble(Object key, double defaultValue) {
        V node = get(key);
        return (node instanceof ScalarAstNode scalar) ? scalar.asDouble() : defaultValue;
    }

    default boolean getBoolean(Object key, boolean defaultValue) {
        V node = get(key);
        return (node instanceof ScalarAstNode scalar) ? scalar.asBoolean() : defaultValue;
    }

    default int getInteger(Object key) {
        return getInt(key, 0);
    }

    default double getDouble(Object key) {
        return getDouble(key, 0);
    }

    default boolean getBoolean(Object key) {
        return getBoolean(key, false);
    }

    default String getString(Object key, String defaultValue) {
        V value = get(key);
        return (value != null) ? value.asString() : defaultValue;
    }

    default String getAttribute(Object key) {
        return getString(key, null);
    }

    default String getAttribute(Object key, String defaultValue) {
        return getString(key, defaultValue);
    }
}
