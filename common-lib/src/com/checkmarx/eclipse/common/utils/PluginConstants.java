package com.checkmarx.eclipse.common.utils;

import com.checkmarx.eclipse.common.events.SettingsTopics;

public class PluginConstants {
	public static final String AGENT_NAME = "Eclipse";
	public static final String CHECKMARX_ONE = "Checkmarx One";
	public static final String EMPTY_STRING = "";
	public static final String SAST = "sast";
	public static final String SCA_DEPENDENCY = "sca";
	public static final String KICS_INFRASTRUCTURE = "kics";
	public static final String RETRIEVING_RESULTS_FOR_SCAN = "Retrieving results for scan id %s...";
	public static final String COMBOBOX_SCAND_ID_PLACEHOLDER = "Select a project or paste a Scan Id here and hit Enter.";
	public static final String COMBOBOX_SCAND_ID_GETTING_SCANS = "Getting scans for the project...";
	public static final String COMBOBOX_SCAND_ID_NO_SCANS_AVAILABLE = "No scans available. Select a project or paste a Scan Id here and hit Enter.";
	public static final String COMBOBOX_BRANCH_CHANGING = "Changing branch...";
	public static final String BTN_OPEN_SETTINGS = "Open Settings";
	public static final String LOADING_CHANGES = "Loading changes...";
	public static final String NO_CHANGES = "No changes...";
	public static final String BTN_UPDATE = "Update";
	public static final String BTN_LOADING = "Loading";
	public static final String DEFAULT_COMMENT_TXT = "Notes (Optional or required based on tenant configuration)";
	public static final String LOADING_BFL = "Loading BFL";
	public static final String BFL_FOUND = "Indicates the Best Fix Location. Speed up your remediation by fixing multiple vulnerabilities at once";
	public static final String BFL_NOT_FOUND = "Best fix Location not available for given results";
	public static final String TOOLBAR_ACTION_PREFERENCES = "Preferences";
	public static final String TOOLBAR_ACTION_CLEAR_RESULTS = "Clear results section";
	public static final String FINDINGS_PROMO_DESCRIPTION = "Checkmarx AI (Cx Assist) provides real-time threat detection and helps you avoid vulnerabilities before they happen.";

	
	/******************************** LOG VIEW: ERRORS ********************************/
	public static final String ERROR_AUTHENTICATING_AST = "An error occurred while trying to authenticate to Checkmarx One: %s";
	public static final String ERROR_GETTING_SCAN_INFO = "An error occurred while getting scan information: %s";
	public static final String ERROR_GETTING_PROJECTS = "An error occurred while getting projects: %s";
	public static final String ERROR_GETTING_BRANCHES = "An error occurred while getting branches for project id %s: %s";
	public static final String ERROR_GETTING_SCANS = "An error occurred while getting scans for project id %s in branch %s: %s";
	public static final String ERROR_GETTING_RESULTS = "An error occurred while getting results for scan id %s: %s";
	public static final String ERROR_OPENING_FILE = "An error occurred while opening file: %s";
	public static final String ERROR_FINDING_FILE = "An error occurred while finding file in workspace: %s";
	public static final String ERROR_GETTING_GIT_BRANCH = "An error occurred while getting git branch: %s";
	public static final String ERROR_BUILDING_CX_WRAPPER = "An error occurred while instantiating a CxWrapper: %s";
	public static final String ERROR_FINDING_OR_DELETING_MARKER = "An error occurred while finding or deleting a marker from Problems View: %s";
	public static final String ERROR_UPDATING_TRIAGE = "An error occurred while updating triage similarity id: %s";
	public static final String ERROR_GETTING_TRIAGE_DETAILS = "An error occurred while getting triage details: %s";
	public static final String ERROR_GETTING_CODEBASHING_DETAILS = "An error occurred while getting codebashing details: %s";
	public static final String ERROR_GETTING_BEST_FIX_LOCATION = "An error occurred while getting the best fix location: %s";
	
