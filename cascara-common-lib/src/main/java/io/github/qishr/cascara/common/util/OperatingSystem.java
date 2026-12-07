package io.github.qishr.cascara.common.util;

import java.util.Locale;

import io.github.qishr.cascara.common.annotation.NonNull;
import io.github.qishr.cascara.common.annotation.Nullable;
import io.github.qishr.cascara.common.property.Properties.PropertyValue;

/// Provides constants to identify an operating system
public enum OperatingSystem implements PropertyValue {
    ANDROID("android"),
    AIX("aix"),
    DRAGONFLY_BSD("dragonflybsd"),
    FREEBSD("freebsd"),
    LINUX("linux"),
    MACOS("macos"),
    NETBSD("netbsd"),
    OPENBSD("openbsd"),
    SOLARIS("solaris"),
    UNKNOWN("unknown"),
    WINDOWS("windows");

    @NonNull private final String string;
    OperatingSystem(@NonNull String string) {
        this.string = string;
    }

    @Nullable
    public static OperatingSystem of(String string) {
        for (OperatingSystem constant : values()) {
            if (constant.name().equalsIgnoreCase(string)) {
                return constant;
            }
        }
        return null;
    }

    @NonNull
    public String asString() {
        return string;
    }

    public static OperatingSystem get() {
        String name = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT);
        String runtime = System.getProperty("java.runtime.name", "")
                .toLowerCase(Locale.ROOT);

        // Check Android before Linux, since Android commonly reports Linux.
        if (runtime.contains("android")) return ANDROID;

        if (name.contains("windows")) return WINDOWS;
        if (name.contains("mac") || name.contains("darwin")) return MACOS;
        if (name.contains("sunos") || name.contains("solaris")) return SOLARIS;
        if (name.contains("aix")) return AIX;
        if (name.contains("freebsd")) return FREEBSD;
        if (name.contains("openbsd")) return OPENBSD;
        if (name.contains("netbsd")) return NETBSD;
        if (name.contains("dragonfly")) return DRAGONFLY_BSD;
        if (name.contains("linux")) return LINUX;

        return UNKNOWN;
    }
}
