/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.guitasks.requests;

import cn.harryh.arkpets.i18n.I18n;
import cn.harryh.arkpets.network.api.AppQueryAnnouncement;
import cn.harryh.arkpets.utils.GuiPrefabs;
import cn.harryh.arkpets.utils.Logger;
import cn.harryh.arkpets.utils.StringUtils;
import com.alibaba.fastjson2.JSONObject;
import javafx.collections.ObservableList;
import javafx.scene.layout.StackPane;

import java.net.URL;
import java.util.Objects;

import static cn.harryh.arkpets.Const.PathConfig.urlOfficialApi;
import static cn.harryh.arkpets.network.api.AppQueryAnnouncement.AnnounceItem;


/** Downloads the announcements of ArkPets. */
public class FetchAnnounceTask extends FetchAsDataTask {
    private final ObservableList<AnnounceItem> acceptor;

    /** @param parent The pane the progress dialog is shown on.
     * @param style How the task is shown.
     * @param acceptor The list the announcements are put in.
     */
    public FetchAnnounceTask(StackPane parent, GuiTaskStyle style, ObservableList<AnnounceItem> acceptor) {
        super(parent, style);
        this.acceptor = acceptor;
    }

    @Override
    protected String getHeader() {
        return I18n.t("正在获取公告数据...");
    }

    @Override
    protected URL getTargetURL() {
        return new StringUtils.URLStringBuilder(urlOfficialApi)
                .addPath("announcement")
                .toURL();
    }

    @Override
    protected void onReceivedData(JSONObject json) {
        // When finished downloading the latest app ver-info:
        try {
            AppQueryAnnouncement value = json.toJavaObject(AppQueryAnnouncement.class);
            // Compared as an Integer, so that an answer without a code counts as an API failure instead of a crash
            if (Integer.valueOf(0).equals(value.code)) {
                acceptor.setAll(Objects.requireNonNull(value.data.contents));
            } else {
                // On API failed:
                Logger.warn("Announce", "Announcement fetching failed (api failed)");
                if (style != GuiTaskStyle.HIDDEN)
                    GuiPrefabs.Dialogs.createCommonDialog(parent,
                            GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_DANGER, GuiPrefabs.COLOR_DANGER),
                            I18n.t("获取公告失败"),
                            I18n.t("服务器返回了无效的消息。"),
                            I18n.t("可能是兼容性问题或服务器不可用。"),
                            null).show();
            }
        } catch (Exception e) {
            // On parsing failed:
            Logger.error("Announce", "Announcement fetching failed unexpectedly, details see below.", e);
            if (style != GuiTaskStyle.HIDDEN)
                GuiPrefabs.Dialogs.createErrorDialog(parent, e).show();
        }
    }
}
