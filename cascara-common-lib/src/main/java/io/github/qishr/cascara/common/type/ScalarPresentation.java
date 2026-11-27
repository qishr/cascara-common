package io.github.qishr.cascara.common.type;

public interface ScalarPresentation<T> {
    String format(T jvmInstance);
}
