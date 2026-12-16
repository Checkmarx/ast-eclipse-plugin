package com.checkmarx.eclipse.common.preferences;

import java.util.Set;

import org.eclipse.core.runtime.preferences.ConfigurationScope;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.IScopeContext;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.osgi.service.prefs.BackingStoreException;

import com.checkmarx.eclipse.common.utils.CxLogger;

/**
 * Workspace preference store whose login and install-telemetry keys are also kept at IDE level.
 * <p>
 * Eclipse saves {@code InstanceScope} preferences per workspace, so a new workspace used to start
 * logged out and look like a fresh installation. The keys in {@link #IDE_LEVEL_KEYS} are therefore
 * mirrored into {@code ConfigurationScope} (shared by every workspace opened with the same Eclipse
 * installation) whenever they change, and copied back into the workspace store when a workspace
 * opens ({@link #syncFromIdeLevel()}). Every other key - for example the scanner toggles - stays
 * in the workspace only, and callers keep using this store exactly as before.
 */
public class IdeScopedPreferenceStore extends ScopedPreferenceStore {

    /** Keys that belong to the IDE rather than to a workspace. */
    static final Set<String> IDE_LEVEL_KEYS = Set.of(
            Preferences.API_KEY,
            Preferences.ADDITIONAL_OPTIONS,
            Preferences.CREDENTIALS_VALIDATED,
            Preferences.PREF_INSTALLATION_ID,
            Preferences.PREF_PENDING_INSTALL_TIMESTAMP);

    private final IScopeContext workspaceScope;
    private final IScopeContext ideScope;
    private final String qualifier;

    public IdeScopedPreferenceStore(String qualifier) {
        this(InstanceScope.INSTANCE, ConfigurationScope.INSTANCE, qualifier);
    }

    IdeScopedPreferenceStore(IScopeContext workspaceScope, IScopeContext ideScope, String qualifier) {
        super(workspaceScope, qualifier);
        this.workspaceScope = workspaceScope;
        this.ideScope = ideScope;
        this.qualifier = qualifier;
    }

    /**
     * Brings the IDE-level values into this workspace. A value already saved at IDE level wins.
     * A value that only exists in this workspace (saved by an earlier plugin version) is moved up
     * to IDE level, so existing users stay logged in and keep their installation id.
     */
    public void syncFromIdeLevel() {
        try {
            IEclipsePreferences workspaceNode = workspaceScope.getNode(qualifier);
            IEclipsePreferences ideNode = ideScope.getNode(qualifier);
            boolean ideChanged = false;
            for (String key : IDE_LEVEL_KEYS) {
                String ideValue = ideNode.get(key, null);
                if (ideValue != null) {
                    if (!ideValue.equals(workspaceNode.get(key, null))) {
                        workspaceNode.put(key, ideValue);
                    }
                } else {
                    String workspaceValue = workspaceNode.get(key, null);
                    if (workspaceValue != null) {
                        ideNode.put(key, workspaceValue);
                        ideChanged = true;
                    }
                }
            }
            if (ideChanged) {
                ideNode.flush();
            }
        } catch (Exception e) {
            CxLogger.warning("Could not sync IDE-level preferences: " + e.getMessage());
        }
    }

    @Override
    public void setValue(String name, String value) {
        super.setValue(name, value);
        mirrorToIdeLevel(name);
    }

    @Override
    public void setValue(String name, boolean value) {
        super.setValue(name, value);
        mirrorToIdeLevel(name);
    }

    @Override
    public void setValue(String name, int value) {
        super.setValue(name, value);
        mirrorToIdeLevel(name);
    }

    @Override
    public void setValue(String name, long value) {
        super.setValue(name, value);
        mirrorToIdeLevel(name);
    }

    @Override
    public void setValue(String name, float value) {
        super.setValue(name, value);
        mirrorToIdeLevel(name);
    }

    @Override
    public void setValue(String name, double value) {
        super.setValue(name, value);
        mirrorToIdeLevel(name);
    }

    @Override
    public void setToDefault(String name) {
        super.setToDefault(name);
        mirrorToIdeLevel(name);
    }

    /** Copies the workspace value of an IDE-level key (or its removal) to IDE level and saves it. */
    private void mirrorToIdeLevel(String name) {
        if (!IDE_LEVEL_KEYS.contains(name)) {
            return;
        }
        try {
            String value = workspaceScope.getNode(qualifier).get(name, null);
            IEclipsePreferences ideNode = ideScope.getNode(qualifier);
            if (value == null) {
                ideNode.remove(name);
            } else {
                ideNode.put(name, value);
            }
            ideNode.flush();
        } catch (BackingStoreException | RuntimeException e) {
            CxLogger.warning("Could not save IDE-level preference '" + name + "': " + e.getMessage());
        }
    }
}
