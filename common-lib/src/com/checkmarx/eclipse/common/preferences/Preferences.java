package com.checkmarx.eclipse.common.preferences;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.eclipse.core.runtime.Platform;

import com.checkmarx.eclipse.common.listener.IAuthenticationSuccessHandler;
import com.checkmarx.eclipse.common.listener.ILoginTelemetryHandler;
import com.checkmarx.eclipse.common.listener.IMcpInstallHandler;
import com.checkmarx.eclipse.common.listener.IMcpUninstallHandler;
import com.checkmarx.eclipse.common.listener.ISettingsChangeNotifier;
import com.checkmarx.eclipse.common.listener.IWorkspaceScanService;

public class Preferences {

    public static final String QUALIFIER = "com.checkmarx.eclipse";
    public static final String API_KEY = "apiKey";
    public static final String ADDITIONAL_OPTIONS = "additionalOptions";

    // Tracks whether the currently-stored API_KEY has actually been confirmed against
    // the server (Authenticator.doAuthentication succeeded)...
    public static final String CREDENTIALS_VALIDATED = "credentialsValidated";

    // Scanner Preference Keys (from CheckmarxPreferencePage)
    public static final String PREF_ASCA_ENABLED = "scanner.asca.enabled";
    public static final String PREF_OSS_ENABLED = "scanner.oss.enabled";
    public static final String PREF_SECRETS_ENABLED = "scanner.secrets.enabled";
    public static final String PREF_CONTAINERS_ENABLED = "scanner.containers.enabled";
    public static final String PREF_IAC_ENABLED = "scanner.iac.enabled";
    public static final String PREF_CONTAINERS_TOOL = "scanner.containers.tool";

    // Dev Assist severity threshold (see SeverityThreshold); a missing or invalid value means the default (High)
    public static final String PREF_SEVERITY_THRESHOLD = "scanner.severity.threshold";

    // User Preferences (preserved when features toggle) - mirrors JetBrains pattern
    public static final String USER_PREF_ASCA_ENABLED = "userPref.scanner.asca.enabled";
    public static final String USER_PREF_OSS_ENABLED = "userPref.scanner.oss.enabled";
    public static final String USER_PREF_SECRETS_ENABLED = "userPref.scanner.secrets.enabled";
    public static final String USER_PREF_CONTAINERS_ENABLED = "userPref.scanner.containers.enabled";
    public static final String USER_PREF_IAC_ENABLED = "userPref.scanner.iac.enabled";
    public static final String USER_PREFERENCES_SET = "userPreferences.set";

    // Install telemetry state. Like the login keys above, it belongs to the IDE, not to a workspace.
    public static final String PREF_INSTALLATION_ID = "devassist.telemetry.installationId";
    public static final String PREF_PENDING_INSTALL_TIMESTAMP = "devassist.telemetry.pendingInstallTimestamp";

    // Workspace store; login and install-telemetry keys are also kept at IDE level (see IdeScopedPreferenceStore)
    public static final IdeScopedPreferenceStore STORE = new IdeScopedPreferenceStore(QUALIFIER);

    static {
        // Make a newly opened workspace see the IDE-level login and installation id
        STORE.syncFromIdeLevel();
    }

    // Handler for post-authentication UI setup (registered by devassist-lib)
    private static IAuthenticationSuccessHandler authSuccessHandler;

    // Handler that reports login telemetry (registered by devassist-lib)
    private static ILoginTelemetryHandler loginTelemetryHandler;

    // Notifiers for settings changes (registered by main plugin and devassist-lib).
    // A List is used because both bundles register their own notifier for different
    // purposes (UI panel refresh vs. scanner-state sync); a single-slot field would
    // let one registration silently overwrite the other.
    private static final List<ISettingsChangeNotifier> settingsChangeNotifiers = new CopyOnWriteArrayList<>();

    // Service for triggering workspace scans (registered by main plugin)
    private static IWorkspaceScanService workspaceScanService;

    // Handler for installing the Checkmarx MCP server configuration (registered by devassist-lib)
    private static IMcpInstallHandler mcpInstallHandler;

    // Handler for uninstalling the Checkmarx MCP server configuration (registered by devassist-lib)
    private static IMcpUninstallHandler mcpUninstallHandler;

    private Preferences() {
    }

    public static String getPref(String key) {
        return Platform.getPreferencesService().getString(Preferences.QUALIFIER, key, null, null);
    }

    public static String getApiKey() {
        return getPref(API_KEY);
    }

    public static String getAdditionalOptions() {
        return getPref(ADDITIONAL_OPTIONS);
    }

    public static void store(String key, String value) {
        // Replaced Activator call with the ScopedPreferenceStore instance
        STORE.setValue(key, value);
    }

    public static boolean isCredentialsValidated() {
        return STORE.getBoolean(CREDENTIALS_VALIDATED);
    }

    public static void setCredentialsValidated(boolean validated) {
        STORE.setValue(CREDENTIALS_VALIDATED, validated);
    }

    /**
     * Single source of truth for "is the user logged in", independent of which credential
     * type produced that state. Callers across the plugin should check this - not API key
     * presence - so that a future auth method (e.g. OAuth) only needs to set/clear this same
     * flag to plug into every existing authenticated-only code path.
     */
    public static boolean isAuthenticated() {
        return isCredentialsValidated();
    }