	/******************************** LOG VIEW: INFO ********************************/
	public static final String INFO_AUTHENTICATION_STATUS = "Authentication Status: %s";
	public static final String INFO_FETCHING_RESULTS = "Fetching results for scan id %s...";
	public static final String INFO_SCAN_RESULTS_COUNT = "Scan results: %d";
	public static final String INFO_GETTING_SCAN_INFO = "Getting scan info for scan id %s...";
	public static final String INFO_RESULTS_ALREADY_RETRIEVED = "Reverse selection not triggered. Results for scan id %s already retrieved.";
	public static final String INFO_CHANGE_SCAN_EVENT_NOT_TRIGGERED = "Change scan id event not triggered. Request already running: %s. Scan id results already retrieved: %s";
	public static final String INFO_CHANGE_BRANCH_EVENT_NOT_TRIGGERED = "Change branch event not triggered. Branch already selected";
	public static final String INFO_CHANGE_PROJECT_EVENT_NOT_TRIGGERED = "Change project event not triggered. Project already selected";
	public static final String AUTH_SUCCESS_PATTERN = "Successfully authenticated";
	
	/******************************** TREE MESSAGES ********************************/
	public static final String TREE_INVALID_SCAN_ID_FORMAT = "Invalid scan id format.";
	public static final String TREE_NO_RESULTS = "No results.";
	public static final String NO_SCAN_ID_PROVIDED = "No scan id provided.";
	
	/******************************** PREFERENCES ********************************/
	public static final String PREFERENCES_API_KEY = "API key:";
	public static final String PREFERENCES_ADDITIONAL_OPTIONS = "Additional Params:";
	public static final String CONNECT_TO_CHECKMARX = "Connect to Checkmarx";
	public static final String LOGOUT = "Logout";
	public static final String GO_TO_CHECKMARX_ONE_ASSIST = "Go to Checkmarx One Assist";
	public static final String PREFERENCES_HELP_LINK_TEXT = "Checkmarx One Eclipse Plugin Help Page";
	public static final String PREFERENCES_HELP_LINK_URL = "https://checkmarx.com/resource/documents/en/34965-68728-checkmarx-one-eclipse-plugin.html";
	public static final String PREFERENCES_CLI_HELP_LINK_TEXT = "CLI command that supports a set of global flags";
	public static final String PREFERENCES_CLI_HELP_LINK = "https://checkmarx.com/resource/documents/en/34965-68626-global-flags.html";
	public static final String PREFERENCES_VALIDATING_STATE = "Validating...";
	public static final String LOGOUT_CONFIRM_TITLE = "Confirm Logout";
	public static final String LOGOUT_CONFIRM_MESSAGE = "Are you sure you want to logout?";
	public static final String LOGOUT_SUCCESS_MESSAGE = "You have been successfully logged out.";
	public static final String AUTH_SUCCESS_DISPLAY = "You are connected to Checkmarx One";
	// Shown to the user for any authentication failure, regardless of cause - the actual
	// reason is logged (see PreferencesPage.mapAuthResult()), not surfaced in the UI.
	public static final String AUTH_FAILURE_DISPLAY = "Failed to connect to Checkmarx One. Please check your credentials and try again.";
	public static final String TOPIC_APPLY_SETTINGS = SettingsTopics.TOPIC_APPLY_SETTINGS;
	
	/******************************** PROBLEMS VIEW ********************************/
	public static final String PROBLEM_SOURCE_ID = "CheckmarxEclipsePlugin";
	
	/******************************** WIDGET IDS ********************************/
	public static final String DATA_ID_KEY = "org.eclipse.swtbot.widget.key";
	public static final String TRIAGE_SEVERITY_COMBO_ID = "cx.triageSeverityCombo";
	public static final String TRIAGE_STATE_COMBO_ID = "cx.triageStateCombo";
	public static final String TRIAGE_BUTTON_ID = "cx.triageButton";
	public static final String CHANGES_TAB_ID = "cx.changesTab";
	public static final String CODEBASHING_LINK_ID = "cx.codebashingLink";
	public static final String BEST_FIX_LOCATION = "cx.bestFixLocationLabel";
	
	/******************************** Plugin metric settings ********************************/
	public static final int TITLE_LABEL_WIDTH = 23;
	public static final int TITLE_LABEL_HEIGHT = 20;
	public static final int TITLE_TEXT_COMPOSITE_MAX_WIDTH = 553;
	public static final int BFL_TEXT_MAX_WIDTH = 564;
	public static final int BFL_LABEL_HEIGHT = 38;
	
	/********************************** Exit codes ************************************/ //TODO: Move to wrapper
	public static final int EXIT_CODE_LICENSE_NOT_FOUND = 3;
	public static final int EXIT_CODE_LESSON_NOT_FOUND = 4;
	
