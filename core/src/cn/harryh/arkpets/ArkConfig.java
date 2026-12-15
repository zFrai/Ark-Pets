/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets;

import cn.harryh.arkpets.telemetry.PrivacyField;
import cn.harryh.arkpets.transitions.EasingFunction;
import cn.harryh.arkpets.utils.IOUtils.FileUtil;
import cn.harryh.arkpets.utils.Logger;
import cn.harryh.arkpets.utils.SecretUtils;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.annotation.JSONField;
import com.badlogic.gdx.graphics.Color;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.net.URL;
import java.security.GeneralSecurityException;
import java.util.Objects;

import static cn.harryh.arkpets.Const.charsetDefault;
import static cn.harryh.arkpets.Const.hexColorRegex;
import static com.alibaba.fastjson2.JSONWriter.Feature.PrettyFormat;


/** The config of ArkPets, stored as JSON in the external config file and shared by the launcher and the pets.
 * Each field is one config item; its default value comes from the internal default config.
 */
public class ArkConfig implements Serializable {
    private static final URL configDefault = Objects.requireNonNull(ArkConfig.class.getResource(Const.configInternal));
    private static final File configCustom = new File(Const.configExternal);
    private static boolean isNewcomer = false;

    // Config items and default values:
    /** How active the pet is (the higher, the more often it changes its action). @since ArkPets 1.0 */ @JSONField(defaultValue = "4")
    public int          behavior_ai_activation;
    /** Whether the pet reacts when clicked. @since ArkPets 1.0 */ @JSONField(defaultValue = "true")
    public boolean      behavior_allow_interact;
    /** Whether the pet can sit. @since ArkPets 1.0 */ @JSONField(defaultValue = "true")
    public boolean      behavior_allow_sit;
    /** Whether the pet can sleep. @since ArkPets 3.6 */ @JSONField(defaultValue = "false")
    public boolean      behavior_allow_sleep;
    /** Whether the pet can play its special animations. @since ArkPets 3.6 */ @JSONField(defaultValue = "true")
    public boolean      behavior_allow_special;
    /** Whether the pet can walk. @since ArkPets 1.0 */ @JSONField(defaultValue = "true")
    public boolean      behavior_allow_walk;
    /** In how many situations the pet turns to follow the cursor: 0 never, higher values add more situations. @since ArkPets 3.11 */ @JSONField(defaultValue = "1")
    public int          behavior_direction_switching;
    /** Whether pets push each other away when they overlap. @since ArkPets 1.6 */ @JSONField(defaultValue = "true")
    public boolean      behavior_do_peer_repulsion;
    /** The walking speed, in pixels per second. @since ArkPets 3.9 */ @JSONField(defaultValue = "30.0")
    public float        behavior_walk_speed;
    /** The background color of the window, as #RRGGBBAA. @since ArkPets 3.3 */ @JSONField(defaultValue = "#00000000")
    public String       canvas_color;
    /** The fraction of the sampled frames whose visible part the window of each stage must fit. @since ArkPets 3.8 */ @JSONField(defaultValue = "0.8")
    public float        canvas_coverage;
    /** How many frames apart the frames are sampled when the window size of each stage is computed. @since ArkPets 3.8 */ @JSONField(defaultValue = "4")
    public int          canvas_sampling_interval;
    /** The directory of the chosen model, relative to the working directory. @since ArkPets 2.0 */ @JSONField()
    public String       character_asset;
    /** The models the user marked as favorite. @since ArkPets 3.5 */ @JSONField()
    public JSONObject   character_favorites;
    /** The files of the chosen model, by extension. @since ArkPets 2.2 */ @JSONField()
    public JSONObject   character_files;
    /** The name of the chosen model, shown in the tray menu. @since ArkPets 2.0 */ @JSONField()
    public String       character_label;
    /** The target frame rate. @since ArkPets 1.0 */ @JSONField(defaultValue = "60")
    public int          display_fps;
    /** The height kept free at the bottom of the screen (e.g. for the taskbar), in pixels. @since ArkPets 1.0 */ @JSONField(defaultValue = "0")
    public int          display_margin_bottom;
    /** Whether the pet can move to the other monitors. @since ArkPets 2.1 */ @JSONField(defaultValue = "true")
    public boolean      display_multi_monitors;
    /** The scale of the pet. @since ArkPets 1.0 */ @JSONField(defaultValue = "1.0")
    public float        display_scale;
    /** The MirrorChyan CDK, stored encrypted, see {@link #getMcCdk()}. @since ArkPets 3.9 */ @JSONField() @PrivacyField()
    public String       download_mc_cdk;
    /** Whether to lower the frame rate while the user leaves the pet alone. @since ArkPets 3.9 */ @JSONField(defaultValue = "false")
    public boolean      eco_mode;
    /** Whether to send anonymous usage and crash reports. @since ArkPets 3.13 */ @JSONField(defaultValue = "true")
    public boolean      enable_telemetry;
    /** The initial horizontal position, as a fraction of the screen width. @since ArkPets 3.2 */ @JSONField(defaultValue = "0.2")
    public float        initial_position_x;
    /** The initial vertical position, as a fraction of the screen height. @since ArkPets 3.2 */ @JSONField(defaultValue = "0.2")
    public float        initial_position_y;
    /** The language of the launcher. @since ArkPets 3.14 */ @JSONField(defaultValue = "es")
    public String       launcher_language;
    /** Whether closing the launcher also closes the pets. @since ArkPets 3.0 */ @JSONField(defaultValue = "true")
    public boolean      launcher_solid_exit;
    /** The lowest level of the messages written to the log. @since ArkPets 2.0 */ @JSONField(defaultValue = "INFO")
    public String       logging_level;
    /** The opacity of the pet in transparent (click-through) mode. @since ArkPets 3.3 */ @JSONField(defaultValue = "0.75")
    public float        opacity_dim;
    /** The opacity of the pet in normal mode. @since ArkPets 3.3 */ @JSONField(defaultValue = "1.0")
    public float        opacity_normal;
    /** The gravity, in pixels per second squared. @since ArkPets 2.2 */ @JSONField(defaultValue = "800.0")
    public float        physic_gravity_acc;
    /** The deceleration in the air, in pixels per second squared. @since ArkPets 2.2 */ @JSONField(defaultValue = "100.0")
    public float        physic_air_friction_acc;
    /** The deceleration on the ground, in pixels per second squared. @since ArkPets 2.2 */ @JSONField(defaultValue = "500.0")
    public float        physic_static_friction_acc;
    /** The highest horizontal speed, in pixels per second. @since ArkPets 2.2 */ @JSONField(defaultValue = "1000.0")
    public float        physic_speed_limit_x;
    /** The highest vertical speed, in pixels per second. @since ArkPets 2.2 */ @JSONField(defaultValue = "1000.0")
    public float        physic_speed_limit_y;
    /** The duration of the blend between two animations, in seconds. @since ArkPets 3.5 */ @JSONField(defaultValue = "0.3")
    public float        render_animation_mixture;
    /** Whether to use mipmaps, which make a scaled-down pet smoother. @since ArkPets 3.8 */ @JSONField(defaultValue = "true")
    public boolean      render_enable_mipmap;
    /** When to draw the outline, see {@link RenderOutline}. @since ArkPets 3.3 */ @JSONField(defaultValue = "1")
    public int          render_outline;
    /** The color of the outline, as #RRGGBBAA. @since ArkPets 3.3 */ @JSONField(defaultValue = "#FFFF00FF")
    public String       render_outline_color;
    /** When to draw the emphasized outline, see {@link RenderOutline}. @since ArkPets 3.9 */ @JSONField(defaultValue = "3")
    public int          render_outline_emphasis;
    /** The color of the emphasized outline, as #RRGGBBAA. @since ArkPets 3.9 */ @JSONField(defaultValue = "#FFBB00FF")
    public String       render_outline_emphasis_color;
    /** The width of the outline, in pixels. @since ArkPets 3.3 */ @JSONField(defaultValue = "2.0")
    public float        render_outline_width;
    /** Whether to use the high quality shader. @since ArkPets 3.12 */@JSONField(defaultValue = "true")
    public boolean      render_shader_high_quality;
    /** The color of the shadow, as #RRGGBBAA. @since ArkPets 3.6 */ @JSONField(defaultValue = "#000000BB")
    public String       render_shadow_color;
    /** The duration of the window transitions, in seconds. @since ArkPets 3.5 */ @JSONField(defaultValue = "0.3")
    public float        transition_duration;
    /** The easing function of the window transitions, see {@link EasingFunction}. @since ArkPets 3.5 */ @JSONField(defaultValue = "EASE_OUT_CUBIC")
    public String       transition_type;
    /** The announcements the user has read. @since ArkPets 3.7 */ @JSONField() @PrivacyField()
    public JSONObject   user_announcement_read;
    /** Whether to hide the pet windows from the taskbar. @since ArkPets 3.2 */ @JSONField(defaultValue = "true")
    public boolean      window_style_toolwindow;
    /** Whether the pet windows stay above the other windows. @since ArkPets 3.2 */ @JSONField(defaultValue = "true")
    public boolean      window_style_topmost;

