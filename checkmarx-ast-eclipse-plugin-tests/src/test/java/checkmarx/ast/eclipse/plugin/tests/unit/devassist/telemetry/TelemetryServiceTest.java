package checkmarx.ast.eclipse.plugin.tests.unit.devassist.telemetry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.checkmarx.ast.telemetry.TelemetryEvent;
import com.checkmarx.eclipse.devassist.model.ScanEngine;
import com.checkmarx.eclipse.devassist.model.ScanIssue;
import com.checkmarx.eclipse.devassist.model.Vulnerability;
import com.checkmarx.eclipse.devassist.telemetry.TelemetryService;

/**
 * Verifies the telemetry events built for login, scan and remediation (AST-184122).
 */
class TelemetryServiceTest {

    private static void assertCommonFields(TelemetryEvent event) {
        assertEquals("Eclipse", event.getAgent());
        assertEquals("IDE", event.getPluginType());
        assertFalse(event.getCxPluginVersion() == null || event.getCxPluginVersion().isEmpty());
        assertEquals("DevAssist", event.getEventAttributes().get("pluginName"));
    }

    @Test
    void loginSuccess() {
        TelemetryEvent event = TelemetryService.buildLoginEvent(true, null);

        assertCommonFields(event);
        assertEquals("authentication", event.getEventType());
        assertEquals("authentication", event.getSubType());
        assertEquals("success", event.getStatus());
        assertEquals("Authentication successful.", event.getStatusResult());
        assertEquals("APIKey", event.getEventAttributes().get("authMethod"));
        assertFalse(event.getEventAttributes().get("loginTimestamp").isEmpty());
        java.time.Instant.parse(event.getEventAttributes().get("loginTimestamp"));
    }

    @Test
    void installEventCarriesIdAndTimestamp() {
        TelemetryEvent event = TelemetryService.buildInstallEvent("eclipse-1234", "2026-11-19T08:00:00Z");

        assertCommonFields(event);
        assertEquals("install", event.getEventType());
        assertEquals("installation", event.getSubType());
        assertEquals("success", event.getStatus());
        assertEquals("Plugin installed successfully.", event.getStatusResult());
        assertEquals("eclipse-1234", event.getEventAttributes().get("installationId"));
        assertEquals("2026-11-19T08:00:00Z", event.getEventAttributes().get("installationTimestamp"));
    }

    @Test
    void loginFailureCarriesSanitizedReason() {
        TelemetryEvent event = TelemetryService.buildLoginEvent(false, "bad key apikey=abc123 expired");

        assertEquals("failure", event.getStatus());
        assertEquals("Authentication failed. Reason: bad key apikey=*** expired, Error Code: N/A",
                event.getStatusResult());
    }

    @Test
    void scanEventCountsSeveritiesWithoutSeparateSeverity() {
        TelemetryEvent event = TelemetryService.buildScanEvent("oss",
                Arrays.asList("High", "High", "Medium", "Malicious", "Unknown", "OK", null));

        assertCommonFields(event);
        assertEquals("scan", event.getEventType());
        assertEquals("scantriggered", event.getSubType());
        assertEquals("success", event.getStatus());
        assertEquals("oss", event.getEngine());
        assertNull(event.getProblemSeverity());
        assertEquals(Integer.valueOf(6), event.getTotalCount());
        assertEquals("Critical=1, High=2, Medium=1, Low=0, Info=2", event.getStatusResult());
        assertEquals("v2", event.getApiVersion());
        assertEquals("v2", event.getEventAttributes().get("apiVersion"));
    }

    @Test
    void scanWithoutFindingsIsStillReported() {
        TelemetryEvent event = TelemetryService.buildScanEvent("secrets", Collections.emptyList());

        assertEquals("success", event.getStatus());
        assertNull(event.getProblemSeverity());
        assertEquals(Integer.valueOf(0), event.getTotalCount());
        assertEquals("Critical=0, High=0, Medium=0, Low=0, Info=0", event.getStatusResult());
    }

    @Test
    void scanFailure() {
        TelemetryEvent event = TelemetryService.buildScanFailureEvent("iac", "boom");

        assertEquals("scan", event.getEventType());
        assertEquals("failure", event.getStatus());
        assertEquals("iac", event.getEngine());
        assertEquals("Scan failed. Reason: boom, Error Code: N/A", event.getStatusResult());
    }

