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

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import io.github.qishr.cascara.common.annotation.Experimental;
import io.github.qishr.cascara.common.annotation.Nullable;
import io.github.qishr.cascara.common.diagnostic.Diagnostic;
import io.github.qishr.cascara.common.diagnostic.Diagnostic.Level;
import io.github.qishr.cascara.common.diagnostic.internal.DiagnosticBuilder;
import io.github.qishr.cascara.common.diagnostic.log.ConsoleLogger;
import io.github.qishr.cascara.common.diagnostic.log.LineLogger;
import io.github.qishr.cascara.common.diagnostic.log.Logger;
import io.github.qishr.cascara.common.diagnostic.message.GenericMessage;
import io.github.qishr.cascara.common.exec.ipc.IpcClient;
import io.github.qishr.cascara.common.exec.ipc.IpcConfig;
import io.github.qishr.cascara.common.exec.ipc.IpcException;
import io.github.qishr.cascara.common.lang.processor.AbstractSerializer;
import io.github.qishr.cascara.common.type.cascara.DetailedMessageSerializer;
import io.github.qishr.cascara.common.type.cascara.LocalizableMessageDescriptor;
import io.github.qishr.cascara.common.type.lang.StackTraceElementSerializer;
import io.github.qishr.cascara.common.type.time.InstantDescriptor;
import io.github.qishr.cascara.common.type.time.ZonedDateTimeDescriptor;
import io.github.qishr.cascara.common.util.ReflectionUtils;

public class GlobalReporter extends ClassReporter implements DiagnosticReporter {
    public static final String SERIALIZATION_FORMAT = "application/json";

    private static final AtomicBoolean ipcUnavailable = new AtomicBoolean(false);
    private static final AtomicBoolean shutdownHookRegistered = new AtomicBoolean(false);
    private static final AtomicBoolean isShuttingDown = new AtomicBoolean(false);

    private static GlobalReporter globalInstance = new GlobalReporter().init();

    private final Map<String,ClassReporter> classInstances = new HashMap<>();

    private boolean consoleOutputEnabled;

    private IpcClient ipcClient;

    /// Consumes diagnostics included in the current Level or more
    /// important, with ERROR being the most important.
    protected Set<Consumer<Diagnostic>> diagnosticConsumers = new HashSet<>();

    /// Consumes ERROR, WARN, and INFO diagnostics.
    protected Consumer<Diagnostic> problemConsumer;

    GlobalReporter() {}

    public static GlobalReporter get() {
        return globalInstance;
    }

    /// Gets a `GlobalReporter` instance for the specifie class.
    /// @param clazz the class to get a `GlobalReporter` instance for.
    public static ClassReporter forClass(Class<?> clazz) {
        return forSource(clazz.getName());
    }

    /// Gets a `GlobalReporter` instance for the specifie class.
    /// @param fqcn the fully qualified name of the class to get a `GlobalReporter` instance for.
    public static ClassReporter forSource(String fqcn) {
        ClassReporter reporter = forSourceInternal(fqcn);
        return reporter;
    }

    //
    //
    //

    @Override
    protected boolean isConsoleOutputEnabled() {
        return consoleOutputEnabled;
    }

    /// Controls whether diagnostic logging to console is enabled.
    public GlobalReporter setConsoleOutputEnabled(boolean b) {
        assertApiOverrideEnabled();
        consoleOutputEnabled = b;
        return this;
    }

    @Experimental
    protected Set<Consumer<Diagnostic>> getDiagnosticConsumers() {
        return diagnosticConsumers;
    }

    /// {@inheritDoc}
    @Experimental
    @Override
    public GlobalReporter addDiagnosticConsumer(Consumer<Diagnostic> consumer) {
        diagnosticConsumers.add(consumer);
        return this;
    }

    /// {@inheritDoc}
    @Experimental
    @Override
    public GlobalReporter removeDiagnosticConsumer(Consumer<Diagnostic> consumer) {
        diagnosticConsumers.remove(consumer);
        return this;
    }

