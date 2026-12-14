package io.github.qishr.cascara.common.util.internal;

import java.time.Instant;

import io.github.qishr.cascara.common.util.Cascara;

public class Performance {
    public static final boolean enabled = Cascara.get().isProfilingEnabled();

    public static void report(String name) {
        if (enabled) {
            System.out.println("[PERF ] [" + Instant.now() + "] [" + Thread.currentThread().getName() + "] " + name);
            // System.out.println("[PERF ] [" + Instant.now() + "] " + name);
        }
    }

    public static void reportBegin(String name) {
        if (enabled) {
            report("starting " + name);
            // System.out.println("[PERF ] [" + Instant.now() + "] begun " + name);
        }
    }

    public static void reportEnd(String name) {
        if (enabled) {
            report("finished " + name);
            // System.out.println("[PERF ] [" + Instant.now() + "] ended " + name);
        }
    }
}
