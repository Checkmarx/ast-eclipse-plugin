package com.checkmarx.eclipse.devassist.backend;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.QualifiedName;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.IJobManager;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.PlatformUI;

import com.checkmarx.eclipse.common.listener.IWorkspaceScanService;
import com.checkmarx.eclipse.common.preferences.Preferences;
import com.checkmarx.eclipse.common.preferences.SeverityThreshold;
import com.checkmarx.eclipse.common.utils.CxLogger;
import com.checkmarx.eclipse.devassist.backend.ScannerRegistry.ScannerType;
import com.checkmarx.eclipse.devassist.backend.listener.ProjectLifecycleListener;
import com.checkmarx.eclipse.devassist.backend.listener.RealTimeScanJob;
import com.checkmarx.eclipse.devassist.backend.result.ResultPublisher;
import com.checkmarx.eclipse.devassist.common.ScanManager;
import com.checkmarx.eclipse.devassist.common.ScanManager.ScanOutcome;
import com.checkmarx.eclipse.devassist.ignore.IgnoreFileManager;
import com.checkmarx.eclipse.devassist.model.ScanIssue;
import com.checkmarx.eclipse.devassist.problems.ProblemDecorator;
import com.checkmarx.eclipse.devassist.problems.ProblemHolderService;
import com.checkmarx.eclipse.devassist.ui.findings.ignore.DevAssistIgnoredFindings;
import com.checkmarx.eclipse.devassist.ui.findings.marker.MarkerIssueMapper;

/**
 * Applies a changed Dev Assist severity threshold: every finding is removed straight away and the
 * results that match the new threshold appear again as the scans finish.
 * <p>
 * Order of work (all in one background job, so the preference dialog is never blocked):
 * <ol>
 * <li>Scans that are still running (real-time editor scans, workspace scans) are cancelled and awaited,
 * so a scan started under the old threshold cannot publish its result after the clear.</li>
 * <li>The files that had findings are remembered (with their findings) BEFORE anything is cleared.</li>
 * <li>The scan-state cache is cleared, so unchanged files are not skipped as "already scanned".</li>
 * <li>All findings are removed: the results store, the editor gutter icons / underlines and the
 * markers of every file that had findings. The Findings view empties.</li>
 * <li>The files open in the editors are rescanned first (and awaited, up to a time limit), so their
 * results show up before anything else.</li>
 * <li>The other remembered files are rescanned one by one and each result is published as it arrives. If
 * a file's rescan fails or is skipped, its previous findings that still fit the new threshold are put
 * back, so a failed scan never leaves a file blank.</li>
 * <li>Then the rest of the workspace scan runs ({@link IWorkspaceScanService#scanOpenProjects()}): it
 * re-scans every OSS manifest file of the open projects.</li>
 * </ol>
 * The ignore file is never touched here.
 */
public final class SeverityThresholdRescanner {

	private static final String LOG_TAG = "[SEVERITY-THRESHOLD-RESCAN]";
	private static final String PLUGIN_ID = "com.checkmarx.eclipse.plugin";
	private static final QualifiedName REGISTRY_KEY = new QualifiedName(PLUGIN_ID, "scanner-registry");
	private static final QualifiedName STATE_HOLDER_KEY = new QualifiedName(PLUGIN_ID, "state-holder");
	private static final QualifiedName PROBLEM_HOLDER_KEY = new QualifiedName(PLUGIN_ID, "problem-holder");

	/** Job families of the scans that must be stopped before the findings are cleared. */
	private static final Object[] RUNNING_SCAN_FAMILIES = { RealTimeScanJob.SCAN_FAMILY,
			ProjectLifecycleListener.WORKSPACE_SCAN_FAMILY };

	/** Longest time to wait for cancelled scans to end; a hung CLI call must not block the threshold change. */
	private static final long CANCEL_WAIT_TIMEOUT_MS = 30_000L;
	private static final long CANCEL_WAIT_POLL_MS = 100L;

	/** Longest time to wait for the open-file scans before the workspace scan starts anyway. */
	private static final long OPEN_FILES_WAIT_TIMEOUT_MS = 120_000L;

	private SeverityThresholdRescanner() {
	}

	/**
	 * Applies the new threshold. Does nothing when the user is not logged in.
	 *
	 * @param enabledScanners scanners that are currently enabled (their cached scan state is cleared)
	 */
	public static void rescan(Set<ScannerType> enabledScanners) {
		if (!Preferences.isAuthenticated()) {
			CxLogger.info(LOG_TAG + " Not authenticated - skipping rescan");
			return;
		}
		if (enabledScanners == null || enabledScanners.isEmpty()) {
			CxLogger.info(LOG_TAG + " No scanner enabled - only refreshing the ignored findings page");
			refreshIgnoredFindingsPage();
			return;
		}

		Job job = new ApplyThresholdJob(EnumSet.copyOf(enabledScanners));
		job.setPriority(Job.BUILD);
		job.schedule();
	}

