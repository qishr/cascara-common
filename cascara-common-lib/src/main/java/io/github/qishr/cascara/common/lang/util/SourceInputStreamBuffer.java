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


package io.github.qishr.cascara.common.lang.util;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import io.github.qishr.cascara.common.annotation.Experimental;
import io.github.qishr.cascara.common.diagnostic.message.GenericMessage;
import io.github.qishr.cascara.common.exception.UnimplementedMethodException;
import io.github.qishr.cascara.common.i18n.exception.LocalizableRuntimeException;
import io.github.qishr.cascara.common.property.Properties;
import io.github.qishr.cascara.common.service.SPL.ProviderProperty;

@Experimental
public class SourceInputStreamBuffer implements SourceBuffer {
    private Properties properties;
    private final String contentType = "text/*";

    private Reader reader;

    // A small circular or lookahead buffer window to support peek, peekNext, and backup
    private final char[] window = new char[256];
    private int windowHead = 0; // Points to the current character index in the window
    private int windowSize = 0; // Number of valid characters currently cached in the window

    private int line = 1;
    private int column = 1;
    private int offset = 0;

    private char previous;

    // Tracks the absolute offset where the current token lexeme window started
    private int windowStartOffset = 0;
    private int windowStartLine = 1;
    private int windowStartColumn = 1;

    private final StringBuilder lexemeBuilder = new StringBuilder();

    public SourceInputStreamBuffer() {
    }

    @Override
    public SourceInputStreamBuffer open(Reader reader) {
        this.reader = reader;
        fillWindow();
        return this;
    }

    @Override
    public SourceInputStreamBuffer open(InputStream is) {
        this.reader = new InputStreamReader(is, StandardCharsets.UTF_8);
        fillWindow();
        return this;
    }

    @Override
    public SourceInputStreamBuffer open(String string) {
        throw new UnimplementedMethodException();
    }

    @Override
    public SourceInputStreamBuffer open(byte[] data) {
        throw new UnimplementedMethodException();
    }

    @Override
    public Properties getServiceProperties() {
        if (properties == null) {
            properties = new Properties();
            properties.set(ProviderProperty.CONTENT_TYPE, contentType);
        }
        return properties;
    }

    @Override
    public int length() {
        // The total length of the processed text stream up to what is visible in the window
        return offset + windowSize;
    }

    @Override
    public char charAt(int index) {
        if (index < 0 || index >= length()) {
            throw new IndexOutOfBoundsException("Index " + index + " out of bounds for buffer length " + length());
        }

        // Case 1: The index falls within the historical window accumulated for the current token
        if (index >= windowStartOffset && index < offset) {
            int builderIndex = index - windowStartOffset;
            return lexemeBuilder.charAt(builderIndex);
        }

        // Case 2: The index is ahead of the current pointer, residing inside our circular lookahead window
        if (index >= offset && index < offset + windowSize) {
            int windowIndex = (windowHead + (index - offset)) % window.length;
            return window[windowIndex];
        }

        // Fallback/Exception: If an absolute index is requested from a long-past, garbage-collected token window,
        // a streaming buffer cannot fetch it. However, for parser slicing logic within active regions, this is safe.
        throw new UnsupportedOperationException(
            "Stream-backed buffer does not support random access accessors outside the active token window scope (Index: "
            + index + ", Window Scope: [" + windowStartOffset + " -> " + (offset + windowSize) + "])"
        );
    }

    @Override
    public CharSequence subSequence(int start, int end) {
        if (start < 0 || end > length() || start > end) {
            throw new IndexOutOfBoundsException("Invalid subsequence bounds: [" + start + " -> " + end + "]");
        }

        // Optimized path: If the requested subSequence stays completely within the current accumulated lexeme window
        if (start >= windowStartOffset && end <= offset) {
            int relativeStart = start - windowStartOffset;
            int relativeEnd = end - windowStartOffset;
            return lexemeBuilder.subSequence(relativeStart, relativeEnd);
        }

        // General stream window slicing fallback
        StringBuilder sb = new StringBuilder(end - start);
        for (int i = start; i < end; i++) {
            sb.append(charAt(i));
        }
        return sb.toString();
    }

    @Override
    public char advance() {
        if (isAtEnd()) {
            return '\0';
        }

        previous = peek();

        char c = window[windowHead];
        lexemeBuilder.append(c);

        // Track coordinates
        offset++;
        if (c == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }

        windowHead = (windowHead + 1) % window.length;
        windowSize--;
        fillWindow();

        return c;
    }

    @Override
    public char peek() {
        if (windowSize == 0) return '\0';
        return window[windowHead];
    }

    @Override
    public char peekNext() {
        if (windowSize < 2) return '\0';
        return window[(windowHead + 1) % window.length];
    }

    @Override
    public char previous() {
        return previous;
    }

    @Override
    public void backup() {
        if (offset == windowStartOffset) {
            throw new IllegalStateException("Cannot backup past the start of the current token window.");
        }

        // Move head pointer backward in the circular array
        windowHead = (windowHead - 1 + window.length) % window.length;
        windowSize++;

        // Decrement coordinates based on the character we are stepping back over
        offset--;
        char c = window[windowHead];

        if (lexemeBuilder.length() > 0) {
            lexemeBuilder.setLength(lexemeBuilder.length() - 1);
        }

        if (c == '\n') {
            line--;
            // Recalculating column precisely on backup across newlines would require
            // structural line tracking, but since plain scalars don't span newlines
            // where backup() is used, a simple safe-guard decrement handles the token step.
            column = 1;
        } else {
            column--;
        }
    }

    @Override
    public boolean isAtEnd() {
        return windowSize == 0;
    }

    @Override public int line() { return line; }
    @Override public int column() { return column; }
    @Override public int offset() { return offset; }

    @Override
    public String getTokenWindowLexeme() {
        return lexemeBuilder.toString();
    }

    /// Internal method to pull characters from the reader into our lookahead window
    private void fillWindow() {
        try {
            while (windowSize < 4) { // Maintain a minimum safe lookahead window for peekNext
                int nextChar = reader.read();
                if (nextChar == -1) {
                    break;
                }
                int writeIndex = (windowHead + windowSize) % window.length;
                window[writeIndex] = (char) nextChar;
                windowSize++;
            }
        } catch (IOException e) {
            throw new RuntimeException("Error reading from input stream", e);
        }
    }

    @Override
    public char peekAhead(int steps) {
        // Ensure the window is filled enough to cover the lookahead step
        try {
            while (windowSize <= steps && windowSize < window.length) {
                int nextChar = reader.read();
                if (nextChar == -1) break;
                int writeIndex = (windowHead + windowSize) % window.length;
                window[writeIndex] = (char) nextChar;
                windowSize++;
            }
        } catch (IOException e) {
            throw new RuntimeException("Error reading lookahead from stream", e);
        }

        if (steps >= windowSize) return '\0';
        return window[(windowHead + steps) % window.length];
    }

    @Override
    public void startTokenWindow() {
        this.windowStartOffset = this.offset;
        this.windowStartLine = this.line;
        this.windowStartColumn = this.column;
        this.lexemeBuilder.setLength(0);
    }

    @Override
    public int windowStartOffset() {
        return windowStartOffset;
    }

    @Override
    public int windowStartLine() {
        return windowStartLine;
    }

    @Override
    public int windowStartColumn() {
        return windowStartColumn;
    }

    @Override
    public void setOffset(int newOffset) {
        throw new LocalizableRuntimeException(
            GenericMessage.UNIMPLEMENTED_METHOD,
            getClass().getSimpleName(),
            "setOffset"
        );
    }
}