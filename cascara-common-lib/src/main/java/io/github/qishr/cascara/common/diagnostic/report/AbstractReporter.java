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

package io.github.qishr.cascara.common.diagnostic.report;

import java.net.URI;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import io.github.qishr.cascara.common.annotation.Experimental;
import io.github.qishr.cascara.common.diagnostic.Diagnostic;
import io.github.qishr.cascara.common.diagnostic.Diagnostic.Level;
import io.github.qishr.cascara.common.diagnostic.format.LogFormatConfig;
import io.github.qishr.cascara.common.diagnostic.internal.DiagnosticBuilder;
import io.github.qishr.cascara.common.diagnostic.log.ConsoleLogger;
import io.github.qishr.cascara.common.diagnostic.log.LineLogger;
import io.github.qishr.cascara.common.diagnostic.log.LogConfig;
import io.github.qishr.cascara.common.diagnostic.log.Logger;
import io.github.qishr.cascara.common.diagnostic.message.GenericMessage;
import io.github.qishr.cascara.common.exception.LocatableException;
import io.github.qishr.cascara.common.i18n.LocalizableMessage;
import io.github.qishr.cascara.common.i18n.exception.LocalizableException;
import io.github.qishr.cascara.common.lang.processor.Serializer;
import io.github.qishr.cascara.common.lang.token.Token;

public abstract class AbstractReporter<T extends AbstractReporter<?>> implements Reporter {

    protected static final ZoneId UTC = ZoneId.of("UTC");

    protected static ReportConfig reportConfig;
    protected static LogConfig logConfig;

    /// The simple name of the class that made the report
    protected String source;

    protected Serializer<?> serializer;

    protected LogFormatConfig formatConfig = LogFormatConfig.get();
    protected ReportWriter[] writers = new ReportWriter[7];

    protected List<Logger> loggers = new ArrayList<>();
    protected ConsoleLogger consoleLogger;
    protected LineLogger lineLogger;

    protected Level level = Level.INFO;

    protected AbstractReporter() {
        reportConfig = ReportConfig.get();
        logConfig = LogConfig.get();

        // TODO: Lazy getters for these...
        writers[Level.ERROR.ordinal()] = new ReportWriter(this, Level.ERROR);
        writers[Level.WARN.ordinal()] = new ReportWriter(this, Level.WARN);
        writers[Level.INFO.ordinal()] = new ReportWriter(this, Level.INFO);
        writers[Level.DEBUG.ordinal()] = new ReportWriter(this, Level.DEBUG);
        writers[Level.TRACE.ordinal()] = new ReportWriter(this, Level.TRACE);
    }

    protected abstract T self();

    protected boolean isConsoleOutputEnabled() { return false; }

    protected static void assertApiOverrideEnabled() {
        if (!reportConfig.allowApiOverride()) {
            throw new UnsupportedOperationException("API override disabled");
        }
    }

    public T addLogger(Logger logger) {
        loggers.add(logger);
        return self();
    }

    public T removeLogger(Logger logger) {
        loggers.remove(logger);
        return self();
    }

    @Override
    public Level getLevel() {
        return level;
    }

    /// {@inheritDoc}
    @Override
    public T setLevel(Level level) {
        this.level = level;
        return self();
    }

    /// {@inheritDoc}
    @Experimental
    @Override
    public T setLineConsumer(Consumer<String> consumer) {
        lineLogger.setLineConsumer(consumer);
        return self();
    }

    //
    //
    //

    @Override
    public boolean isSilent() {
        return false;
    }

    public boolean reportsDebug() {
        return !isSilent() && level.includes(Level.DEBUG);
    }

    public boolean reportsTrace() {
        return !isSilent() && level.includes(Level.TRACE);
    }

    public ReportWriter getWriter(Diagnostic.Level level) {
        return writers[level.ordinal()];
    }

    //
    // Exception
    //

