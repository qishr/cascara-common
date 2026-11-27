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


package io.github.qishr.cascara.common.type.lang;

import java.lang.reflect.Type;
import java.util.Base64;

import io.github.qishr.cascara.common.annotation.NonNull;
import io.github.qishr.cascara.common.diagnostic.message.GenericMessage;
import io.github.qishr.cascara.common.diagnostic.report.Reporter;
import io.github.qishr.cascara.common.i18n.exception.LocalizableRuntimeException;
import io.github.qishr.cascara.common.type.AbstractScalarDescriptor;
import io.github.qishr.cascara.common.type.PrimitiveType;

public class ByteReferenceArrayDescriptor extends AbstractScalarDescriptor<Byte[]> {
    public ByteReferenceArrayDescriptor() {
        super(Byte[].class, PrimitiveType.STRING, null, "base64");
    }

    @Override
    public Byte[] toJvmType(String text, Type jvmType) {
        if (text == null) {
            return new Byte[]{};
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(text);
            Byte[] result = new Byte[bytes.length];
            for (int i = 0; i < bytes.length; i++) {
                result[i] = bytes[i];
            }
            return result;
        } catch (IllegalArgumentException e) {
            throw new LocalizableRuntimeException(e, GenericMessage.MALFORMED_BASE64);
        }
    }

    @NonNull
    @Override
    public String toPrimitive(Byte[] jvmInstance, Type jvmType) {
        if (jvmInstance == null) return "";
        byte[] bytes = new byte[jvmInstance.length];
        for (int i = 0; i < jvmInstance.length; i++) {
            bytes[i] = jvmInstance[i] != null ? jvmInstance[i] : 0x00;
        }
        String encoded = Base64.getEncoder().encodeToString(bytes);
        if (encoded != null) {
            return encoded;
        }
        return "";
    }

    @Override
    public boolean validate(String text, Reporter collector) {
        try {
            Base64.getDecoder().decode(text);
            return true;
        } catch (IllegalArgumentException e) {
            formatError(text, collector);
            return false;
        }
    }
}