    @Experimental
    protected Consumer<Diagnostic> getProblemConsumer() {
        return problemConsumer;
    }

    /// {@inheritDoc}
    @Experimental
    @Override
    public GlobalReporter setProblemConsumer(Consumer<Diagnostic> consumer) {
        problemConsumer = consumer;
        return this;
    }

    //
    // Levels
    //

    /// {@inheritDoc}
    @Override
    public GlobalReporter setLevel(Level level) {
        return setLevelInternal(level);
    }

    /// Sets the reporting level for the specified class.
    /// @param cls the class to set the level for.
    /// @param level the level to set for the class.
    public GlobalReporter setLevel(Class<?> cls, Level level) {
        assertApiOverrideEnabled();
        return setLevel(cls.getName(), level);
    }

    /// Sets the reporting level for the specified class.
    /// @param fqcn the fully qualified class name of the class to set the level for.
    /// @param level the level to set for the class.
    public GlobalReporter setLevel(String fqcn, Level level) {
        assertApiOverrideEnabled();
        return setLevelInternal(fqcn, level);
    }

    public GlobalReporter setLevelInternal(String fqcn, Level level) {
        ClassReporter reporter = GlobalReporter.forSourceInternal(fqcn);
        reporter.setLevelInternal(level);
        return this;
    }

    //
    //
    //

    // TODO: Should this really exist?
    @Experimental
    public void closeIpc() {
        if (globalInstance.ipcClient != null) {
            try {
                globalInstance.ipcClient.close();
            } catch (IOException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            } finally {
                globalInstance.ipcClient = null;
            }
        }
    }

    /// Central reporting method. All other reporting methods call this.
    @Override
    public void report(Diagnostic diagnostic) {
        super.reportAnyLevel(diagnostic);

        for (Consumer<Diagnostic> consumer : diagnosticConsumers) {
            consumer.accept(diagnostic);
        }

        if (getProblemConsumer() != null && isProblem(level)) {
            getProblemConsumer().accept(diagnostic);
        }

        // if (SPL.hasBooted()) {
            globalInstance.sendDiagnostic(diagnostic);
        // } else {
        //     globalInstance.queue.add(diagnostic);
        // }
    }

    @Override
    protected void logLine(Level level, String msgLine) {
        Diagnostic diagnostic = DiagnosticBuilder.build(source, level, msgLine);
        globalInstance.log(diagnostic);
    }

    //
    // Non-public methods
    //

    private GlobalReporter init() {
        globalInstance = this;
        source = GlobalReporter.class.getName();

        // TODO: support full JlsName

        consoleOutputEnabled = reportConfig.isConsoleOutputEnabled();

        setLevelInternal(reportConfig.getLevel());

        // These levels include settings from system properties and properties files
        for (Entry<String,Level> property : reportConfig.getLevels().entrySet()) {
            String fqcn = property.getKey();
            Level level = property.getValue();
            if (level != null) {
                setLevelInternal(fqcn, level);
            }
        }

        configureSerializer();

        registerShutdownHook();

        configureLoggers();

        return this;
    }