    private ArkConfig() {
    }

    /** Saves the custom config to the external config file.
     */
    @JSONField(serialize = false)
    public void save() {
        try {
            FileUtil.writeString(configCustom, charsetDefault, JSON.toJSONString(this, PrettyFormat), false);
            Logger.debug("Config", "Config saved");
        } catch (IOException e) {
            Logger.error("Config", "Config saving failed, details see below.", e);
        }
    }

    /** Returns true if the external config file was newly-generated.
     */
    @JSONField(serialize = false)
    public boolean isNewcomer() {
        return isNewcomer;
    }

    /** Gets the MirrorChyan CDK.
     * @return The decrypted CDK, or {@code null} if the CDK is not set or decryption failed.
     */
    @JSONField(serialize = false)
    public String getMcCdk() {
        if (download_mc_cdk != null && !download_mc_cdk.isEmpty()) {
            try {
                String result = new SecretUtils.WeakEncryptionV0().decrypt(download_mc_cdk);
                Logger.debug("Config", "Decrypt MirrorChyan CDK okay");
                return result;
            } catch (GeneralSecurityException e) {
                Logger.error("Config", "Failed to decrypt MirrorChyan CDK, details see below.", e);
            }
        }
        return null;
    }

    /** Sets the MirrorChyan CDK.
     * @param string The CDK to set. If the string is {@code null} or empty, the CDK will be cleared.
     */
    @JSONField(deserialize = false)
    public void setMcCdk(String string) throws GeneralSecurityException {
        if (string != null && !string.isEmpty()) {
            try {
                download_mc_cdk = new SecretUtils.WeakEncryptionV0().encrypt(string);
                Logger.debug("Config", "Encrypt MirrorChyan CDK okay");
                return;
            } catch (GeneralSecurityException e) {
                Logger.error("Config", "Failed to encrypt MirrorChyan CDK, details see below.", e);
                throw e;
            }
        }
        download_mc_cdk = "";
    }