	// ---------------------------------------------------------------------------------------------
	// Pure helpers (no Eclipse runtime needed, unit tested)
	// ---------------------------------------------------------------------------------------------

	/**
	 * Copy of the entries that really hold findings. Files whose list is null or empty, and null keys, are
	 * dropped. The lists are copied, so later changes to the source do not affect the snapshot.
	 */
	public static Map<String, List<ScanIssue>> snapshotOfFilesWithFindings(Map<String, List<ScanIssue>> all) {
		Map<String, List<ScanIssue>> snapshot = new LinkedHashMap<>();
		if (all == null) {
			return snapshot;
		}
		for (Map.Entry<String, List<ScanIssue>> entry : all.entrySet()) {
			if (entry.getKey() != null && entry.getValue() != null && !entry.getValue().isEmpty()) {
				snapshot.put(entry.getKey(), new ArrayList<>(entry.getValue()));
			}
		}
		return snapshot;
	}

	/**
	 * The previous findings that are still shown at the given threshold. Used to put findings back when a
	 * file's rescan fails, so the file is not left blank. A null list or a null entry gives nothing.
	 */
	public static List<ScanIssue> findingsStillShownAt(List<ScanIssue> previous, SeverityThreshold threshold) {
		if (previous == null || threshold == null) {
			return Collections.emptyList();
		}
		List<ScanIssue> kept = new ArrayList<>();
		for (ScanIssue issue : previous) {
			if (issue != null && threshold.includes(issue.getSeverity())) {
				kept.add(issue);
			}
		}
		return kept;
	}

	// ---------------------------------------------------------------------------------------------

