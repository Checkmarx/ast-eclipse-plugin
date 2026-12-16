package checkmarx.ast.eclipse.plugin.tests.unit.devassist.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.checkmarx.eclipse.common.preferences.SeverityThreshold;
import com.checkmarx.eclipse.devassist.backend.SeverityThresholdRescanner;
import com.checkmarx.eclipse.devassist.model.ScanIssue;

/**
 * Tests the pure decisions of the severity threshold change: which files are remembered for the rescan
 * (taken BEFORE everything is cleared) and which earlier findings are put back when a rescan fails.
 */
class SeverityThresholdRescannerTest {

    private static ScanIssue issue(String id, String severity) {
        ScanIssue issue = new ScanIssue();
        issue.setScanIssueId(id);
        issue.setSeverity(severity);
        return issue;
    }

    private static List<String> ids(List<ScanIssue> issues) {
        List<String> ids = new ArrayList<>();
        for (ScanIssue issue : issues) {
            ids.add(issue.getScanIssueId());
        }
        return ids;
    }

    // ---- snapshotOfFilesWithFindings ----

    @Test
    void snapshotKeepsOnlyFilesThatHaveFindings() {
        Map<String, List<ScanIssue>> all = new LinkedHashMap<>();
        all.put("a.java", List.of(issue("1", "HIGH")));
        all.put("empty.java", new ArrayList<>());
        all.put("null.java", null);
        all.put(null, List.of(issue("2", "HIGH")));

        Map<String, List<ScanIssue>> snapshot = SeverityThresholdRescanner.snapshotOfFilesWithFindings(all);

        assertEquals(List.of("a.java"), new ArrayList<>(snapshot.keySet()));
        assertEquals(List.of("1"), ids(snapshot.get("a.java")));
    }

    @Test
    void snapshotOfNullOrEmptyIsEmpty() {
        assertTrue(SeverityThresholdRescanner.snapshotOfFilesWithFindings(null).isEmpty());
        assertTrue(SeverityThresholdRescanner.snapshotOfFilesWithFindings(new LinkedHashMap<>()).isEmpty());
    }

    @Test
    void snapshotIsNotAffectedWhenTheSourceIsClearedAfterwards() {
        // The rescan list must survive clearing the results store.
        List<ScanIssue> source = new ArrayList<>(List.of(issue("1", "HIGH"), issue("2", "LOW")));
        Map<String, List<ScanIssue>> all = new LinkedHashMap<>();
        all.put("a.java", source);

        Map<String, List<ScanIssue>> snapshot = SeverityThresholdRescanner.snapshotOfFilesWithFindings(all);
        source.clear();
        all.clear();

        assertEquals(List.of("a.java"), new ArrayList<>(snapshot.keySet()));
        assertEquals(List.of("1", "2"), ids(snapshot.get("a.java")));
        assertNotSame(source, snapshot.get("a.java"));
    }

    @Test
    void snapshotKeepsFileOrder() {
        Map<String, List<ScanIssue>> all = new LinkedHashMap<>();
        all.put("c.java", List.of(issue("3", "HIGH")));
        all.put("a.java", List.of(issue("1", "HIGH")));
        all.put("b.java", List.of(issue("2", "HIGH")));

        assertEquals(Arrays.asList("c.java", "a.java", "b.java"),
                new ArrayList<>(SeverityThresholdRescanner.snapshotOfFilesWithFindings(all).keySet()));
    }

    // ---- findingsStillShownAt ----

    @Test
    void highThresholdKeepsCriticalAndHighOnly() {
        List<ScanIssue> previous = List.of(issue("c", "CRITICAL"), issue("h", "HIGH"), issue("m", "MEDIUM"),
                issue("l", "LOW"));

        assertEquals(List.of("c", "h"), ids(SeverityThresholdRescanner.findingsStillShownAt(previous,
                SeverityThreshold.HIGH)));
    }

    @Test
    void criticalThresholdKeepsCriticalOnly() {
        List<ScanIssue> previous = List.of(issue("c", "CRITICAL"), issue("h", "HIGH"));

        assertEquals(List.of("c"), ids(SeverityThresholdRescanner.findingsStillShownAt(previous,
                SeverityThreshold.CRITICAL)));
    }

    @Test
    void lowThresholdKeepsEverythingExceptInfo() {
        List<ScanIssue> previous = List.of(issue("c", "CRITICAL"), issue("l", "LOW"), issue("i", "INFO"));

        assertEquals(List.of("c", "l"), ids(SeverityThresholdRescanner.findingsStillShownAt(previous,
                SeverityThreshold.LOW)));
    }

    @Test
    void maliciousOkAndUnknownAreAlwaysKept() {
        List<ScanIssue> previous = List.of(issue("m", "MALICIOUS"), issue("o", "OK"), issue("u", "UNKNOWN"),
                issue("l", "LOW"));

        assertEquals(List.of("m", "o", "u"), ids(SeverityThresholdRescanner.findingsStillShownAt(previous,
                SeverityThreshold.CRITICAL)));
    }

    @Test
    void severityMatchIsCaseInsensitive() {
        List<ScanIssue> previous = List.of(issue("h", "high"), issue("m", "Medium"));

        assertEquals(List.of("h"), ids(SeverityThresholdRescanner.findingsStillShownAt(previous,
                SeverityThreshold.HIGH)));
    }

    @Test
    void missingSeverityIsKept() {
        List<ScanIssue> previous = List.of(issue("n", null), issue("b", "  "));

        assertEquals(List.of("n", "b"), ids(SeverityThresholdRescanner.findingsStillShownAt(previous,
                SeverityThreshold.CRITICAL)));
    }

    @Test
    void nullInputsGiveNothing() {
        assertTrue(SeverityThresholdRescanner.findingsStillShownAt(null, SeverityThreshold.HIGH).isEmpty());
        assertTrue(SeverityThresholdRescanner.findingsStillShownAt(List.of(issue("h", "HIGH")), null).isEmpty());
    }

    @Test
    void nullEntriesAreSkipped() {
        List<ScanIssue> previous = new ArrayList<>();
        previous.add(null);
        previous.add(issue("h", "HIGH"));

        assertEquals(List.of("h"), ids(SeverityThresholdRescanner.findingsStillShownAt(previous,
                SeverityThreshold.HIGH)));
    }

    @Test
    void resultIsACopy() {
        List<ScanIssue> previous = new ArrayList<>(List.of(issue("h", "HIGH")));

        List<ScanIssue> kept = SeverityThresholdRescanner.findingsStillShownAt(previous, SeverityThreshold.HIGH);
        previous.clear();

        assertEquals(List.of("h"), ids(kept));
    }
}
