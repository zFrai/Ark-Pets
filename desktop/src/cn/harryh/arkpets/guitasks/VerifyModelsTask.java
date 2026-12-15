/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.guitasks;

import cn.harryh.arkpets.assets.ModelItem;
import cn.harryh.arkpets.assets.ModelItemGroup;
import cn.harryh.arkpets.assets.ModelsDataset;
import cn.harryh.arkpets.i18n.I18n;
import cn.harryh.arkpets.utils.GuiPrefabs;
import cn.harryh.arkpets.utils.Logger;
import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;


/** Checks that the files of every model of the dataset exist, and tells the user the result. */
public class VerifyModelsTask extends GuiTask {
    /** The dataset to check. */
    protected final ModelsDataset modelsDataset;
    private final Node[] dialogGraphic = new Node[1];
    private final String[] dialogHeader = new String[1];
    private final String[] dialogContent = new String[1];

    /** @param parent The pane the progress dialog is shown on.
     * @param style How the task is shown.
     * @param modelsDataset The dataset to check.
     */
    public VerifyModelsTask(StackPane parent, GuiTaskStyle style, ModelsDataset modelsDataset) {
        super(parent, style);
        this.modelsDataset = modelsDataset;
    }

    @Override
    protected String getHeader() {
        return I18n.t("正在验证模型资源完整性...");
    }

    @Override
    protected String getInitialContent() {
        return I18n.t("这可能需要数秒钟");
    }

    @Override
    protected Task<Boolean> getTask() {
        return new Task<>() {
            @Override
            protected Boolean call() {
                ModelItemGroup validModelAssets = modelsDataset.data.filter(ModelItem::isValid);
                int currentProgress = 0;
                int totalProgress = validModelAssets.size();

                boolean flag = false;
                for (ModelItem item : validModelAssets) {
                    this.updateProgress(currentProgress++, totalProgress);
                    if (this.isCancelled()) {
                        // Cancelled:
                        Logger.info("Checker", "Model repo check was cancelled in verification stage.");
                        return false;
                    } else if (!item.isChecked()) {
                        if (!item.isExisted()) {
                            // Dir missing:
                            Logger.info("Checker", "Model repo check finished (dir not integral)");
                            dialogGraphic[0] = GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_WARNING_ALT, GuiPrefabs.COLOR_WARNING);
                            dialogHeader[0] = I18n.t("已发现问题，模型资源可能不完整");
                            dialogContent[0] = I18n.t("资源 ") + item.assetDir + I18n.t(" 不存在。重新下载模型文件可能解决此问题。");
                        } else {
                            // Dir existing but file missing
                            Logger.info("Checker", "Model repo check finished (file not integral)");
                            dialogGraphic[0] = GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_WARNING_ALT, GuiPrefabs.COLOR_WARNING);
                            dialogHeader[0] = I18n.t("已发现问题，模型资源可能不完整");
                            dialogContent[0] = I18n.t("资源 ") + item.assetDir + I18n.t(" 缺少部分文件。重新下载模型文件可能解决此问题。");
                        }
                        flag = true;
                        break;
                    }
                }

                if (!flag) {
                    Logger.info("Checker", "Model repo check finished (okay)");
                    dialogGraphic[0] = GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_SUCCESS_ALT, GuiPrefabs.COLOR_SUCCESS);
                    dialogHeader[0] = I18n.t("模型资源是完整的。");
                    dialogContent[0] = I18n.t("这只能说明本地的模型资源是完整的，但不一定是最新的。");
                }
                return true;
            }
        };
    }

    @Override
    protected void onFailed(Throwable e) {
        if (style != GuiTaskStyle.HIDDEN)
            GuiPrefabs.Dialogs.createErrorDialog(parent, e).show();
    }

    @Override
    protected void onSucceeded(boolean result) {
        if (style != GuiTaskStyle.HIDDEN)
            GuiPrefabs.Dialogs.createCommonDialog(parent,
                    dialogGraphic[0],
                    I18n.t("验证资源完整性"),
                    dialogHeader[0],
                    dialogContent[0],
                    null).show();
    }
}