    /// {@inheritDoc}
    @Override
    public void warn(Throwable e) {
        report(Level.WARN, e);
    }

    /// {@inheritDoc}
    @Override
    public void error(Throwable e) {
        report(Level.ERROR, e);
    }

    //
    // Plain
    //

    /// {@inheritDoc}
    @Override
    public void trace(String message, Object... details) {
        report(DiagnosticBuilder.build(source, Level.TRACE, message, details));
    }

    /// {@inheritDoc}
    @Override
    public void debug(String message, Object... details) {
        report(DiagnosticBuilder.build(source, Level.DEBUG, message, details));
    }

    /// {@inheritDoc}
    @Override
    public void info(LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(source, null, null, Level.INFO, message, details));
    }

    /// {@inheritDoc}
    @Override
    public void warn(LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(source, getStackTrace(), null, Level.WARN, message, details));
    }

    /// {@inheritDoc}
    @Override
    public void error(LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(source, getStackTrace(), null, Level.ERROR, message, details));
    }

    /// {@inheritDoc}
    @Override
    public void error(Throwable cause, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(source, getStackTrace(), cause, Level.ERROR, message, details));
    }

    //
    // With Location
    //

    /// {@inheritDoc}
    @Override
    public void infoAt(int line, int column, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(
            null, line, column,
            Diagnostic.UNKNOWN_COORD,
            Diagnostic.UNKNOWN_COORD,
            source, null, null, Level.INFO, message, details
        ));
    }

    /// {@inheritDoc}
    @Override
    public void warnAt(int line, int column, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(
            null, line, column,
            Diagnostic.UNKNOWN_COORD,
            Diagnostic.UNKNOWN_COORD,
            source, getStackTrace(), null, Level.WARN, message, details
        ));
    }

    /// {@inheritDoc}
    @Override
    public void errorAt(int line, int column, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(
            null, line, column,
            Diagnostic.UNKNOWN_COORD,
            Diagnostic.UNKNOWN_COORD,
            source, getStackTrace(), null, Level.ERROR, message, details
        ));
    }

    /// {@inheritDoc}
    @Override
    public void errorAt(int line, int column, Throwable cause, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(
            null, line, column,
            Diagnostic.UNKNOWN_COORD,
            Diagnostic.UNKNOWN_COORD,
            source, getStackTrace(), cause, Level.ERROR, message, details
        ));
    }

    //
    // With Location Including Offset
    //

    /// {@inheritDoc}
    @Override
    public void infoAt(int line, int column, int startOffset, int endOffset, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(null, line, column, startOffset, endOffset, source, null, null, Level.INFO, message, null, details));
    }

    /// {@inheritDoc}
    @Override
    public void warnAt(int line, int column, int startOffset, int endOffset, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(null, line, column, startOffset, endOffset, source, getStackTrace(), null, Level.WARN, message, null, details));
    }

    /// {@inheritDoc}
    @Override
    public void errorAt(int line, int column, int startOffset, int endOffset, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(null, line, column, startOffset, endOffset, source, getStackTrace(), null, Level.ERROR, message, details));
    }

    /// {@inheritDoc}
    @Override
    public void errorAt(int line, int column, int startOffset, int endOffset, Throwable cause, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(null, line, column, startOffset, endOffset, source, getStackTrace(), cause, Level.ERROR, message, details));
    }

    //
    // With Token
    //

    /// {@inheritDoc}
    @Override
    public void infoAt(Token token, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(token, source, null, null, Level.INFO, message, details));
    }

    /// {@inheritDoc}
    @Override
    public void warnAt(Token token, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(token, source, getStackTrace(), null, Level.WARN, message, details));
    }

    /// {@inheritDoc}
    @Override
    public void errorAt(Token token, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(token, source, getStackTrace(), null, Level.ERROR, message, details));
    }

    /// {@inheritDoc}
    @Override
    public void errorAt(Token token, Throwable cause, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(token, source, getStackTrace(), cause, Level.ERROR, message, details));
    }

    //
    // With URI
    //

    /// {@inheritDoc}
    @Override
    public void warnAt(URI uri, int line, int column, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(
            uri, line, column,
            Diagnostic.UNKNOWN_COORD,
            Diagnostic.UNKNOWN_COORD,
            source, getStackTrace(), null, Level.WARN, message, details
        ));
    }

    /// {@inheritDoc}
    @Override
    public void errorAt(URI uri, int line, int column, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(
            uri, line, column,
            Diagnostic.UNKNOWN_COORD,
            Diagnostic.UNKNOWN_COORD,
            source, getStackTrace(), null, Level.ERROR, message, details
        ));
    }

    @Override
    public void warnAt(URI uri, Token token, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(
            uri, token.getStartLine(), token.getStartColumn(),
            token.getOffset(),
            Diagnostic.UNKNOWN_COORD,
            source, getStackTrace(), null, Level.WARN, message, details
        ));
    }

    @Override
    public void errorAt(URI uri, Token token, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(
            uri, token.getStartLine(), token.getStartColumn(),
            token.getOffset(),
            Diagnostic.UNKNOWN_COORD,
            source, getStackTrace(), null, Level.ERROR, message, details
        ));
    }

    @Override
    public void errorAt(URI uri, Token token, Throwable cause, LocalizableMessage message, Object... details) {
        report(DiagnosticBuilder.build(
            uri, token.getStartLine(), token.getStartColumn(),
            token.getOffset(),
            Diagnostic.UNKNOWN_COORD,
            source, getStackTrace(), cause, Level.ERROR, message, details
        ));
    }

    //
    // Internal logging and reporting methods
    //

    private void report(Level level, Throwable e) {
        if (e instanceof LocalizableException localizable) {
            if (e instanceof LocatableException locatable) {
                report(DiagnosticBuilder.build(
                    locatable.getUri(),
                    locatable.getLine(),
                    locatable.getColumn(),
                    Diagnostic.UNKNOWN_COORD,
                    Diagnostic.UNKNOWN_COORD,
                    source,
                    getStackTrace(),
                    localizable.getCause(),
                    level,
                    localizable.getLocalizableMessage(), localizable.getDetails()));
            } else {
                report(DiagnosticBuilder.build(
                    source,
                    getStackTrace(),
                    localizable.getCause(),
                    level,
                    localizable.getLocalizableMessage(), localizable.getDetails())
                );
            }
        } else {
            report(DiagnosticBuilder.build(
                source,
                getStackTrace(),
                e.getCause(),
                level,
                GenericMessage.EXCEPTION, e.getMessage())
            );
        }
    }

    /// Central reporting method. All other rporting methods call this.
    protected void report(Diagnostic diagnostic) {
        if (level.includes(diagnostic.getLevel())) {
            reportAnyLevel(diagnostic);
        }
    }

    protected void reportAnyLevel(Diagnostic diagnostic) {
        log(diagnostic);
    }

    protected void log(Diagnostic diagnostic) {
        // lineLogger and consoleLogger are treated as special cases
        if (consoleLogger != null && isConsoleOutputEnabled()) {
            consoleLogger.log(diagnostic);
        }
        if (lineLogger != null) {
            lineLogger.log(diagnostic);
        }

        for (Logger logger : loggers) {
            logger.log(diagnostic);
        }
    }

    /// Used by LogWriter to log lines of text
    protected void logLine(Level level, String msgLine) {
        Diagnostic diagnostic = DiagnosticBuilder.build(source, level, msgLine);
        log(diagnostic);
    }

    protected boolean isProblem(Level level) {
        return (level == Level.ERROR || level == Level.WARN || level == Level.INFO);
    }

    /// Returns the stack trace of the calling site
    private StackTraceElement[] getStackTrace() {
        StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
        return Arrays.copyOfRange(stackTrace, 3, stackTrace.length);
    }
}
