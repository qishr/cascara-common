package io.github.qishr.cascara.common.lang.processor;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import io.github.qishr.cascara.common.service.internal.ModuleDiscoverer;
import io.github.qishr.cascara.common.type.net.UriDescriptor;
import io.github.qishr.cascara.common.util.ModulePath.DiscoveredModule;

public class DiscovererTests {
    @Test
    void test_discovererDiscoversUriDescriptor() {
        Set<DiscoveredModule> discovered = ModuleDiscoverer.discoverModulesAndClasses(Set.of());
        boolean found = false;
        for (DiscoveredModule dm : discovered) {
            // System.out.println(dm);
            // if (dm.getName().contains("cascara") || dm.getName().isEmpty()) {
            //     for (String c : dm.getClasses()) {
            //         System.out.println("  " + c);
            //     }
            // }

            Set<String> classes = dm.getClasses();
            found |= classes.contains(UriDescriptor.class.getName());
        }
        assertTrue(found, "UriDescriptor not found in classes");
    }
}
