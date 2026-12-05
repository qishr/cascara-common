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

package io.github.qishr.cascara.common.diagnostic.format;

import java.net.URI;
import java.nio.file.Path;
import java.time.ZonedDateTime;

import io.github.qishr.cascara.common.color.Ansi16Color;
import io.github.qishr.cascara.common.diagnostic.Diagnostic;
import io.github.qishr.cascara.common.diagnostic.Diagnostic.Level;
import io.github.qishr.cascara.common.util.UriScheme;

public class ColoredLogFormatter extends PlainLogFormatter {
    protected static final String[] levelColors = new String[7];
    {
        levelColors[Level.ERROR.ordinal()] = Ansi16Color.RED.foreground();
        levelColors[Level.WARN.ordinal()] = Ansi16Color.YELLOW.foreground();
        levelColors[Level.INFO.ordinal()] = Ansi16Color.BLUE.foreground();
    }

    protected boolean ansiColoringEnabled = true;

    public ColoredLogFormatter() {
        super();
    }

    // @Override
    // public String formatStackTrace(Level level, StackTraceElement[] stackTrace, Throwable cause) {
    //     StringBuilder sb = new StringBuilder();
    //     for (StackTraceElement frame : stackTrace) {
    //         appendLevel(sb, level);
    //         appendFrame(sb, frame);
    //         sb.append("\n");
    //     }
    //     if (cause != null) {
    //         appendLevel(sb, level);
    //         sb.append("Caused by:\n");
    //         sb.append(formatStackTrace(level, cause.getStackTrace(), null));
    //     }
    //     return sb.toString().stripTrailing();
    // }

    @Override
    protected void formatLine(StringBuilder sb, Diagnostic diagnostic, String msgLine, int msgLineNumber) {
        int diagnosticLineNumber = diagnostic.getLine();
        boolean showLineNumber = diagnosticLineNumber > 0;
        boolean showUri = false;

        String resource = null;
        URI diagnosticUri = diagnostic.getUri();
        if (diagnosticUri != null) {
            resource = UriScheme.of(diagnosticUri) == UriScheme.FILE
                ? Path.of(diagnostic.getUri()).toString()
                : diagnostic.getUri().toString();
            showUri = true;
        }

        Level level = diagnostic.getLevel();
        String timeStamp = ZonedDateTime.ofInstant(diagnostic.getTimestamp(), UTC).format(TIME_FORMAT);

        if (config.prefixEveryLine() || msgLineNumber == 0) {
            sb.append("[");
            String ansiCode = levelColors[level.ordinal()];
            if (ansiCode != null) {
                sb.append(ansiCode);
                sb.append(level.getLogPrefix());
                sb.append(Ansi16Color.RESET.foreground());
            } else {
                sb.append(level.getLogPrefix());
            }
            sb.append("] ");
        }

        if (msgLineNumber == 0) {

            if (config.includeTime()) {
                sb.append("[");
                sb.append(timeStamp);
                sb.append("] ");
            }

            if (config.includePid()) {
                sb.append("[");
                if (diagnostic.getProcessId() != processId) {
                    sb.append(Ansi16Color.CYAN.foreground());
                    sb.append(diagnostic.getProcessId());
                    sb.append(Ansi16Color.RESET.foreground());
                } else {
                    sb.append(diagnostic.getProcessId());
                }
                sb.append("] ");
            }

            appendSource(sb, diagnostic.getSource());
            // if (config.includeSource()) {
            //     sb.append("[");
            //     sb.append(formatSource(diagnostic));
            //     sb.append("] ");
            // }

            if (config.includeProblemCodes() && diagnostic.getLevel().isProblem()) {
                String msgCode = diagnostic.getMessage().getCode();
                sb.append("[");
                sb.append(Ansi16Color.WHITE.foreground());
                sb.append(msgCode);
                sb.append(Ansi16Color.RESET.foreground());
                sb.append("] ");
            }
        }

        boolean indented = msgLine.startsWith("  ");
        if (indented) {
            sb.append(Ansi16Color.GREEN.foreground());
        }

        sb.append(msgLine);

        if (indented) {
            sb.append(Ansi16Color.RESET.foreground());
        }

        if (showUri) {
            if (showLineNumber) {
                sb.append(" at ");
                sb.append(resource);
                sb.append(':');
                sb.append(diagnosticLineNumber);
            } else {
                sb.append(" in file ");
                sb.append(resource);
            }
        } else {
            if (showLineNumber) {
                if (diagnostic.getColumn() > 0) {
                    sb.append(" at ");
                    sb.append(diagnosticLineNumber);
                    sb.append(":");
                    sb.append(diagnostic.getColumn());
                } else {
                    sb.append(" at line ");
                    sb.append(diagnosticLineNumber);
                }
            }
        }
        sb.append(Ansi16Color.RESET.foreground());
        sb.append('\n');
    }

    @Override
    protected void appendLevel(StringBuilder sb, Level level) {
        if (config.prefixEveryLine()) {
            sb.append("[");
            String ansiCode = levelColors[level.ordinal()];
            if (ansiCode != null) {
                sb.append(ansiCode);
                sb.append(level.getLogPrefix());
                sb.append(Ansi16Color.RESET.foreground());
            } else {
                sb.append(level.getLogPrefix());
            }
            sb.append("] ");
        } else {
            sb.append("        ");
        }
    }
}