    @Test
    void remediationEventHasModeAndVulnerabilityId() {
        TelemetryEvent event = TelemetryService.buildClickEvent("Click", "fixWithAIChat", "oss",
                "CVE-2024-1", "success", "");

        assertCommonFields(event);
        assertEquals("Click", event.getEventType());
        assertEquals("fixWithAIChat", event.getSubType());
        assertEquals("Copilot", event.getAiProvider());
        assertEquals("oss", event.getEngine());
        assertNull(event.getProblemSeverity());
        assertEquals(Integer.valueOf(1), event.getTotalCount());
        assertEquals("DevAssist", event.getEventAttributes().get("remediationMode"));
        assertEquals("CVE-2024-1", event.getEventAttributes().get("vulnerabilityId"));
        assertEquals("Remediation completed successfully.", event.getStatusResult());
    }

    @Test
    void clickEventAndScanEventCarryRepoUrl() {
        assertEquals("https://github.com/org/repo", TelemetryService.buildClickEvent("click", "fixWithAIChat", "oss",
                "x@1", "success", "", "https://github.com/org/repo").getRepoUrl());
        assertEquals("https://github.com/org/repo", TelemetryService.buildScanEvent("oss", Collections.emptyList(),
                "https://github.com/org/repo").getRepoUrl());
    }

