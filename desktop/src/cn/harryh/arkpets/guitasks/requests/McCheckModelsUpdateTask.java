/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.guitasks.requests;

import cn.harryh.arkpets.i18n.I18n;
import cn.harryh.arkpets.utils.StringUtils;
import com.alibaba.fastjson2.JSONObject;
import javafx.scene.layout.StackPane;

import java.net.URL;

import static cn.harryh.arkpets.Const.PathConfig.urlMirrorChyan;
import static cn.harryh.arkpets.Const.mirrorChyanAID;
import static cn.harryh.arkpets.Const.mirrorChyanModelRepoRID;


/** Asks MirrorChyan for the latest models library, which also checks the CDK. */
public class McCheckModelsUpdateTask extends FetchAsDataTask {
    private final String cdk;

    /** @param parent The pane the progress dialog is shown on.
     * @param style How the task is shown.
     * @param cdk The MirrorChyan CDK.
     */
    public McCheckModelsUpdateTask(StackPane parent, GuiTaskStyle style, String cdk) {
        super(parent, style, new int[]{400, 403});
        this.cdk = cdk;
    }

    @Override
    protected String getHeader() {
        return I18n.t("正在与 Mirror 酱建立联系");
    }

    @Override
    protected URL getTargetURL() {
        return new StringUtils.URLStringBuilder(urlMirrorChyan)
                .addPath("api")
                .addPath("resources")
                .addPath(mirrorChyanModelRepoRID)
                .addPath("latest")
                .addQuery("cdk", cdk)
                .addQuery("user_agent", mirrorChyanAID)
                .toURL();
    }

    @Override
    protected void onReceivedData(JSONObject json) {
    }
}