    private void configureLoggers() {
        consoleLogger = new ConsoleLogger();
        consoleLogger.setFormatConfig(formatConfig);

        lineLogger = new LineLogger();
        lineLogger.setFormatConfig(formatConfig);

        for (String loggerFqcn : logConfig.getLoggers()) {
            if (loggerFqcn.isBlank()) {
                continue;
            }
            Logger logger = loadLogger(loggerFqcn);
            if (logger != null) {
                addLogger(logger);
            }
        }
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private Logger loadLogger(String fqcn) {
        try {
            // Since static reporter declarations call this, we
            // avoid using ClassLibrary.classForName() because it
            // could potentially take longer if ClassLibrary
            // hasn't finished initializing.
            // Also, if ClassLibrary uses Reporter, we cant't
            // use ClassLibrary here anyway.
            Class<Logger> loggerClass = (Class<Logger>) Class.forName(fqcn);
            Logger logger = ReflectionUtils.createInstance(loggerClass);
            return logger;
        } catch (ClassNotFoundException e) {
            warn(GenericMessage.LOGGER_NOT_FOUND, fqcn);
        } catch (InstantiationException e) {
            error(e.getCause(), GenericMessage.LOGGER_INIT_FAIL, e.getCause().getLocalizedMessage());
        }
        return null;
    }

    private void configureSerializer() {
        try {
            serializer = IpcConfig.createSerializer();
            // Prevent the serializer from using SPL to find TypeDescriptor and
            // TypeSerializer providers to avoid infinite recursion:
            //     SPL -> GlobalReporter -> Serializer -> SPL
            serializer.setProviderFactoryEnabled(false);
            serializer.setHeuristicMatchEnabled(false);

            // TODO: if we do this, serializer access should be synchronized
            if (serializer instanceof AbstractSerializer as) {
                as.setAllowConcurrentUse(true);
            }

            // Instead of letting the Serializer use SPL, give it the type
            // descriptors and type serializers it needs for Diagnostic serialization.
            serializer.registerTypeDescriptor(new DetailedMessageSerializer());
            serializer.registerTypeDescriptor(new InstantDescriptor());
            serializer.registerTypeDescriptor(new LocalizableMessageDescriptor());
            serializer.registerTypeDescriptor(new StackTraceElementSerializer());
            // TODO: Re-enable this:
            // serializer.registerTypeDescriptor(new ThrowableSerializer());
            serializer.registerTypeDescriptor(new ZonedDateTimeDescriptor());
        } catch (IpcException ignored) {
            // Reporter will still function without a serializer, so ignore this exception.
            ipcUnavailable.set(true);
        }
    }

    private static ClassReporter forSourceInternal(String fqcn) {
        ClassReporter reporter = globalInstance.classInstances.get(fqcn);
        if (reporter == null) {
            GlobalReporter root = globalInstance;
            reporter = new ClassReporter(fqcn);
            root.classInstances.put(fqcn, reporter);

            Level level = reportConfig.getLevel(fqcn);
            if (level != null) {
                reporter.level = level;
            }
        }
        return reporter;
    }

    private void setLevelsForAll(Level level) {
        this.level = level;
        for (ClassReporter reporter : classInstances.values()) {
            reporter.level = level;
        }
    }

    GlobalReporter setLevelInternal(Level level) {
        if (this == globalInstance) {
            setLevelsForAll(level);
        } else {
            this.level = level;
        }
        return this;
    }

    private static void registerShutdownHook() {
        if (shutdownHookRegistered.compareAndSet(false, true)) {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                shutdown();
            }, "cascara-global-reporter-shutdown"));
        }
    }

    private synchronized void sendDiagnostic(Diagnostic diagnostic) {
        if (ipcUnavailable.get() || serializer == null) {
            return;
        }

        if (ipcClient == null) {
            try {
                ipcClient = IpcClient.tryConnect(serializer);
            } catch (Exception e) {
                // No IpcServer available
                ipcUnavailable.set(true);
            }
        }

        if (!ipcUnavailable.get() && ipcClient != null) {
            try {
                // Send current diagnostic
                if (diagnostic != null && ipcClient.getServerProcessId() != diagnostic.getProcessId()) {
                    ipcClient.send(diagnostic);
                }

            } catch (IOException e) {
                System.err.println("sendDiagnostic failed (" +
                    e.getMessage() + "): " +
                    (diagnostic != null ? diagnostic.getFormattedMessage() : "queued diagnostic")
                );
            }
        }
    }

    private static void shutdown() {
        assertApiOverrideEnabled();
        if (!isShuttingDown.compareAndSet(false, true)) {
            return; // Already executed
        }

        // Flush and close IPC Client
        if (globalInstance.ipcClient != null) {
            try {
                // TODO: This was breaking something...
                // globalInstance.ipcClient.flush();
                globalInstance.ipcClient.close();
            } catch (Exception e) {
                // Ignore socket errors during JVM termination
            }
        }
    }
}