    @Test
    void gitRemoteResolverReadsOriginAndStripsCredentials() throws java.io.IOException {
        // Plain temp dir instead of @TempDir: the Tycho test runtime has no TempDir ParameterResolver.
        java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("cx-telemetry-test");
        try {
            java.nio.file.Path git = java.nio.file.Files.createDirectories(dir.resolve(".git"));
            java.nio.file.Files.write(git.resolve("config"), Arrays.asList("[core]", "	bare = false",
                    "[remote \"upstream\"]", "	url = https://github.com/other/repo.git",
                    "[remote \"origin\"]", "	url = https://user:tok@github.com/org/repo.git"));
            java.nio.file.Path file = java.nio.file.Files.createDirectories(dir.resolve("src")).resolve("a.java");

            assertEquals("https://github.com/org/repo",
                    com.checkmarx.eclipse.devassist.telemetry.GitRemoteResolver.resolve(file.toString()));
            assertNull(com.checkmarx.eclipse.devassist.telemetry.GitRemoteResolver.resolve(null));
        } finally {
            try (java.util.stream.Stream<java.nio.file.Path> walk = java.nio.file.Files.walk(dir)) {
                walk.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    @Test
    void remediationEventOmitsBlankVulnerabilityId() {
        TelemetryEvent event = TelemetryService.buildClickEvent("Click", "fixWithAIChat", "secrets", "  ",
                "failure", "Remediation failed. Reason: x, Error Code: N/A");

        assertFalse(event.getEventAttributes().containsKey("vulnerabilityId"));
        assertEquals("failure", event.getStatus());
    }

    @Test
    void otherClickEventsHaveNoRemediationAttributes() {
        TelemetryEvent event = TelemetryService.buildClickEvent("click", "viewDetails", "oss", "CVE-1",
                "success", "");

        assertFalse(event.getEventAttributes().containsKey("remediationMode"));
        assertNull(event.getApiVersion());
    }

    @Test
    void viewDetailsIgnoreAndIgnoreAllCarryStatusResultAndVulnerabilityId() {
        for (String subType : new String[] { "viewDetails", "ignore", "ignoreAll" }) {
            TelemetryEvent event = TelemetryService.buildClickEvent("click", subType, "oss", "pkg@1.0",
                    "success", "");

            assertEquals(subType, event.getSubType());
            assertEquals("pkg@1.0", event.getEventAttributes().get("vulnerabilityId"));
            assertNotNull(event.getStatusResult());
            assertFalse(event.getStatusResult().isEmpty());
        }
    }

    @Test
    void gitRemoteUrlLosesCredentialsAndGitSuffix() {
        assertEquals("https://github.com/org/repo",
                com.checkmarx.eclipse.devassist.telemetry.GitRemoteResolver
                        .stripCredentials("https://user:tok@github.com/org/repo.git"));
        assertEquals("https://github.com/org/repo",
                com.checkmarx.eclipse.devassist.telemetry.GitRemoteResolver
                        .stripCredentials("https://github.com/org/repo.git/"));
    }

    @Test
    void clickEventsCountOneUnlessToldOtherwise() {
        assertEquals(Integer.valueOf(1),
                TelemetryService.buildClickEvent("click", "ignore", "oss", "p@1", "success", "").getTotalCount());
        assertEquals(Integer.valueOf(4), TelemetryService
                .buildClickEvent("click", "ignoreAll", "oss", "p@1", "success", "", null, 4).getTotalCount());
    }

    @Test
    void scanFailureReasonFallsBackToClassName() {
        assertEquals("docker not running", TelemetryService.scanFailureReason(new RuntimeException("docker not running")));
        assertEquals("IllegalStateException", TelemetryService.scanFailureReason(new IllegalStateException()));
        assertEquals("IllegalStateException", TelemetryService.scanFailureReason(new IllegalStateException("  ")));
        assertEquals("unknown", TelemetryService.scanFailureReason(null));
    }

    @Test
    void cancelledScansAreNotFailures() {
        assertTrue(TelemetryService.isCancellation(new InterruptedException()));
        assertTrue(TelemetryService.isCancellation(new RuntimeException("wrapped", new java.io.InterruptedIOException())));
        assertFalse(TelemetryService.isCancellation(new RuntimeException("container engine not running")));
        assertFalse(TelemetryService.isCancellation(null));
    }

    @Test
    void sanitizeRemovesCredentialsAndTruncates() {
        assertEquals("https://***@host/x", TelemetryService.sanitize("https://user:pw@host/x"));
        assertEquals("Bearer ***", TelemetryService.sanitize("Bearer abc.def"));
        assertEquals(256, TelemetryService.sanitize("a ".repeat(400)).length());
    }

    private static ScanIssue issue(ScanEngine engine, String title, String... cves) {
        ScanIssue issue = new ScanIssue();
        issue.setScanEngine(engine);
        issue.setTitle(title);
        java.util.List<Vulnerability> vulns = new java.util.ArrayList<>();
        for (String cve : cves) {
            Vulnerability v = new Vulnerability();
            v.setCve(cve);
            vulns.add(v);
        }
        issue.setVulnerabilities(vulns);
        return issue;
    }

    @Test
    void vulnerabilityIdIsFirstNonBlankCveForOssAndContainers() {
        assertEquals("CVE-2021-44228",
                TelemetryService.vulnerabilityIdOf(issue(ScanEngine.OSS, "lodash", " ", "CVE-2021-44228", "CVE-2")));
        assertEquals("CVE-2023-0001",
                TelemetryService.vulnerabilityIdOf(issue(ScanEngine.CONTAINERS, "nginx", "CVE-2023-0001")));
    }

    @Test
    void vulnerabilityIdFallsBackWhenNoCve() {
        ScanIssue oss = issue(ScanEngine.OSS, "lodash", " ");
        oss.setPackageVersion("4.17.20");
        assertEquals("lodash@4.17.20", TelemetryService.vulnerabilityIdOf(oss));
        assertEquals("lodash", TelemetryService.vulnerabilityIdOf(issue(ScanEngine.OSS, "lodash")));

        ScanIssue container = issue(ScanEngine.CONTAINERS, "nginx");
        container.setImageTag("1.25");
        assertEquals("nginx:1.25", TelemetryService.vulnerabilityIdOf(container));

        ScanIssue nullList = issue(ScanEngine.OSS, "lodash");
        nullList.setVulnerabilities(null);
        assertEquals("lodash", TelemetryService.vulnerabilityIdOf(nullList));
    }

    @Test
    void vulnerabilityIdIgnoresCveForOtherEngines() {
        assertEquals("AWS key", TelemetryService.vulnerabilityIdOf(issue(ScanEngine.SECRETS, "AWS key", "CVE-1")));
        assertEquals("Open port", TelemetryService.vulnerabilityIdOf(issue(ScanEngine.IAC, "Open port", "CVE-1")));
    }
}