    /**
     * Current Dev Assist severity threshold. Returns {@link SeverityThreshold#DEFAULT} (High) when
     * nothing is stored yet or the stored value is not a known level.
     */
    public static SeverityThreshold getSeverityThreshold() {
        return SeverityThreshold.fromValue(STORE.getString(PREF_SEVERITY_THRESHOLD));
    }

    public static void setAuthenticationSuccessHandler(IAuthenticationSuccessHandler handler) {
        authSuccessHandler = handler;
    }

    public static void setLoginTelemetryHandler(ILoginTelemetryHandler handler) {
        loginTelemetryHandler = handler;
    }

    public static ILoginTelemetryHandler getLoginTelemetryHandler() {
        return loginTelemetryHandler;
    }

    public static IAuthenticationSuccessHandler getAuthenticationSuccessHandler() {
        return authSuccessHandler;
    }

    public static void addSettingsChangeNotifier(ISettingsChangeNotifier notifier) {
        settingsChangeNotifiers.add(notifier);
    }

    public static List<ISettingsChangeNotifier> getSettingsChangeNotifiers() {
        return settingsChangeNotifiers;
    }

    public static void setWorkspaceScanService(IWorkspaceScanService service) {
        workspaceScanService = service;
    }

    public static IWorkspaceScanService getWorkspaceScanService() {
        return workspaceScanService;
    }

    public static void setMcpInstallHandler(IMcpInstallHandler handler) {
        mcpInstallHandler = handler;
    }

    public static IMcpInstallHandler getMcpInstallHandler() {
        return mcpInstallHandler;
    }

    public static void setMcpUninstallHandler(IMcpUninstallHandler handler) {
        mcpUninstallHandler = handler;
    }

    public static IMcpUninstallHandler getMcpUninstallHandler() {
        return mcpUninstallHandler;
    }

    // ============================================================================
    // USER PREFERENCES - Preserve user's scanner choices across feature toggles
    // Mirrors JetBrains GlobalSettingsState.setUserPreferences() pattern
    // ============================================================================

    /**
     * Save user's current scanner preferences for preservation when features toggle.
     * Called when user clicks OK/Apply on preferences page, or when a feature is about to disable.
     *
     * @param asca Enable/disable ASCA
     * @param oss Enable/disable OSS
     * @param secrets Enable/disable Secrets
     * @param containers Enable/disable Containers
     * @param iac Enable/disable IaC
     */
    public static void setUserPreferences(boolean asca, boolean oss, boolean secrets,
                                         boolean containers, boolean iac) {
        STORE.setValue(USER_PREF_ASCA_ENABLED, asca);
        STORE.setValue(USER_PREF_OSS_ENABLED, oss);
        STORE.setValue(USER_PREF_SECRETS_ENABLED, secrets);
        STORE.setValue(USER_PREF_CONTAINERS_ENABLED, containers);
        STORE.setValue(USER_PREF_IAC_ENABLED, iac);
        STORE.setValue(USER_PREFERENCES_SET, true);
    }

    /**
     * Restore user's previously saved preferences to current scanner settings.
     * Called when a feature re-enables after being disabled.
     *
     * @return true if preferences were restored, false if no preferences saved
     */
    public static boolean applyUserPreferencesToCurrentSettings() {
        if (!STORE.getBoolean(USER_PREFERENCES_SET)) {
            return false;  // No user preferences saved yet
        }

        boolean asca = STORE.getBoolean(USER_PREF_ASCA_ENABLED);
        boolean oss = STORE.getBoolean(USER_PREF_OSS_ENABLED);
        boolean secrets = STORE.getBoolean(USER_PREF_SECRETS_ENABLED);
        boolean containers = STORE.getBoolean(USER_PREF_CONTAINERS_ENABLED);
        boolean iac = STORE.getBoolean(USER_PREF_IAC_ENABLED);

        // Apply to current settings
        STORE.setValue(PREF_ASCA_ENABLED, asca);
        STORE.setValue(PREF_OSS_ENABLED, oss);
        STORE.setValue(PREF_SECRETS_ENABLED, secrets);
        STORE.setValue(PREF_CONTAINERS_ENABLED, containers);
        STORE.setValue(PREF_IAC_ENABLED, iac);

        return true;
    }

    /**
     * Check if user has any custom preferences saved.
     * Used to determine if this is first time or existing user.
     *
     * @return true if preferences have been saved, false if default state
     */
    public static boolean getUserPreferencesSet() {
        return STORE.getBoolean(USER_PREFERENCES_SET);
    }

    /**
     * Save current scanner settings as user preferences.
     * Called before disabling scanners to preserve user's choices.
     */
    public static void saveCurrentSettingsAsUserPreferences() {
        boolean asca = STORE.getBoolean(PREF_ASCA_ENABLED);
        boolean oss = STORE.getBoolean(PREF_OSS_ENABLED);
        boolean secrets = STORE.getBoolean(PREF_SECRETS_ENABLED);
        boolean containers = STORE.getBoolean(PREF_CONTAINERS_ENABLED);
        boolean iac = STORE.getBoolean(PREF_IAC_ENABLED);

        setUserPreferences(asca, oss, secrets, containers, iac);
    }
}