	/********************************** Codebashing ************************************/
	public static final String CODEBASHING = "Codebashing";
	public static final String CODEBASHING_NO_LESSON = "Currently, this vulnerability has no lesson.";
	public static final String CODEBASHING_NO_LICENSE = "You don't have a license for Codebashing. Please Contact your Admin for the full version implementation. Meanwhile, you can use <a href=\"https://free.codebashing.com\">Codebashing</a>.";

	/********************************** Attack Vector ************************************/
	public static final String ATTACK_VECTOR = "Attack Vector";
	public static final String LEARN_MORE = "Learn More";
	public static final String REMEDIATION_EXAMPLES = "Remediation Examples";
	public static final String LOCATION = "Location";
	public static final String PACKAGE_DATA = "Package Data";
	public static final String LEARN_MORE_RISK = "Risk";
	public static final String LEARN_MORE_CAUSE = "Cause";
	public static final String LEARN_MORE_GENERAL_RECOMMENDATIONS = "General Recommendations";
	public static final String LEARN_MORE_LOADING = "Loading...";
	public static final String ERROR_GETTING_LEARN_MORE = "An error occurred while getting learn more information: %s";
	public static final String GETTING_LEARN_MORE_JOB = "Checkmarx: Getting Learn More information...";
	public static final String NO_REMEDIATION_EXAMPLES = "No remediation examples available.";
	public static final String REMEDIATION_EXAMPLE_TITLE_FORMAT = "%s using %s";
	
	/********************************** Run scan ************************************/
	public static final String CX_CREATING_SCAN = "Checkmarx: Creating scan...";
	public static final String CX_CANCELING_SCAN = "Checkmarx: Canceling scan...";
	public static final String CX_SCAN_TITLE = "Checkmarx scan";
	public static final String CX_SCAN_CANCELED_TITLE = "Scan canceled";
	public static final String CX_SCAN_CANCELED_DESCRIPTION = "Checkmarx scan canceled successfully.";
	public static final String CX_START_SCAN = "Start a scan";
	public static final String CX_CANCEL_RUNNING_SCAN = "Cancel running scan";
	public static final String CX_RUNNING_SCAN = "Checkmarx: Scan running with id %s";
	public static final String NO_FILES_IN_WORKSPACE = "No files in workspace to scan.";
	public static final String CX_SCAN_COMPLETED_STATUS = "completed";
	public static final String CX_SCAN_RUNNING_STATUS = "running";
	public static final String CX_SCAN_FINISHED_TITLE = "Scan finished";
	public static final String CX_SCAN_FINISHED_DESCRIPTION = "Checkmarx scan completed successfully.";
	public static final String CX_SCAN_FINISHED_WITH_STATUS = "Checkmarx scan finished with status %s";
	public static final String CX_LOAD_SCAN_RESULTS = "Load scan results";
	public static final String CX_ERROR_CREATING_SCAN = "An error occurred while creating a scan: %s";
	public static final String CX_ERROR_CANCELING_SCAN = "An error occurred while canceling a scan: %s";
	public static final String CX_ERROR_GETTING_SCAN_INFO = "An error occurred while getting scan information: %s";
	public static final String CX_ERROR_CHECKING_IDE_SCAN_ENABLED = "An error occurred while checking if scanning from IDE is allowed for current tenant: %s";
	public static final String CX_PROJECT_AND_BRANCH_MISMATCH = "Project and branch mismatch";	
	public static final String CX_PROJECT_AND_BRANCH_MISMATCH_QUESTION = "The Git branch and files open in your workspace don't match the branch and project that were previously scanned in this Checkmarx project. Do you want to scan anyway?";	
	public static final String CX_BRANCH_MISMATCH = "Branch mismatch";	
	public static final String CX_BRANCH_MISMATCH_QUESTION = "The Git branch open in your workspace isn't the same as the branch that was previously scanned in this Checkmarx project. Do you want to scan anyway?";	
	public static final String CX_PROJECT_MISMATCH = "Project mismatch";	
	public static final String CX_PROJECT_MISMATCH_QUESTION = "The files open in your workspace don't match the files previously scanned in this Checkmarx project. Do you want to scan anyway?";	
	public static final String CX_REFRESHING_TOOLBAR = "Checkmarx: Refreshing toolbar...";	
	
