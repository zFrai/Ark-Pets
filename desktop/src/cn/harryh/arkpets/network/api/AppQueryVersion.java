/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.network.api;

import cn.harryh.arkpets.utils.Version;
import com.alibaba.fastjson2.annotation.JSONField;

import java.io.Serializable;


/** The answer of the ArkPets version API. */
public class AppQueryVersion extends BaseModel<AppQueryVersion.AppQueryVersionData> {
    /** The data of the answer. */
    public static class AppQueryVersionData implements Serializable {
        /** The latest stable version. */
        public int[] stableVersion;
        /** The latest beta version. */
        public int[] betaVersion;
    }


    /** Gets the latest stable version, or {@code null} if it is missing. */
    @JSONField(serialize = false, deserialize = false)
    public Version getStableVersion() {
        if (data.stableVersion == null || data.stableVersion.length == 0)
            return null;
        return new Version(data.stableVersion);
    }

    /** Gets the latest beta version, or {@code null} if it is missing. */
    @JSONField(serialize = false, deserialize = false)
    public Version getBetaVersion() {
        if (data.betaVersion == null || data.betaVersion.length == 0)
            return null;
        return new Version(data.betaVersion);
    }
}
