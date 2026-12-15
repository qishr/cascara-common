package integration.test.vfs.util;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

import io.github.qishr.cascara.common.security.policy.SplSignaturePolicy;
import io.github.qishr.cascara.common.util.Classes;
import io.github.qishr.cascara.common.util.Classes.ModuleInfo;
import io.github.qishr.cascara.test.common.junit.base.VfsTestBase;

@Isolated
public class VfsClassJarPathTest extends VfsTestBase {
    @Test
    void test_jarPath() {
        ModuleInfo info = Classes.moduleForClass(SplSignaturePolicy.class.getName());
        Path jarPath = info.getJarPath();
        assertNotNull(jarPath);
    }
}