	/** Findings per absolute file path, for every open project that has any. */
	static Map<IProject, Map<String, List<ScanIssue>>> collectFindingsSnapshot() {
		Map<IProject, Map<String, List<ScanIssue>>> result = new LinkedHashMap<>();
		for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects()) {
			if (!project.isOpen()) {
				continue;
			}
			try {
				ProblemHolderService holder = (ProblemHolderService) project.getSessionProperty(PROBLEM_HOLDER_KEY);
				if (holder == null) {
					continue;
				}
				Map<String, List<ScanIssue>> snapshot = snapshotOfFilesWithFindings(holder.getAllScanIssues());
				if (!snapshot.isEmpty()) {
					result.put(project, snapshot);
				}
			} catch (Exception e) {
				CxLogger.warning(LOG_TAG + " Could not read findings of project " + project.getName() + ": "
						+ e.getMessage());
			}
		}
		return result;
	}

	/** OS paths of the files currently open in an editor. */
	static Set<String> collectOpenEditorPaths() {
		Set<String> paths = new LinkedHashSet<>();
		try {
			if (!PlatformUI.isWorkbenchRunning()) {
				return paths;
			}
			for (org.eclipse.ui.IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows()) {
				for (org.eclipse.ui.IWorkbenchPage page : window.getPages()) {
					for (org.eclipse.ui.IEditorReference ref : page.getEditorReferences()) {
						try {
							IFile file = ref.getEditorInput().getAdapter(IFile.class);
							if (file != null && file.getLocation() != null) {
								paths.add(file.getLocation().toOSString());
							}
						} catch (Exception e) {
							// editor input not available: treat as not open
						}
					}
				}
			}
		} catch (Exception e) {
			CxLogger.warning(LOG_TAG + " Could not read open editors: " + e.getMessage());
		}
		return paths;
	}

	private static IFile findFile(String path) {
		IFile[] files = ResourcesPlugin.getWorkspace().getRoot().findFilesForLocation(Path.fromOSString(path));
		return (files != null && files.length > 0 && files[0].exists()) ? files[0] : null;
	}

	/** Cancels the running scans and waits (bounded) until they have ended. */
	private static void cancelRunningScans(IProgressMonitor monitor) {
		IJobManager jobManager = Job.getJobManager();
		for (Object family : RUNNING_SCAN_FAMILIES) {
			jobManager.cancel(family);
		}
		long deadline = System.currentTimeMillis() + CANCEL_WAIT_TIMEOUT_MS;
		try {
			while (anyJobAlive(jobManager)) {
				if (monitor.isCanceled()) {
					return;
				}
				if (System.currentTimeMillis() > deadline) {
					CxLogger.warning(LOG_TAG + " Cancelled scans did not end within " + CANCEL_WAIT_TIMEOUT_MS
							+ " ms - continuing anyway");
					return;
				}
				Thread.sleep(CANCEL_WAIT_POLL_MS);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private static boolean anyJobAlive(IJobManager jobManager) {
		for (Object family : RUNNING_SCAN_FAMILIES) {
			if (jobManager.find(family).length > 0) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Removes every finding of the snapshot: results store (the Findings view empties through its update
	 * event), editor gutter icons / underlines and markers. Files with an ignore entry keep their
	 * "ignored" gutter icon (the decorator draws it again).
	 */
	private static void clearFindings(Map<IProject, Map<String, List<ScanIssue>>> snapshot) {
		for (IProject project : snapshot.keySet()) {
			try {
				ProblemHolderService holder = (ProblemHolderService) project.getSessionProperty(PROBLEM_HOLDER_KEY);
				if (holder != null) {
					holder.clearAll();
				}
			} catch (Exception e) {
				CxLogger.warning(LOG_TAG + " Could not clear findings of project " + project.getName() + ": "
						+ e.getMessage());
			}
		}

		Runnable clearEditors = () -> {
			for (Map<String, List<ScanIssue>> files : snapshot.values()) {
				for (String path : files.keySet()) {
					try {
						IFile file = findFile(path);
						if (file == null) {
							continue;
						}
						// Markers are removed here as well: the decorator returns early for a file that is not open.
						MarkerIssueMapper.clearAllMarkers(file);
						ProblemDecorator.decorateEditor(file, Collections.emptyList());
					} catch (Exception e) {
						CxLogger.warning(LOG_TAG + " Could not clear decorations of " + path + ": " + e.getMessage());
					}
				}
			}
		};
		runOnUiThread(clearEditors);
	}

	/** Runs on the UI thread and waits for it; runs directly when there is no usable display. */
	private static void runOnUiThread(Runnable runnable) {
		try {
			if (PlatformUI.isWorkbenchRunning()) {
				Display display = PlatformUI.getWorkbench().getDisplay();
				if (display != null && !display.isDisposed()) {
					display.syncExec(runnable);
					return;
				}
			}
		} catch (Exception e) {
			CxLogger.warning(LOG_TAG + " UI thread not available: " + e.getMessage());
		}
		runnable.run();
	}

	/** Rescans the files open in the editors and waits (bounded) until their scans have ended. */
	private static void scanOpenFilesFirst(IProgressMonitor monitor) {
		try {
			IWorkspaceScanService scanService = Preferences.getWorkspaceScanService();
			if (scanService == null) {
				return;
			}
			scanService.scanOpenEditors();
			IJobManager jobManager = Job.getJobManager();
			long deadline = System.currentTimeMillis() + OPEN_FILES_WAIT_TIMEOUT_MS;
			while (jobManager.find(RealTimeScanJob.SCAN_FAMILY).length > 0 && !monitor.isCanceled()
					&& System.currentTimeMillis() < deadline) {
				Thread.sleep(CANCEL_WAIT_POLL_MS);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (Exception e) {
			CxLogger.warning(LOG_TAG + " Open files rescan failed: " + e.getMessage());
		}
	}

	private static void finishWithWorkspaceScan() {
		try {
			IWorkspaceScanService scanService = Preferences.getWorkspaceScanService();
			if (scanService != null) {
				// The open editors were already rescanned first (scanOpenFilesFirst).
				scanService.scanOpenProjects();
			} else {
				CxLogger.warning(LOG_TAG + " No workspace scan service registered; cannot rescan manifests");
			}
		} catch (Exception e) {
			CxLogger.warning(LOG_TAG + " Workspace rescan failed: " + e.getMessage());
		}
		refreshIgnoredFindingsPage();
	}

	/** The ignored findings page filters by the threshold in the UI only; redraw it with the new value. */
	private static void refreshIgnoredFindingsPage() {
		try {
			if (!PlatformUI.isWorkbenchRunning()) {
				return;
			}
			Display display = PlatformUI.getWorkbench().getDisplay();
			if (display != null && !display.isDisposed()) {
				display.asyncExec(DevAssistIgnoredFindings::refreshIfOpen);
			}
		} catch (Exception e) {
			CxLogger.warning(LOG_TAG + " Could not refresh the ignored findings page: " + e.getMessage());
		}
	}

	/** Cancels running scans, clears every finding, rescans open files, the other files that had findings, then the workspace. */
	private static final class ApplyThresholdJob extends Job {

		private final Set<ScannerType> enabledScanners;

		ApplyThresholdJob(Set<ScannerType> enabledScanners) {
			super("Checkmarx: applying the severity threshold");
			this.enabledScanners = enabledScanners;
		}

		@Override
		protected IStatus run(IProgressMonitor monitor) {
			try {
				// 1. Stop scans that started under the old threshold, so they cannot publish after the clear.
				cancelRunningScans(monitor);

				// 2. Remember the files (and their findings) BEFORE anything is cleared.
				Map<IProject, Map<String, List<ScanIssue>>> snapshot = collectFindingsSnapshot();

				// 3. Force fresh scans: otherwise unchanged files would be skipped as "already scanned".
				ScanStateCacheClearer.clearForScanners(enabledScanners);

				// 4. Remove all findings now; the new results arrive as the scans finish.
				clearFindings(snapshot);

				// 5. Open files first, then the other files that had findings, then the OSS manifests.
				scanOpenFilesFirst(monitor);
				if (!snapshot.isEmpty()) {
					rescanFiles(snapshot, monitor);
				}
				if (monitor.isCanceled()) {
					return Status.CANCEL_STATUS;
				}
			} catch (Exception e) {
				CxLogger.error(LOG_TAG + " Applying the severity threshold failed: " + e.getMessage(), e);
			}
			// Always run the workspace scan, also after a failure above, so the view does not stay empty.
			finishWithWorkspaceScan();
			return Status.OK_STATUS;
		}

		private void rescanFiles(Map<IProject, Map<String, List<ScanIssue>>> snapshot, IProgressMonitor monitor) {
			for (Map.Entry<IProject, Map<String, List<ScanIssue>>> entry : snapshot.entrySet()) {
				IProject project = entry.getKey();
				if (monitor.isCanceled()) {
					return;
				}
				if (!project.isOpen()) {
					continue;
				}
				try {
					rescanProjectFiles(project, entry.getValue(), monitor);
				} catch (Exception e) {
					CxLogger.warning(LOG_TAG + " Rescan failed for project " + project.getName() + ": " + e.getMessage());
					restoreFindings(project, entry.getValue(), entry.getValue().keySet());
				}
			}
		}

		private void rescanProjectFiles(IProject project, Map<String, List<ScanIssue>> previous,
				IProgressMonitor monitor) throws Exception {
			ScannerRegistry registry = (ScannerRegistry) project.getSessionProperty(REGISTRY_KEY);
			DevAssistScanStateHolder stateHolder = (DevAssistScanStateHolder) project
					.getSessionProperty(STATE_HOLDER_KEY);
			if (registry == null || stateHolder == null) {
				CxLogger.warning(LOG_TAG + " Scanner registry/state holder not ready for " + project.getName());
				restoreFindings(project, previous, previous.keySet());
				return;
			}
			// Same reconcile with disk that RealTimeScanJob does before scanning.
			IgnoreFileManager.getInstance(project).refreshFromDisk();
			ScanManager scanManager = new ScanManager(registry, stateHolder);
			Set<String> openEditorPaths = collectOpenEditorPaths();

			for (String path : new ArrayList<>(previous.keySet())) {
				if (monitor.isCanceled()) {
					return;
				}
				IFile file = findFile(path);
				if (file == null) {
					continue; // file was deleted or is outside the workspace
				}
				// Files open in an editor were already rescanned from the live buffer (scanOpenFilesFirst).
				if (openEditorPaths.contains(path)) {
					continue;
				}
				try {
					ScanOutcome outcome = scanManager.scanFileWithOutcome(path, monitor);
					if (outcome.isScanned() && !monitor.isCanceled()) {
						// A real scan ran: publish it, even when nothing is left.
						ResultPublisher.publishResults(file, outcome.getIssues());
					} else {
						// Skipped, cancelled or failed: do not leave the file blank.
						restoreFindings(project, previous, Collections.singleton(path));
					}
				} catch (Exception e) {
					CxLogger.warning(LOG_TAG + " Could not rescan " + path + ": " + e.getMessage());
					restoreFindings(project, previous, Collections.singleton(path));
				}
			}
		}

		/** Puts back the earlier findings of the given files that still fit the new threshold. */
		private void restoreFindings(IProject project, Map<String, List<ScanIssue>> previous,
				java.util.Collection<String> paths) {
			SeverityThreshold threshold = Preferences.getSeverityThreshold();
			for (String path : new ArrayList<>(paths)) {
				try {
					IFile file = findFile(path);
					if (file == null) {
						continue;
					}
					List<ScanIssue> kept = findingsStillShownAt(previous.get(path), threshold);
					if (!kept.isEmpty()) {
						ResultPublisher.publishResults(file, kept);
					}
				} catch (Exception e) {
					CxLogger.warning(LOG_TAG + " Could not restore findings of " + path + ": " + e.getMessage());
				}
			}
		}
	}
}
