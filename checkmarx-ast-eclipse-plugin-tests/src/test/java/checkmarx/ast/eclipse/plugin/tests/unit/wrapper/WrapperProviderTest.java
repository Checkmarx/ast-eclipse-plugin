package checkmarx.ast.eclipse.plugin.tests.unit.wrapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import com.checkmarx.ast.asca.ScanResult;
import com.checkmarx.ast.containersrealtime.ContainersRealtimeResults;
import com.checkmarx.ast.iacrealtime.IacRealtimeResults;
import com.checkmarx.ast.ossrealtime.OssRealtimeResults;
import com.checkmarx.ast.project.Project;
import com.checkmarx.ast.secretsrealtime.SecretsRealtimeResults;
import com.checkmarx.ast.wrapper.CxWrapper;
import com.checkmarx.eclipse.common.wrapper.WrapperProvider;

class WrapperProviderTest {

    private final WrapperProvider wrapperProvider = new WrapperProvider();

    @Test
    void testIsAiMcpServerEnabled_forwardsCredentialsAndReturnsWrapperResult() throws Exception {
        try (MockedConstruction<CxWrapper> mocked = mockConstruction(CxWrapper.class,
                (mock, context) -> when(mock.aiMcpServerEnabled()).thenReturn(true))) {

            boolean result = wrapperProvider.isAiMcpServerEnabled("api-key", "--param");

            assertTrue(result);
            assertEquals(1, mocked.constructed().size());
        }
    }

    @Test
    void testIsAiMcpServerEnabled_propagatesFalseWhenDisabled() throws Exception {
        try (MockedConstruction<CxWrapper> mocked = mockConstruction(CxWrapper.class,
                (mock, context) -> when(mock.aiMcpServerEnabled()).thenReturn(false))) {

            boolean result = wrapperProvider.isAiMcpServerEnabled("api-key", "--param");

            assertFalse(result);
        }
    }

    @Test
    void testGetProjects_forwardsLimitAndReturnsWrapperResult() throws Exception {
        Project mockProject = mock(Project.class);
        try (MockedConstruction<CxWrapper> mocked = mockConstruction(CxWrapper.class,
                (mock, context) -> when(mock.projectList("limit=10")).thenReturn(List.of(mockProject)))) {

            List<Project> projects = wrapperProvider.getProjects("limit=10");

            assertEquals(1, projects.size());
            assertSame(mockProject, projects.get(0));
        }
    }

    @Test
    void testTriageGetStates_propagatesExceptionFromWrapper() throws Exception {
        try (MockedConstruction<CxWrapper> mocked = mockConstruction(CxWrapper.class,
                (mock, context) -> when(mock.triageGetStates(false)).thenThrow(new RuntimeException("boom")))) {

            assertThrows(RuntimeException.class, () -> wrapperProvider.triageGetStates(false));
        }
    }

    // ---- Severity threshold overloads: the threshold must reach the CxWrapper call --------------

    @Test
    void testOssRealtimeScan_withThreshold_forwardsThresholdToWrapper() throws Exception {
        OssRealtimeResults expected = mock(OssRealtimeResults.class);
        try (MockedConstruction<CxWrapper> mocked = mockConstruction(CxWrapper.class,
                (mock, context) -> when(mock.ossRealtimeScan("pom.xml", "ignore.json", "high")).thenReturn(expected))) {

            assertSame(expected, wrapperProvider.ossRealtimeScan("pom.xml", "ignore.json", "high"));
        }
    }

    @Test
    void testSecretsRealtimeScan_withThreshold_forwardsThresholdToWrapper() throws Exception {
        SecretsRealtimeResults expected = mock(SecretsRealtimeResults.class);
        try (MockedConstruction<CxWrapper> mocked = mockConstruction(CxWrapper.class,
                (mock, context) -> when(mock.secretsRealtimeScan("a.txt", "ignore.json", "medium")).thenReturn(expected))) {

            assertSame(expected, wrapperProvider.secretsRealtimeScan("a.txt", "ignore.json", "medium"));
        }
    }

    @Test
    void testContainersRealtimeScan_withThreshold_forwardsThresholdToWrapper() throws Exception {
        ContainersRealtimeResults expected = mock(ContainersRealtimeResults.class);
        try (MockedConstruction<CxWrapper> mocked = mockConstruction(CxWrapper.class,
                (mock, context) -> when(mock.containersRealtimeScan("Dockerfile", "ignore.json", "low")).thenReturn(expected))) {

            assertSame(expected, wrapperProvider.containersRealtimeScan("Dockerfile", "ignore.json", "low"));
        }
    }

    @Test
    void testIacRealtimeScan_withThreshold_forwardsThresholdToWrapper() throws Exception {
        IacRealtimeResults expected = mock(IacRealtimeResults.class);
        try (MockedConstruction<CxWrapper> mocked = mockConstruction(CxWrapper.class,
                (mock, context) -> when(mock.iacRealtimeScan("main.tf", "docker", "ignore.json", "info")).thenReturn(expected))) {

            assertSame(expected, wrapperProvider.iacRealtimeScan("main.tf", "docker", "ignore.json", "info"));
        }
    }

    @Test
    void testScanAsca_withThreshold_forwardsThresholdToWrapper() throws Exception {
        ScanResult expected = mock(ScanResult.class);
        try (MockedConstruction<CxWrapper> mocked = mockConstruction(CxWrapper.class,
                (mock, context) -> when(mock.ScanAsca("A.java", true, "Eclipse", null, "critical")).thenReturn(expected))) {

            assertSame(expected, wrapperProvider.scanAsca("A.java", true, "Eclipse", null, "critical"));
        }
    }

    @Test
    void testRealtimeScans_withoutThreshold_keepCallingTheOriginalWrapperMethods() throws Exception {
        // Existing callers (for example the ignore-upkeep scans) must keep using the unfiltered methods.
        OssRealtimeResults oss = mock(OssRealtimeResults.class);
        ScanResult asca = mock(ScanResult.class);
        try (MockedConstruction<CxWrapper> mocked = mockConstruction(CxWrapper.class, (mock, context) -> {
            when(mock.ossRealtimeScan("pom.xml", "")).thenReturn(oss);
            when(mock.ScanAsca("A.java", true, "Eclipse", null)).thenReturn(asca);
        })) {

            assertSame(oss, wrapperProvider.ossRealtimeScan("pom.xml", ""));
            assertSame(asca, wrapperProvider.scanAsca("A.java", true, "Eclipse", null));
        }
    }
}
