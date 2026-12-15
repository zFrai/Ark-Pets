/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.guitasks.requests;

import cn.harryh.arkpets.Const;
import cn.harryh.arkpets.i18n.I18n;
import cn.harryh.arkpets.network.SourceStrategy;
import cn.harryh.arkpets.network.api.AppQueryVersion;
import cn.harryh.arkpets.utils.GuiPrefabs;
import cn.harryh.arkpets.utils.Logger;
import cn.harryh.arkpets.utils.StringUtils;
import cn.harryh.arkpets.utils.Version;
import com.alibaba.fastjson2.JSONObject;
import javafx.scene.layout.StackPane;

import java.net.URL;
import java.util.Objects;

import static cn.harryh.arkpets.Const.PathConfig.urlOfficialApi;
import static cn.harryh.arkpets.Const.appVersion;


/** Asks the ArkPets API for the latest version, and sets the download sources of the installer. */
public class CheckAppUpdateTask extends FetchAsDataTask {
    private final String sourceStr;

    /** @param parent The pane the progress dialog is shown on.
     * @param style How the task is shown.
     * @param sourceStr Why the check was made (e.g. manual or auto), sent to the API.
     */
    public CheckAppUpdateTask(StackPane parent, GuiTaskStyle style, String sourceStr) {
        super(parent, style);
        this.sourceStr = sourceStr;
    }

    /** Called when a newer stable version exists. */
    protected void onHasNewStableVersion(Version stableVersion) {
    }

    /** Called when this version is the latest. */
    protected void onUpToDated(Version stableVersion) {
    }

    /** Called when the API answered an error. */
    protected void onAPIFailed() {
    }

    @Override
    protected String getHeader() {
        return I18n.t("正在下载软件版本信息...");
    }

    @Override
    protected URL getTargetURL() {
        return new StringUtils.URLStringBuilder(urlOfficialApi)
                .addPath("version")
                .addQuery("cliVer", appVersion.toString())
                .addQuery("source", sourceStr)
                .toURL();
    }

    @Override
    protected void onReceivedData(JSONObject json) {
        try {
            AppQueryVersion value = json.toJavaObject(AppQueryVersion.class);
            // Compared as an Integer, so that an answer without a code counts as an API failure instead of a crash
            if (Integer.valueOf(0).equals(value.code)) {
                // On API succeeded:
                Version stableVersion = Objects.requireNonNull(value.getStableVersion());
                Logger.info("Checker", "Application version check finished, newest: " + stableVersion);
                setAppBackupSource(stableVersion);

                if (appVersion.lessThan(stableVersion)) {
                    Const.isUpdateAvailable = true;
                    onHasNewStableVersion(stableVersion);
                } else {
                    Const.isUpdateAvailable = false;
                    onUpToDated(stableVersion);
                }
            } else {
                // On API failed:
                Logger.warn("Checker", "Application version check failed (api failed)");
                onAPIFailed();
            }
        } catch (Exception e) {
            // On parsing failed:
            Logger.error("Checker", "Application version check failed unexpectedly, details see below.", e);
            if (style != GuiTaskStyle.HIDDEN)
                GuiPrefabs.Dialogs.createErrorDialog(parent, e).show();
        }
    }

    /** Sets the download sources of the installer of the given version. */
    protected static void setAppBackupSource(Version version) {
        // Set update source according to the given version
        // Should be replaced with actual OS detection logic in higher version of ArkPets
        // Windows only
        SourceStrategy.getStrategy("AppDownload")
                .clearBackupSource()
                .addBackupSource("GitHub", "https://github.com/isHarryh/Ark-Pets/releases/download/v%s/ArkPets-v%s-Setup.exe".formatted(version, version))
                .addBackupSource("GHProxy", "https://ghproxy.harryh.cn/https://github.com/isHarryh/Ark-Pets/releases/download/v%s/ArkPets-v%s-Setup.exe".formatted(version, version));
    }
}
