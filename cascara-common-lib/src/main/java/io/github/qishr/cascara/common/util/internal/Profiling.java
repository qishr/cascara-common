package io.github.qishr.cascara.common.util.internal;

import java.time.Instant;

import io.github.qishr.cascara.common.util.Cascara;

public class Profiling {
    public static final boolean enabled = Cascara.get().isProfilingEnabled();

    public static void report(String name) {
        if (enabled) {
            System.out.println("[PROF ] [" + Instant.now() + "] " + name);
        }
    }

    public static void reportBegin(String name) {
        if (enabled) {
            System.out.println("[PROF ] [" + Instant.now() + "] [begun] name=" + name);
        }
    }

    public static void reportEnd(String name) {
        if (enabled) {
            System.out.println("[PROF ] [" + Instant.now() + "] [ended] name=" + name);
        }
    }
}
