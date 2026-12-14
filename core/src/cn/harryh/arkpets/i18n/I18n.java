/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.i18n;

import cn.harryh.arkpets.utils.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Locale;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;


/** The class provides the localization of user-facing strings.
 * <p>
 * The source strings written in the code (Simplified Chinese) are used as the translation keys.
 * A translation table for a language is a UTF-8 {@code .properties} file located at
 * {@code /lang/<language>.properties} in the classpath. If a string has no translation in the
 * current language, the source string itself will be returned.
 * @since ArkPets 3.14
 */
public final class I18n {
    /** The language code that follows the system locale. */
    public static final String AUTO = "auto";
    /** The language code of the source strings (Simplified Chinese). */
    public static final String SOURCE = "zh_CN";
    /** The language codes that have translation tables, including the source language. */
    public static final String[] SUPPORTED = {SOURCE, "es"};

    private static final String tablePath = "/lang/%s.properties";
    private static String language = SOURCE;
    private static ResourceBundle table = null;
    private static final ResourceBundle bundle = new FallbackBundle();

    private I18n() {
    }

    /** Sets the current language.
     * @param code The language code, e.g. {@code "es"}, or {@link #AUTO} to follow the system locale.
     *             An unsupported or {@code null} code makes the source language to be used.
     */
    public static synchronized void setLanguage(String code) {
        String resolved = resolve(code);
        ResourceBundle newTable = null;
        if (!SOURCE.equals(resolved)) {
            try (InputStream in = I18n.class.getResourceAsStream(String.format(tablePath, resolved))) {
                if (in != null) {
                    newTable = new PropertyResourceBundle(new InputStreamReader(in, StandardCharsets.UTF_8));
                } else {
                    Logger.warn("I18n", "Translation table for \"" + resolved + "\" not found");
                    resolved = SOURCE;
                }
            } catch (IOException e) {
                Logger.error("I18n", "Failed to load translation table for \"" + resolved + "\", details see below.", e);
                resolved = SOURCE;
            }
        }
        language = resolved;
        table = newTable;
        Logger.info("I18n", "Language is set to " + language);
    }

    /** Gets the current language code.
     * @return The language code being used.
     */
    public static String getLanguage() {
        return language;
    }

    /** Gets the localized string.
     * @param source The source string (Simplified Chinese).
     * @return The translated string, or the source string if no translation is available.
     */
    public static String t(String source) {
        ResourceBundle current = table;
        if (source == null || current == null || !current.containsKey(source))
            return source;
        return current.getString(source);
    }

    /** Gets the localized string and formats it using {@link String#format(String, Object...)}.
     * @param source The source format string (Simplified Chinese).
     * @param args The arguments referenced by the format specifiers.
     * @return The formatted translated string.
     */
    public static String f(String source, Object... args) {
        return String.format(t(source), args);
    }

    /** Gets a resource bundle that never throws on missing keys, which is suitable for {@code FXMLLoader}.
     * In FXML, use {@code text="%source string"} to reference a localized string.
     * @return The resource bundle.
     */
    public static ResourceBundle getBundle() {
        return bundle;
    }

    private static String resolve(String code) {
        if (code == null || code.isEmpty())
            return SOURCE;
        if (AUTO.equalsIgnoreCase(code)) {
            String sys = Locale.getDefault().getLanguage();
            for (String s : SUPPORTED)
                if (s.equalsIgnoreCase(sys))
                    return s;
            return SOURCE;
        }
        for (String s : SUPPORTED)
            if (s.equalsIgnoreCase(code))
                return s;
        return SOURCE;
    }


    private static class FallbackBundle extends ResourceBundle {
        @Override
        protected Object handleGetObject(String key) {
            return t(key);
        }

        // Every key is available, since a missing translation falls back to the source text itself.
        // FXMLLoader checks this before resolving a "%key" value, so the source language needs it too.
        @Override
        public boolean containsKey(String key) {
            return key != null;
        }

        @Override
        public Enumeration<String> getKeys() {
            ResourceBundle current = table;
            return current == null ? Collections.emptyEnumeration() : current.getKeys();
        }
    }
}
