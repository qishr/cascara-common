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


package io.github.qishr.cascara.common.diagnostic.message;

import io.github.qishr.cascara.common.i18n.LocalizableMessage;

public enum GenericMessage implements LocalizableMessage {
    INFO("INFO-101", "{0}"),

    // Warnings
    WARN("WARN-101", "{0}"),


    // Errors
    ERROR("ERROR-101", "{0}"),
    LOGGER_NOT_FOUND("ERROR-102", "Logger class not found: {0}"),
    LOGGER_INIT_FAIL("ERROR-103", "Logger initialization failed: {0}"),
    UNIMPLEMENTED("ERROR-111", "Unimplemented: {0}"),
    UNIMPLEMENTED_METHOD("ERROR-112", "Unimplemented method: {0}.{1}"),
    UNEXPECTED_NULL_VALUE("ERROR-113","Unexpected null value \"{1}\" in {0}"),
    UNEXPECTED_NULL_RETURN("ERROR-114", "Unexpected null return value from {0}.{1}"),
    MANIFEST_NOT_FOUND("ERROR-115", "Manifest not found for {0}"),
    MANIFEST_READ("ERROR-116", "Failed to read manifest for {0}"),
    MANIFEST_PARSE("ERROR-117", "Failed to parse manifest for {0}"),
    RESOURCE_INACCESSIBLE("ERROR-118", "Resource '{0}' cannot be loaded. Module " +
        "'{1}' does not open package '{2}' to module '{3}'. " +
        "To fix this, add 'opens {4} to {5};' to the module-info.java of '{6}'"),
    STREAM_READ_ERROR("ERROR-119", "Failed to read from stream"),
    CONFIG_LOAD_FAILED("ERROR-120", "Failed to load config: {0}"),
    CONFIG_FS_ALREADY_SET("ERROR-121", "Config filesystem is already set"),
    CASCARA_CONFIG_ALREADY_INIT("ERROR-122", "Cascara config already initialized"),
    NO_RESOURCE_PROVIDER("ERROR-123", "No resource provider for \"{0}\" URI scheme"),

    // IO Errors
    IO_ERROR("ERROR-201", "IO error: {0}"),
    INTERRUPT_ERROR("ERROR-201", "Interrupt error: {0}"),

    // Formatting Errors
    FORMAT_ERROR("ERROR-301", "Format error: {0}"),
    INVALID_URI("ERROR-302", "Invalid URI: {0}"),
    UNKNOWN_URI_SCHEME("ERROR-303", "Unknown URI scheme: {0}"),
    MALFORMED_BASE64("ERROR-304", "Malformed Base64 payload"),
    MESSAGE_FORMATTING_ERROR("ERROR-305", "Problem encountered while formatting message with key {0}: {1}"),
    DIAGNOSTIC_FORMATTING_ERROR("ERROR-306", "Problem encountered while formatting error with code {0}: {1}"),

    // JRE Exceptions
    EXCEPTION("ERROR-401", "Exception: {0}"),
    RUNTIME_EXCEPTION("ERROR-402", "Runtime exception: {0}"),
    NPE("ERROR-403", "Null pointer exception: {0}"),
    CLASS_NOT_FOUND("ERROR-404", "Class not found: {0}"),
    CLASS_CAST_EXCEPTION("ERROR-405", "Class cast exception: {0}"),
    NO_SUCH_METHOD("ERROR-417", "No such method: {0}"),
    NO_SUCH_CONSTRUCTOR("ERROR-418", "No such constructor: {0}"),
    INVOCATION_TARGET_EXCEPTION("ERROR-420", "Invocation target exception: {0}"),
    ILLEGAL_ARGUMENT_EXCEPTION("ERROR-421", "Iillegal argument: {0}"),
    INSTANTIATION_EXCEPTION("ERROR-422", "Instantiation exception: {0}"),
    EXCEPTION_IN_INITIALIZER("ERROR-423", "Exception in initializer for {0}"),
    ABSTRACT_METHOD_ERROR("ERROR-424", "Abstract method error: {0}"),
    SERVICE_CONFIG_ERROR("ERROR-425", "Service configuration error: {0}"),
    SECURITY_EXCEPTION("ERROR-426", "Security exception: {0}"),
    ILLEGAL_ACCESS_EXCEPTION("ERROR-427", "Illegal access exception: {0}"),
    INACCESSIBLE_OBJECT_EXCEPTION("ERROR-428", "Inaccessible object exception: {0}"),
    INCONSISTENT_STATE("ERROR-429","Inconsistent state"),
    UNSUPPORTED_OPERATION("ERROR-430","Unsupported operation: {0}.{1}"),
    UNSATISFIED_LINK_ERROR("ERROR-431","Unsatisfied link error: {0"),
    INTERNAL_ERROR("ERROR-432","Internal error: {0}"),
    REFLECTIVE_OPERATION_EXCEPTION("ERROR-433","Reflective operation exception: {0}"),
    NUMBER_FORMAT_EXCEPTION("ERROR-434", "Number format exception: {0}"),

    // Detailed
    METHOD_EXEC_FAILED("ERROR-501", "Failed to execute '{0}' method: {1}"),
    CLASS_CAST_FAILED("ERROR-502", "Class '{0}' cannot be cast to {1}"),
    CLASS_NOT_SERIALIZABLE("ERROR-503", "Class '{0}' is not serializable"),
    CLASS_LOAD_FAILED("ERROR-504", "Failed to load class '{0}'"),

    NOT_PROPERTY_VALUE("ERROR-601", "{0} is not an property value enum");

    private final String code;
    private final String format;

    GenericMessage(String code, String format) {
        this.code = code;
        this.format = format;
    }

    @Override public String getCode() { return code; }
    @Override public String getFormat() { return format; }
}