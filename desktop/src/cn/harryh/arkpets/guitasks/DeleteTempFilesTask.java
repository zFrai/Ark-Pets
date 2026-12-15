/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.guitasks;

import cn.harryh.arkpets.Const.PathConfig;
import cn.harryh.arkpets.i18n.I18n;
import cn.harryh.arkpets.utils.IOUtils.FileUtil;
import javafx.concurrent.Task;
import javafx.scene.layout.StackPane;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;


/** Deletes the old files of the temporary directory whose names match a pattern. */
public abstract class DeleteTempFilesTask extends GuiTask {
    /** The pattern of the names of the files to delete. */
    protected final Pattern regex;
    /** Only the files modified before this time (in epoch milliseconds) are deleted. */
    protected final long timestamp;

    /** @param parent The pane the progress dialog is shown on.
     * @param style How the task is shown.
     * @param matchRegex The pattern of the names of the files to delete.
     * @param beforeMillis Only the files older than this many milliseconds are deleted.
     */
    public DeleteTempFilesTask(StackPane parent, GuiTaskStyle style, String matchRegex, long beforeMillis) {
        super(parent, style);
        this.regex = Pattern.compile(matchRegex);
        this.timestamp = System.currentTimeMillis() - beforeMillis;
    }

    @Override
    protected Task<Boolean> getTask() {
        return new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                File temp = new File(PathConfig.tempDirPath);
                if (!temp.isDirectory()) {
                    return true;
                }

                List<Path> filesToDelete;
                try (Stream<Path> pathStream = Files.walk(temp.toPath())) {
                    filesToDelete = pathStream
                            .filter(path -> {
                                File file = path.toFile();
                                return file.isFile()
                                        && regex.matcher(file.getName()).matches()
                                        && file.lastModified() < timestamp;
                            })
                            .toList();
                }

                int total = filesToDelete.size();
                if (total == 0) {
                    return true;
                }

                this.updateProgress(0, total);
                for (int i = 0; i < filesToDelete.size(); i++) {
                    if (isCancelled()) {
                        break;
                    }
                    FileUtil.delete(filesToDelete.get(i), true);
                    updateProgress(i + 1, total);
                }

                return !isCancelled();
            }
        };
    }

    @Override
    protected String getHeader() {
        return I18n.t("正在清理临时文件...");
    }
}
