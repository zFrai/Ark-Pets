/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.guitasks;

import cn.harryh.arkpets.i18n.I18n;
import javafx.scene.layout.StackPane;

import static cn.harryh.arkpets.Const.PathConfig;


/** Unzips a downloaded models library into the temporary directory. */
public class UnzipModelsTask extends UnzipTask {
    /** @param parent The pane the progress dialog is shown on.
     * @param style How the task is shown.
     * @param zipPath The zip archive.
     */
    public UnzipModelsTask(StackPane parent, GuiTaskStyle style, String zipPath) {
        super(parent, style, zipPath, PathConfig.tempModelsUnzipDirPath);
    }

    @Override
    protected String getHeader() {
        return I18n.t("正在解压模型资源文件...");
    }

    @Override
    protected String getInitialContent() {
        return I18n.t("这可能需要十几秒");
    }
}