    /** Gets the custom ArkConfig object by reading the default custom config file.
     * If the default custom config file does not exist, a default config file will be generated.
     * @return An ArkConfig object. {@code null} if failed.
     */
    public static ArkConfig getConfig() {
        if (!configCustom.exists()) {
            // Use the default config if the external config file does not exist.
            isNewcomer = true;
            ArkConfig config = getDefaultConfig();
            if (config != null)
                config.save();
            return getDefaultConfig();
        } else {
            return getConfig(configCustom);
        }
    }

    /** Gets the ArkConfig object by reading the specific config file.
     * @return An ArkConfig object. {@code null} if failed or config file not found.
     */
    public static ArkConfig getConfig(File configFile) {
        if (configFile.exists()) {
            // Read and parse the config file.
            try {
                return Objects.requireNonNull(
                        JSONObject.parseObject(FileUtil.readString(configFile, charsetDefault), ArkConfig.class),
                        "JSON parsing returns null."
                );
            } catch (IOException | NullPointerException e) {
                Logger.error("Config", "Failed to get the custom config, details see below.", e);
            }
        }
        return null;
    }

    /** Gets the default ArkConfig object by reading the internal config file.
     * @return An ArkConfig object. {@code null} if failed.
     */
    public static ArkConfig getDefaultConfig() {
        try (InputStream inputStream = configDefault.openStream()) {
            return Objects.requireNonNull(
                    JSONObject.parseObject(new String(inputStream.readAllBytes(), charsetDefault), ArkConfig.class),
                    "JSON parsing returns null."
            );
        } catch (IOException e) {
            Logger.error("Config", "Failed to get the default config, details see below.", e);
        }
        return null;
    }

    /** Parses the name of an easing function.
     * @param string The name, e.g. {@code "EASE_OUT_CUBIC"}.
     * @return The easing function, or {@link EasingFunction#LINEAR} if the name is unknown.
     * @see EasingFunction
     */
    public static EasingFunction getEasingFunctionFrom(String string) {
        try {
            return EasingFunction.valueOf(string);
        } catch (IllegalArgumentException e) {
            Logger.warn("Config", "Invalid easing function, using linear");
            return EasingFunction.LINEAR;
        }
    }

    /** Parses a color written as {@code #RRGGBBAA}.
     * @param string The color string.
     * @return The color, or {@link Color#CLEAR} if the string is invalid.
     * @see Color
     */
    public static Color getGdxColorFrom(String string) {
        Color color;
        if (hexColorRegex.matcher(string).matches()) {
            color = Color.valueOf(string);
        } else {
            Logger.warn("Config", "Invalid color config, using transparent");
            color = Color.CLEAR;
        }
        return color;
    }

    /** Gets the outline mode of the given ordinal.
     * @param ordinal The ordinal stored in the config.
     * @return The mode, or {@link RenderOutline#NEVER} if the ordinal is out of range.
     * @see RenderOutline
     */
    public static RenderOutline getRenderOutlineFrom(int ordinal) {
        // A negative ordinal (e.g. from a hand-edited config) would otherwise throw an exception
        if (ordinal < 0 || ordinal >= RenderOutline.values().length)
            ordinal = 0;
        return RenderOutline.values()[ordinal];
    }


    /** Config options for render outline.
     */
    public enum RenderOutline {
        NEVER,
        DRAGGING,
        PRESSING,
        FOCUSED,
        _RESERVED,
        ALWAYS
    }
}
