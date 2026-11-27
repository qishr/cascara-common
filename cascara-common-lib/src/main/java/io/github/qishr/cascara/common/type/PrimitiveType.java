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

import java.lang.reflect.Type;
import java.util.Collection;
import java.util.Locale;

/// Represents JSON Schema primitive types.
/// Based on [JSON Schema: core definitions and terminology §3.5](https://json-schema.org/draft-04/json-schema-core#rfc.section.3.5)
public enum PrimitiveType {
    ANY(false),
    ARRAY(false),
    BOOLEAN(true),
    INTEGER(true),
    NUMBER(true),
    NULL(true),
    OBJECT(false),
    STRING(true);

    private final boolean isScalar;

    PrimitiveType(boolean isScalar) {
        this.isScalar = isScalar;
    }

    public boolean isScalar() {
        return isScalar;
    }

    public static PrimitiveType fromString(String type) {
        try {
            return valueOf(type.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return OBJECT; // Default fallback
        }
    }

    /// Returns the JSON Schema type name
    public String asString() {
        return toString().toLowerCase();
    }

    public static PrimitiveType of(Object jvmInstance) {
        if (jvmInstance == null) {
            return NULL;
        } else if (jvmInstance instanceof Type type) {
            return ofJvmType(type);
        } else {
            return ofJvmType(jvmInstance.getClass());
        }
    }

    public static PrimitiveType ofJvmType(Type jvmType) {
        if (jvmType instanceof Class<?> jvmClass) {
            if (CharSequence.class.isAssignableFrom(jvmClass) ||
                Character.class.isAssignableFrom(jvmClass) ||
                char.class.isAssignableFrom(jvmClass)) {
                return STRING;
            }
            else if (Integer.class.isAssignableFrom(jvmClass) || int.class.isAssignableFrom(jvmClass) ||
                     Long.class.isAssignableFrom(jvmClass) || long.class.isAssignableFrom(jvmClass) ||
                     Short.class.isAssignableFrom(jvmClass) || short.class.isAssignableFrom(jvmClass) ||
                     Byte.class.isAssignableFrom(jvmClass) || byte.class.isAssignableFrom(jvmClass)) {
                return INTEGER;
            } else if (Boolean.class.isAssignableFrom(jvmClass) || boolean.class.isAssignableFrom(jvmClass)) {
                return BOOLEAN;
            } else if (Number.class.isAssignableFrom(jvmClass) ||
                       float.class.isAssignableFrom(jvmClass) ||
                       double.class.isAssignableFrom(jvmClass)) {
                return NUMBER;
            } else if (Collection.class.isAssignableFrom(jvmClass)) {
                return ARRAY;
            } else if (jvmClass.isEnum()) {
                return STRING;
            }
        }
        return OBJECT;
    }
}
