/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.guitasks;

import cn.harryh.arkpets.concurrent.ProcessPool;
import cn.harryh.arkpets.i18n.I18n;
import cn.harryh.arkpets.utils.GuiPrefabs;
import cn.harryh.arkpets.utils.Logger;
import javafx.concurrent.Task;
import javafx.scene.layout.StackPane;

import java.io.File;
import java.io.IOException;
import java.util.List;


/** Runs the downloaded installer of a new ArkPets version, then quits the launcher. */
public class AppInstallTask extends GuiTask {
    protected static final int PRE_DELAY = 500;
    protected static final int WAIT_DELAY = 5000;
    protected static final int POST_DELAY = 500;

    /** The installer. */
    protected final File pack;

    /** @param parent The pane the progress dialog is shown on.
     * @param style How the task is shown.
     * @param pack The installer.
     */
    public AppInstallTask(StackPane parent, GuiTaskStyle style, File pack) {
        super(parent, style);
        this.pack = pack;
    }

    @Override
    protected String getHeader() {
        return I18n.t("即将开始安装...");
    }

    @Override
    protected Task<Boolean> getTask() {
        return new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                // Pre delay
                this.updateMessage(I18n.t("正在准备"));
                this.updateProgress(0, 1);
                Thread.sleep(PRE_DELAY);

                // Get the pack file and checks if it is valid
                List<String> command;
                if (pack.isFile() && pack.canExecute() && pack.getName().toLowerCase().endsWith(".exe")) {
                    // Windows only
                    Logger.info("Updater", "Ready to install app from: " + pack.getAbsolutePath());
                    command = List.of(
                            "cmd.exe",
                            "/c",
                            pack.getAbsolutePath(),
                            "/SILENT",
                            "/NOCANCEL",
                            "/FORCECLOSEAPPLICATIONS"
                    );
                } else {
                    Logger.error("Updater", "File not found or invalid: " + pack.getAbsolutePath());
                    throw new IOException("Cannot install due to invalid file");
                }

                // Use countdown to notify the user that the installation is about to start
                int interval = 20;
                for (long i = WAIT_DELAY; i >= 0; i -= interval) {
                    this.updateMessage(I18n.t("将在 ") + (int) Math.ceil(i / 1000.0) + I18n.t(" 秒后开始安装"));
                    this.updateProgress(WAIT_DELAY - i, WAIT_DELAY);
                    Thread.sleep(interval);
                    if (this.isCancelled())
                        return false;
                }

                // Execute the installation command
                Logger.info("Updater", "Executing installation command");
                ProcessPool.getInstance().submit(command);

                // Post delay
                this.updateMessage(I18n.t("正在安装，请耐心等待..."));
                this.updateProgress(1, 1);
                Thread.sleep(POST_DELAY);

                return this.isDone() && !this.isCancelled();
            }
        };
    }

    @Override
    protected void onFailed(Throwable e) {
        if (style != GuiTaskStyle.HIDDEN)
            GuiPrefabs.Dialogs.createErrorDialog(parent, e).show();
    }
}
