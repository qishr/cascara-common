package integration.test.vfs.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import integration.test.fixtures.TestService;
import io.github.qishr.cascara.common.service.SPL;
import io.github.qishr.cascara.common.service.SPL.ProviderProperty;
import io.github.qishr.cascara.common.service.ServiceMetadata;
import io.github.qishr.cascara.common.trackable.tracker.ListChangeTracker;
import io.github.qishr.cascara.common.trackable.tracker.ListTracker;
import io.github.qishr.cascara.common.util.Cascara;
import io.github.qishr.cascara.test.common.jar.SyntheticJar;
import io.github.qishr.cascara.test.common.junit.base.VfsTestBase;

public class VfsModuleRegistrationTests extends VfsTestBase {
    private List<String> getDependencies() {
        return List.of("cascara-common", "cascara-common-annotation", "integration-test-fixtures");
    }

    @Test
    @Tag("requires-jpms")
    void test_jarLoadingAndUnloading() throws IOException {
        // Create a layer
        SPL layer = spl.create("testLayer00");

        List<ListChangeTracker<ServiceMetadata>> changes = new ArrayList<>();

        // System.out.println("BEFORE TRACKER");
        ListTracker<ServiceMetadata> tracker = spl.getVisibleProviders().addTracker((list, change) -> {
            // if (change.getNewValue() != null) {
            //     System.out.println("Debug: " + change.getNewValue().getTypeName());
            // }
            changes.add(change);
        });
        // System.out.println("AFTER TRACKER");

        SyntheticJar testJar = SyntheticJar.forUseIn(VfsModuleRegistrationTests.class)
            .setPath(Cascara.get().getModulePath().resolve("provider-a-00.jar"))
            .setMinCascaraVersion("0.10.0")
            .addSources("code/providera/module-info.txt", "code/providera/ProviderA.txt")
            .addDependencies(getDependencies())
            .sign()
            .packageJar();

        // System.out.println("BEFORE REG" + testJar.getPath());
        layer.registerJar(testJar.getPath());
        // System.out.println("AFTER REG");

        // Verify the provider is registered
        List<ServiceMetadata> providers = spl.findAllProviders(TestService.class);
        assertEquals(1, providers.size());
        ServiceMetadata providerMetadata = providers.getFirst();
        assertEquals("ProviderA", providerMetadata.getProperties().getString(ProviderProperty.PROVIDER_NAME));

        // Verify the change was tracked
        assertEquals(1, changes.size());
        assertNull(changes.getFirst().getOldValue());

        // Remove the layer
        layer.remove();

        // Ensure the provider is unregistered
        providers = spl.findAllProviders(TestService.class);
        assertEquals(0, providers.size());

        // Verify the change was tracked
        assertEquals(2, changes.size());
        assertNull(changes.getLast().getNewValue());

        spl.getVisibleProviders().removeTracker(tracker);
    }
}