	/**********************************Checkmarx One Assist************************************/
	public static final String GO_TO_CHECKMARX_ONE = "Go to Checkmarx One";
	public static final String LOGIN_NOTE_CXONE_ASSIST = "To configure Checkmarx One Assist settings, log in to Checkmarx One.";
	public static final String DEVASSIST_PLUGIN_REALTIME_SCANNERS_OSS_TITLE = "Checkmarx Developer Assist Open Source Realtime Scanner (OSS-Realtime): Activate OSS-Realtime";
	public static final String DEVASSIST_PLUGIN_REALTIME_SCANNERS_SECRETS_TITLE = "Checkmarx Developer Assist Secret Detection Realtime Scanner: Activate Secret Detection Realtime";
	public static final String DEVASSIST_PLUGIN_REALTIME_SCANNERS_CONTAINERS_TITLE = "Checkmarx Developer Assist Containers Realtime Scanner: Activate Containers Realtime";
	public static final String DEVASSIST_PLUGIN_REALTIME_SCANNERS_IAC_TITLE = "Checkmarx Developer Assist IAC Realtime Scanner: Activate IAC Realtime";
	public static final String DEVASSIST_PLUGIN_REALTIME_SCANNERS_ASCA_TITLE = "Checkmarx Developer Assist AI Secure Coding Assistant (ASCA): Activate ASCA";
	public static final String DEVASSIST_PLUGIN_REALTIME_SCANNERS_IAC_PREFIX = "Checkmarx Developer Assist IAC Realtime Scanner: Containers Management Tool";
	public static final String DEVASSIST_PLUGIN_WELCOME_TITLE = "Welcome to Checkmarx Developer Assist";
	public static final String CONTAINERS_TOOL_DESCRIPTION = "Select the Containers Management Tool to use for IaC scanning.";
	public static final String OSS_REALTIME_CHECKBOX = "Scans your manifest files as you code";
	public static final String SECRETS_REALTIME_CHECKBOX = "Scans your files for potential secrets and credentials as you code";
	public static final String CONTAINERS_REALTIME_CHECKBOX = "Scans your Docker files and container configurations as you code";
	public static final String IAC_REALTIME_CHECKBOX = "Scans your Infrastructure as Code files as you code";
	public static final String ASCA_CHECKBOX = "Scan your file as you code";
	public static final String[] CONTAINERS_TOOLS = new String[] { "docker", "podman" };

	/**********************************Severity Threshold************************************/
	public static final String DEVASSIST_PLUGIN_REALTIME_SCANNERS_SEVERITY_THRESHOLD_TITLE = "Checkmarx Developer Assist Realtime Scanners: Severity Threshold";
	public static final String SEVERITY_THRESHOLD_DESCRIPTION = "Choose the lowest severity that the realtime scanners should report. Vulnerabilities at this severity and above are included. Changing severity threshold restarts the scan.";
	public static final String SEVERITY_THRESHOLD_HINT_FORMAT = "%s: Realtime scanners will report %s vulnerabilities. Malicious findings are always included.";

	/**********************************Checkmarx MCP************************************/
	public static final String CHECKMARX_MCP_SECTION_TITLE = "Checkmarx : MCP";
	public static final String MCP_DESCRIPTION = "The Model Context Protocol (MCP) provides advanced contextual analysis for secure coding.";
	public static final String INSTALL_MCP_LINK_TEXT = "Install MCP";
	public static final String EDIT_MCP_SETTINGS_LINK_TEXT = "Edit MCP Settings";
	public static final String MCP_INSTALL_UNAVAILABLE_MESSAGE = "MCP install is not available right now. Please try again after the plugin has fully started.";
	public static final String MCP_INSTALLING_STATE = "Installing...";
	public static final String MCP_INSTALL_SUCCESS_MESSAGE = "Checkmarx MCP installed successfully";
	public static final String MCP_ALREADY_UP_TO_DATE_MESSAGE = "MCP configuration is already up to date.";
	public static final String MCP_INSTALL_GENERIC_FAILURE_MESSAGE = "Failed to install Checkmarx MCP. Please try again.";
	public static final String MCP_NOT_AUTHENTICATED_MESSAGE = "You must be connected to Checkmarx One before installing MCP.";
	public static final String MCP_NOT_ENABLED_FOR_TENANT_MESSAGE = "MCP is not enabled for your Checkmarx One tenant.";
	// GitHub Copilot for Eclipse's own MCP preference page - opened by "Edit MCP Settings".
	public static final String COPILOT_MCP_PREFERENCE_PAGE_ID = "com.microsoft.copilot.eclipse.ui.preferences.McpPreferencePage";
}