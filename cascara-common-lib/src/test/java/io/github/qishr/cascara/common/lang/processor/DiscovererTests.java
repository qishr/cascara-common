package io.github.qishr.cascara.common.lang.processor;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import io.github.qishr.cascara.common.type.net.UriDescriptor;
import io.github.qishr.cascara.common.util.Classes;
import io.github.qishr.cascara.common.util.Classes.ModuleInfo;
import io.github.qishr.cascara.common.util.internal.ClassLibrary;

public class DiscovererTests {
    @Test
    void test_discovererDiscoversUriDescriptor() {
        Set<String> discovered = ClassLibrary.getInitialProviders();
        boolean found = false;
        for (String className : discovered) {
            ModuleInfo moduleInfo = Classes.moduleForClass(className);
            Set<String> classes = moduleInfo.getClasses();
            found |= classes.contains(UriDescriptor.class.getName());
        }
        assertTrue(found, "UriDescriptor not found in classes");
    }
}
