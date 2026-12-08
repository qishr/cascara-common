package io.github.qishr.cascara.common.util.internal;

import java.time.Instant;

import io.github.qishr.cascara.common.util.Cascara;

public class Profiling {
    public static final boolean enabled = Cascara.get().isProfilingEnabled();

    public static void reportBegin(String name) {
        if (enabled) {
            System.out.println("[PROF] [begin] time=" + Instant.now() + ", name=" + name);
        }
    }

    public static void reportEnd(String name) {
        if (enabled) {
            System.out.println("[PROF] [end]   time=" + Instant.now() + ", name=" + name);
        }
    }
}
