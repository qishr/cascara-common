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


package io.github.qishr.cascara.common.lang.diagnostic;

import io.github.qishr.cascara.common.i18n.LocalizableMessage;

public enum LangMessage implements LocalizableMessage {
    EXPECTED_STREAM_START("LANG-101", "Expected stream start."),
    EXPECTED_STREAM_END("TOKEN-102", "Expected steam end."),
    UNEXPECTED_STREAM_END("TOKEN-103", "Unexpected stream end."),

    UNKNOWN_NODE_TYPE("LANG-201", "Unknown AST node type: {0}"),

    // Serializer
    FAILED_TO_MAP_TYPE("LANG-301", "Failed to map {0} to AST"),
    FAILED_TO_MAP_TYPE_REASON("LANG-302", "Failed to map {0} to AST: {1}"),
    FAILED_TO_MAP_AST("LANG-303", "Failed to map AST to {0}: {1}"),
    EXPECTED_MAP_STRUCTURE("LANG-304", "Expected a map structure for {0}"),
    FAILED_SERIALIZE("LANG-305", "Failed to serialize: {0}"),
    FAILED_DESERIALIZE("LANG-306", "Failed to deserialize: {0}: {1}."),
    WRONG_FORMAT("LANG-307", "Data {0} does not conform to format {1}"),
    INCOMPATIBLE_TYPES("LANG-308", "Incompatible types: Cannot map {0} to Java type {1}"),
    FAILED_DESERIALIZE_SCALAR("LANG-309", "Failed to deserialize scalar to {0}: {1}"),
    FAILED_DESERIALIZE_SCALAR_TO_NON_SCALAR("LANG-310", "Failed to deserialize scalar property to non-scalar type '{0}'"),
    FAILED_DESERIALIZE_SCALAR_TO_NON_SCALAR_NAMED("LANG-311", "Failed to deserialize scalar property '{0}' to non-scalar type '{1}'"),
    UNSUPPORTED_TYPE("LANG-312", "Unsupported field type: {0}"),
    UNSUPPORTED_OPTIONAL_TYPE("LANG-313", "Unsupported optional type: {0}"),
    EXPECTED_SEQUENCE("LANG-314", "Expected a sequence for field: {0}"),
    EXPECTED_SCALAR("LANG-315", "Expected a scalar but found '{0}'"),
    EXPECTED_SCALAR_NAMED("LANG-316", "Expected a scalar for field '{0}' but found '{1}'"),
    AMBIGUOUS_POLYMORPHIC_CLASS("LANG-317", "Ambiguous polymorphic type resolution for base class {0}"),
    AMBIGUOUS_POLYMORPHIC_INTERFACE("LANG-318", "Ambiguous polymorphic type resolution for interface {0}"),
    AMBIGUOUS_POLYMORPHIC_ABSTRACT_CLASS("LANG-319", "Ambiguous polymorphic type resolution for abstract class {0}"),
    AMBIGUOUS_TARGET_TYPE("LANG-320", "Ambiguous target type {0}"),
    NON_SCALAR_KEY("LANG-321", "Non-scalar key not supported: {0}"),
    NON_STRING_KEY("LANG-322", "Non-string key not supported: {0}"),
    AST_FACTORY_FAIL_SCALAR("LANG-323", "AST factory failed to create scalar"),
    AST_FACTORY_FAIL_MAP("LANG-324", "AST factory failed to create map"),
    AST_FACTORY_FAIL_SEQUENCE("LANG-325", "AST factory failed to create sequence"),
    AST_FACTORY_FAIL_KEY("LANG-326", "AST factory failed to create key"),
    CONCURRENT_USE("LANG-327", "Serializer created on {0} and used on {1}"),
    FIELD_NOT_ACCESSIBLE("LANG-328", "Field {0} is not accessible"),
    FIELD_NOT_ACCESSIBLE_REASON("LANG-329", "Field {0} is not accessible: {1}"),
    FIELD_RESOLVED_NOT_ACCESSIBLE_REASON("LANG-330", "Field {0} (resolved from {1}) is not accessible: {2}"),
    NO_PRESENTATION_CLASS("LANG-339", "No presentation class in type descriptor {0}"),
    NOT_ENUM_CONSTANT("LANG-340", "{0} is not an enum constant of {1}"),
    NOT_ENUM("LANG-341", "{0} is not an enum"),

    UNKNOWN_GENERIC_TYPE("LANG-501", "Could not resolve generic type argument for {0}");

    private final String code;
    private final String format;

    LangMessage(String code, String format) {
        this.code = code;
        this.format = format;
    }

    @Override public String getCode() { return code; }
    @Override public String getFormat() { return format; }
}