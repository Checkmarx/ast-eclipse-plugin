package com.checkmarx.eclipse.devassist.backend;

import java.util.ArrayList;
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
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.PlatformUI;

import com.checkmarx.eclipse.common.listener.IWorkspaceScanService;
import com.checkmarx.eclipse.common.preferences.Preferences;
import com.checkmarx.eclipse.common.utils.CxLogger;
import com.checkmarx.eclipse.devassist.backend.ScannerRegistry.ScannerType;
import com.checkmarx.eclipse.devassist.backend.result.ResultPublisher;
import com.checkmarx.eclipse.devassist.common.ScanManager;
import com.checkmarx.eclipse.devassist.common.ScanManager.ScanOutcome;
import com.checkmarx.eclipse.devassist.ignore.IgnoreFileManager;
import com.checkmarx.eclipse.devassist.problems.ProblemHolderService;
import com.checkmarx.eclipse.devassist.ui.findings.ignore.DevAssistIgnoredFindings;

/**
 * Re-runs the realtime scanners after the Dev Assist severity threshold changed, so findings, editor
 * markers and the green gutter match the new threshold.
 * <p>
 * Reuses what the plugin already does when a scanner gets enabled and adds the one thing it lacks:
 * <ol>
 * <li>Files that had findings earlier (the {@link ProblemHolderService} map) are rescanned and always
 * republished, even when nothing is left, so findings hidden by a higher threshold disappear.</li>
 * <li>Then the existing workspace scan runs ({@link IWorkspaceScanService#scanWorkspace()}): it re-scans
 * every OSS manifest file of the open projects and re-schedules the files open in the editors.</li>
 * </ol>
 * The ignore file is never touched here.
 */
public final class SeverityThresholdRescanner {

	private static final String LOG_TAG = "[SEVERITY-THRESHOLD-RESCAN]";
	private static final String PLUGIN_ID = "com.checkmarx.eclipse.plugin";
	private static final QualifiedName REGISTRY_KEY = new QualifiedName(PLUGIN_ID, "scanner-registry");
	private static final QualifiedName STATE_HOLDER_KEY = new QualifiedName(PLUGIN_ID, "state-holder");
	private static final QualifiedName PROBLEM_HOLDER_KEY = new QualifiedName(PLUGIN_ID, "problem-holder");

	private SeverityThresholdRescanner() {
	}

	/**
	 * Rescans after a threshold change. Does nothing when the user is not logged in.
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

		// 1. Remember the files that had findings BEFORE anything is cleared.
		Map<IProject, Set<String>> filesWithFindings = collectFilesWithFindings();

		// 2. Force fresh scans: otherwise unchanged files would be skipped as "already scanned".
		ScanStateCacheClearer.clearForScanners(EnumSet.copyOf(enabledScanners));

		// 3. Rescan those files first, then run the existing workspace scan (OSS manifests, open editors).
		if (filesWithFindings.isEmpty()) {
			finishWithWorkspaceScan();
			return;
		}
		Job job = new RescanFilesJob(filesWithFindings);
		job.addJobChangeListener(new JobChangeAdapter() {
			@Override
			public void done(IJobChangeEvent event) {
				finishWithWorkspaceScan();
			}
		});
		job.setPriority(Job.BUILD);
		job.schedule();
	}

	/** Absolute paths of the files that currently have findings, per open project. */
	static Map<IProject, Set<String>> collectFilesWithFindings() {
		Map<IProject, Set<String>> result = new LinkedHashMap<>();
		for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects()) {
			if (!project.isOpen()) {
				continue;
			}
			try {
				ProblemHolderService holder = (ProblemHolderService) project.getSessionProperty(PROBLEM_HOLDER_KEY);
				if (holder == null) {
					continue;
				}
				Set<String> paths = new LinkedHashSet<>();
				for (Map.Entry<String, List<com.checkmarx.eclipse.devassist.model.ScanIssue>> entry : holder
						.getAllScanIssues().entrySet()) {
					if (entry.getKey() != null && entry.getValue() != null && !entry.getValue().isEmpty()) {
						paths.add(entry.getKey());
					}
				}
				if (!paths.isEmpty()) {
					result.put(project, paths);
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

	private static void finishWithWorkspaceScan() {
		try {
			IWorkspaceScanService scanService = Preferences.getWorkspaceScanService();
			if (scanService != null) {
				scanService.scanWorkspace();
			} else {
				CxLogger.warning(LOG_TAG + " No workspace scan service registered; cannot rescan manifests/editors");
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

	/** Rescans the given files one by one and republishes the results, including empty ones. */
	private static final class RescanFilesJob extends Job {

		private final Map<IProject, Set<String>> filesByProject;

		RescanFilesJob(Map<IProject, Set<String>> filesByProject) {
			super("Checkmarx: applying the severity threshold");
			this.filesByProject = filesByProject;
		}

		@Override
		protected IStatus run(IProgressMonitor monitor) {
			for (Map.Entry<IProject, Set<String>> entry : filesByProject.entrySet()) {
				IProject project = entry.getKey();
				if (monitor.isCanceled()) {
					return Status.CANCEL_STATUS;
				}
				if (!project.isOpen()) {
					continue;
				}
				try {
					rescanProjectFiles(project, new ArrayList<>(entry.getValue()), monitor);
				} catch (Exception e) {
					CxLogger.warning(LOG_TAG + " Rescan failed for project " + project.getName() + ": " + e.getMessage());
				}
			}
			return Status.OK_STATUS;
		}

		private void rescanProjectFiles(IProject project, List<String> paths, IProgressMonitor monitor)
				throws Exception {
			ScannerRegistry registry = (ScannerRegistry) project.getSessionProperty(REGISTRY_KEY);
			DevAssistScanStateHolder stateHolder = (DevAssistScanStateHolder) project
					.getSessionProperty(STATE_HOLDER_KEY);
			if (registry == null || stateHolder == null) {
				CxLogger.warning(LOG_TAG + " Scanner registry/state holder not ready for " + project.getName());
				return;
			}
			// Same reconcile with disk that RealTimeScanJob does before scanning.
			IgnoreFileManager.getInstance(project).refreshFromDisk();
			ScanManager scanManager = new ScanManager(registry, stateHolder);
			Set<String> openEditorPaths = collectOpenEditorPaths();

			for (String path : paths) {
				if (monitor.isCanceled()) {
					return;
				}
				IFile[] files = ResourcesPlugin.getWorkspace().getRoot()
						.findFilesForLocation(Path.fromOSString(path));
				if (files == null || files.length == 0 || !files[0].exists()) {
					continue; // file was deleted or is outside the workspace
				}
				// Files open in an editor are rescanned from the live buffer by the workspace scan that follows.
				if (openEditorPaths.contains(path)) {
					continue;
				}
				try {
					ScanOutcome outcome = scanManager.scanFileWithOutcome(path, monitor);
					if (monitor.isCanceled()) {
						return;
					}
					// Publish whenever a real scan ran, even if nothing is left (clears old findings).
					if (outcome.isScanned()) {
						ResultPublisher.publishResults(files[0], outcome.getIssues());
					}
				} catch (Exception e) {
					CxLogger.warning(LOG_TAG + " Could not rescan " + path + ": " + e.getMessage());
				}
			}
		}
	}
}
