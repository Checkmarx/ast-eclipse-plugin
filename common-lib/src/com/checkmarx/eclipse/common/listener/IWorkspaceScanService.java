package com.checkmarx.eclipse.common.listener;

/**
 * Service for triggering workspace scans after authentication.
 *
 * Allows AuthenticationSuccessHandler (devassist-lib) to trigger workspace scans
 * without importing ProjectLifecycleListener or PluginStartup from main plugin.
 */
public interface IWorkspaceScanService {

	/**
	 * Scan all open projects in the workspace.
	 * Called after successful authentication to ensure all open projects
	 * are scanned with the newly authenticated credentials.
	 */
	void scanWorkspace();

	/**
	 * Rescan only the files that are open in the editors (real-time scanners).
	 * {@link #scanWorkspace()} does this as its second half.
	 */
	void scanOpenEditors();

	/**
	 * Rescan only the open projects (OSS manifests), without the open editors.
	 * {@link #scanWorkspace()} does this as its first half.
	 */
	void scanOpenProjects();
}
