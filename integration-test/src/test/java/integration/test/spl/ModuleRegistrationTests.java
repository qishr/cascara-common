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

package integration.test.spl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import integration.test.exec.ExecTestBase;
import integration.test.fixtures.DemoSingleton;
import integration.test.fixtures.TestService;
import io.github.qishr.cascara.common.annotation.NoAutoRegistration;
import io.github.qishr.cascara.common.lang.util.SourceBuffer;
import io.github.qishr.cascara.common.service.SPL;
import io.github.qishr.cascara.common.service.SPL.ProviderProperty;
import io.github.qishr.cascara.common.service.ServiceMetadata;
import io.github.qishr.cascara.common.service.ServiceProvider;
import io.github.qishr.cascara.common.service.ServiceProviderFactory;
import io.github.qishr.cascara.common.trackable.tracker.ListChangeTracker;
import io.github.qishr.cascara.common.trackable.tracker.ListTracker;
import io.github.qishr.cascara.common.type.PrimitiveType;
import io.github.qishr.cascara.common.type.ScalarDescriptor;
import io.github.qishr.cascara.common.util.Cascara;
import io.github.qishr.cascara.test.common.jar.SyntheticJar;

class ModuleRegistrationTests extends ExecTestBase {

    // @Test
    // void test_loadsPreferredProviderFromVirtualHome() throws IOException {
    //     Path splPropertiesPath = Cascara.get().getSplPropertiesPath();
    //     Files.writeString(splPropertiesPath,
    //         "provider.io.github.qishr.cascara.common.io.ResourceProvider = " +
    //         "io.github.qishr.cascara.common.io.provider.FileResourceProvider\n"
    //     );

    //     SPL layer = spl.create("testLayer04");

    //     SyntheticJar testJar = SyntheticJar.forUseIn(ModuleRegistrationTests.class)
    //         .setPath(Cascara.get().getModulePath().resolve("provider-a-04.jar"))
    //         .setMinCascaraVersion("0.16.4")
    //         .addSources("code/providera/module-info.txt", "code/providera/ProviderA.txt")
    //         .addDependencies(getDependencies())
    //         .sign()
    //         .packageJar();

    //     layer.registerJar(testJar.getPath());

    //     List<ServiceMetadata> providers = spl.findAllProviders(TestService.class);
    //     assertEquals(1, providers.size());
    //     ServiceMetadata providerMetadata = providers.getFirst();
    //     assertEquals("ProviderA", providerMetadata.getProperties().getString(ProviderProperty.PROVIDER_NAME));

    //     // Verify the change was tracked
    //     assertEquals(1, changes.size());
    //     assertNull(changes.getFirst().getOldValue());

    //     // Remove the layer
    //     layer.remove();
    // }

    @Test
    void test_loadsProvider() {
        // Verify SPL works
        SourceBuffer buf = SPL.load(SourceBuffer.class);
        assertNotNull(buf);

    }

    @Test
    void test_factory() {
        // Verify Service Provider factories work
        ServiceProviderFactory spf = new ServiceProviderFactory();
        ScalarDescriptor<?> td = (ScalarDescriptor<?>) spf.createTypeDescriptor(byte[].class);
        assertNotNull(td);
        assertEquals(PrimitiveType.STRING, td.getSchemaType());
        assertEquals("base64", td.getContentEncoding());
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

        SyntheticJar testJar = SyntheticJar.forUseIn(ModuleRegistrationTests.class)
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

    public static interface DummyService extends ServiceProvider{
        // Nothing to see here
    }

    @NoAutoRegistration
    public static class DummyProvider implements DummyService {
        // Nothing to see here
    }

    @Test
    @Tag("requires-jpms")
    void test_classRegistrationThenJarRegistration() throws IOException {
        // Create a layer
        SPL layer = spl.create("testLayer01");
        List<ServiceMetadata> providers;

        layer.registerClass(DummyProvider.class);

        // Verify that DummyProvider is in the layer
        providers = spl.findAllProviders(DummyService.class);
        assertEquals(1, providers.size());

        SyntheticJar testJar = SyntheticJar.forUseIn(ModuleRegistrationTests.class)
            .setPath(Cascara.get().getModulePath().resolve("provider-a-01.jar"))
            .addSources("code/providera/module-info.txt", "code/providera/ProviderA.txt")
            .addDependencies(getDependencies())
            .sign()
            .packageJar();

        layer.registerJar(testJar.getPath());

        // Verify that DummyProvider is *still* in the layer
        providers = spl.findAllProviders(DummyService.class);
        assertEquals(1, providers.size());

        // Remove the layer
        layer.remove();

        // Verify that DummyProvider is unregistered
        providers = spl.findAllProviders(DummyService.class);
        assertEquals(0, providers.size());
    }

    @Test
    @Tag("requires-jpms")
    void neoSingletonLifecycle() throws IOException {

        // Track reactive changes
        List<ListChangeTracker<ServiceMetadata>> changes = new ArrayList<>();
        spl.getVisibleProviders().addTracker((array, change) -> {
            changes.add(change);
        });

        // Create a layer
        SPL layer = spl.create("singletonLayer");

        // Create synthetic module containing DemoSingleton
        SyntheticJar testJar = SyntheticJar.forUseIn(ModuleRegistrationTests.class)
            .setPath(Cascara.get().getModulePath().resolve("singleton.jar"))
            .setMinCascaraVersion("0.10.0")
            .addSources("code/singleton/module-info.txt", "code/singleton/DemoSingletonImpl.txt")
            .addDependencies(getDependencies())
            .sign()
            .packageJar();

        layer.registerJar(testJar.getPath());


        // Verify singleton is present
        List<ServiceMetadata> providers = spl.findAllProviders(DemoSingleton.class);
        assertEquals(1, providers.size());

        // Verify initializer ran
        DemoSingleton firstInstance = SPL.load(DemoSingleton.class);
        assertNotNull(firstInstance);
        assertEquals(1, firstInstance.getInitCount());

        // Reactive ADD event
        assertEquals(1, changes.size());
        assertNull(changes.getFirst().getOldValue());

        // Unload the layer
        layer.remove();

        // Singleton should be gone
        providers = spl.findAllProviders(DemoSingleton.class);
        assertEquals(0, providers.size());

        // Reactive REMOVE event
        assertEquals(2, changes.size());
        assertNull(changes.getLast().getNewValue());

        // Reload the module
        layer = spl.create("singletonLayer");
        layer.registerJar(testJar.getPath());

        // New instance should be created
        DemoSingleton secondInstance = SPL.load(DemoSingleton.class);
        assertNotNull(secondInstance);
        assertEquals(1, secondInstance.getInitCount());
        assertNotEquals(firstInstance.getUuid(), secondInstance.getUuid());

        // Asking for the same neo-singleton again should return the same instance
        DemoSingleton thirdInstance = SPL.load(DemoSingleton.class);
        assertNotNull(thirdInstance);
        assertEquals(1, thirdInstance.getInitCount());
        assertEquals(secondInstance.getUuid(), thirdInstance.getUuid());

        // Reactive ADD event again
        assertEquals(3, changes.size());
    }
}