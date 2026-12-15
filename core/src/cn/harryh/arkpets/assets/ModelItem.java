/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.assets;

import cn.harryh.arkpets.i18n.I18n;
import cn.harryh.arkpets.utils.Logger;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.annotation.JSONField;
import com.github.promeg.pinyinhelper.Pinyin;

import java.io.File;
import java.io.Serializable;
import java.util.*;
import java.util.function.Function;


/** One Model Item is corresponding to one certain local Spine model.
 */
public class ModelItem implements Serializable {
    /** The key of the model in the dataset, which is also the name of its directory. */
    @JSONField(serialize = false)
    public String key;
    /** The directory of the model's files, relative to the working directory. */
    @JSONField(serialize = false)
    public File assetDir;
    /** The id of the asset, used by old datasets to name the files. */
    @JSONField
    public String assetId;
    /** The type of the model (e.g. operator or enemy), which tells its storage directory. */
    @JSONField
    public String type;
    /** The style of the model, e.g. the default look or a skin. */
    @JSONField
    public String style;
    /** The name of the model in Simplified Chinese. */
    @JSONField
    public String name;
    /** The English name or code name of the model, e.g. "W". */
    @JSONField
    public String appellation;
    /** The id of the skin series the model belongs to. */
    @JSONField
    public String skinGroupId;
    /** The name of the skin series the model belongs to. */
    @JSONField
    public String skinGroupName;
    /** The tags used to filter the models in the launcher. */
    @JSONField
    public JSONArray sortTags;
    /** The files of the model, by extension, see {@link ModelAssetAccessor}. */
    @JSONField
    public JSONObject assetList;
    /** @deprecated Legacy field in old version dataset */ @JSONField @Deprecated
    public JSONObject checksum;

    // Lazy generated fields:
    private ModelAssetAccessor accessor;
    private String pinyinQuanpin;
    private String pinyinSuoxie;

    protected static final String[] extensions = {".atlas", ".png", ".skel"};

    private ModelItem() {
    }

    /** Gets the directory where the asset files located in.
     * @return A relative path string.
     */
    @JSONField(serialize = false)
    public String getLocation() {
        return assetDir.toString();
    }

    /** Gets the Model Asset Accessor of the model's asset files.
     * @return A Model Asset Accessor instance.
     */
    @JSONField(serialize = false)
    public ModelAssetAccessor getAccessor() {
        if (accessor == null)
            accessor = new ModelAssetAccessor(assetList);
        return accessor;
    }

    /** Gets the 拼音全拼 (Pinyin Quanpin, full Pinyin transcription) of the model's name.
     * @return A String.
     */
    @JSONField(serialize = false)
    public String getPinyinQuanpin() {
        if (pinyinQuanpin == null)
            pinyinQuanpin = Pinyin.toPinyin(name, "");
        return pinyinQuanpin;
    }

    /** Gets the 拼音缩写 (Pinyin Suoxie, abbreviate Pinyin transcription) of the model's name.
     * @return A String.
     */
    @JSONField(serialize = false)
    public String getPinyinSuoxie() {
        if (pinyinSuoxie == null) {
            String quanpin = Pinyin.toPinyin(name, " ").trim();
            if (!quanpin.isEmpty()) {
                StringBuilder builder = new StringBuilder();
                for (String word : quanpin.split("\\s+")) {
                    builder.append(word.charAt(0));
                }
                pinyinSuoxie = builder.toString();
            } else {
                pinyinSuoxie = "";
            }
        }
        return pinyinSuoxie;
    }

    /** Verifies the integrity of the necessary fields of this {@code ModelItem}.
     * @return {@code true} if all the following conditions are satisfied, otherwise {@code false}:
     *          1. Both {@code assetDir} and {@code type} are not {@code null}.
     *          2. The {@code ModelAssetAccessor} is available.
     */
    @JSONField(serialize = false)
    public boolean isValid() {
        return assetDir != null && type != null && getAccessor().isAvailable();
    }

    /** Verifies the existence of the target local directory.
     * @return {@code true} if all the following conditions are satisfied, otherwise {@code false}:
     *          1. The method {@code isValid()} returns {@code true}.
     *          2. The local {@code assetDir} exists.
     */
    @JSONField(serialize = false)
    public boolean isExisted() {
        return isValid() && assetDir.isDirectory();
    }

    /** Verifies the integrity of the related local files.
     * @return {@code true} if all the following conditions are satisfied, otherwise {@code false}:
     *          1. The method {@code isExisted()} returns {@code true}.
     *          2. All the local files exist.
     */
    @JSONField(serialize = false)
    public boolean isChecked() {
        if (isExisted()) {
            try {
                // A hash set of the lower-case file names, so that each lookup takes constant time
                HashSet<String> existed = new HashSet<>();
                for (String existing : Objects.requireNonNull(assetDir.list()))
                    existed.add(existing.toLowerCase());
                for (String fileName : getAccessor().getAllFiles()) {
                    fileName = fileName.toLowerCase();
                    if (!existed.contains(fileName)) {
                        Logger.warn("Asset", "The asset file " + fileName + " (" + assetDir.getName() + ") is missing.");
                        return false;
                    }
                }
                return true;
            } catch (Exception e) {
                Logger.warn("Asset", "Failed to check the asset " + assetDir.getName());
                return false;
            }
        } else {
            return false;
        }
    }

    /** Gets the name of the model to show to the user.
     * When the current language is not Simplified Chinese, the {@code appellation} (the English name or
     * code name, e.g. "W") is used instead of the Simplified Chinese {@code name}, if it is available.
     * @return The display name.
     */
    @JSONField(serialize = false)
    public String getDisplayName() {
        if (!I18n.SOURCE.equals(I18n.getLanguage()) && appellation != null && !appellation.isBlank())
            return appellation;
        return name;
    }

    /** Gets the secondary name of the model, i.e. the one that is not used as {@link #getDisplayName()}.
     * @return The secondary name, or {@code null} if it is the same as the display name.
     */
    @JSONField(serialize = false)
    public String getSecondaryName() {
        String display = getDisplayName();
        String other = Objects.equals(display, name) ? appellation : name;
        return Objects.equals(other, display) ? null : other;
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public int hashCode() {
        return assetDir.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof ModelItem) {
            return ((ModelItem) obj).assetDir.equals(assetDir);
        }
        return false;
    }


    /** The Model Asset Accessor providing methods to get the resource files of the model's asset files.
     * @since ArkPets 2.2
     */
    public static class ModelAssetAccessor {
        private final ArrayList<String> list;
        private final HashMap<String, ArrayList<String>> map;

        /** Initializes an accessor from the file map of a model.
         * An extension can map to one file name or to an array of file names.
         * @param fileMap The map of extension to file name(s), e.g. {@code {".atlas": "a.atlas", ".png": ["a.png", "a2.png"]}}.
         */
        public ModelAssetAccessor(JSONObject fileMap) {
            ArrayList<String> list = new ArrayList<>();
            HashMap<String, ArrayList<String>> map = new HashMap<>();
            try {
                if (fileMap != null && !fileMap.isEmpty()) {
                    for (String fileType : fileMap.keySet()) {
                        try {
                            JSONArray someFiles; // Try to get as array
                            if ((someFiles = fileMap.getJSONArray(fileType)) != null) {
                                var temp = someFiles.toJavaList(String.class);
                                list.addAll(temp);
                                map.put(fileType, new ArrayList<>(temp));
                            }
                        } catch (com.alibaba.fastjson2.JSONException ex) {
                            String oneFile; // Try to get as string
                            if ((oneFile = fileMap.getString(fileType)) != null) {
                                list.add(oneFile);
                                map.put(fileType, new ArrayList<>(List.of(oneFile)));
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Logger.error("Asset", "Failed to establish an asset accessor, details see below.", e);
                list = new ArrayList<>();
                map = new HashMap<>();
            }
            this.list = list;
            this.map = map;
        }

        /** Gets every file name of the model. */
        public String[] getAllFiles() {
            return list.toArray(new String[0]);
        }

        /** Gets the file names of the given extension.
         * @param fileType The extension, e.g. {@code ".png"}.
         * @return The file names, or an empty array if there is none.
         */
        public String[] getAllFilesOf(String fileType) {
            if (map.containsKey(fileType))
                return map.get(fileType).toArray(new String[0]);
            Logger.warn("Asset", "getAllFilesOf() Method has returned an empty list.");
            return new String[0];
        }

        /** Gets the first file name of the given extension.
         * @param fileType The extension, e.g. {@code ".skel"}.
         * @return The file name, or {@code null} if there is none.
         */
        public String getFirstFileOf(String fileType) {
            String[] all = getAllFilesOf(fileType);
            if (all != null && all.length > 0)
                return all[0];
            Logger.warn("Asset", "getFirstFileOf() Method has returned null.");
            return null;
        }

        /** Whether the accessor knows at least one file. */
        public boolean isAvailable() {
            return !map.isEmpty() && !list.isEmpty();
        }
    }


    /** The Model Property Extractor specializing in extracting a specified property.
     * @param <T> The type of the specified property, typically {@code String}.
     * @since ArkPets 2.2
     */
    public interface PropertyExtractor<T> extends Function<ModelItem, Set<T>> {
        /** Extracts the specified property of the given Model Item.
         * @param modelItem The given Model Item.
         * @return A value {@link Set} of the extracted property.
         */
        @Override
        Set<T> apply(ModelItem modelItem);

        PropertyExtractor<String> ASSET_ITEM_KEY             = item -> item.key           == null ? Set.of() : Set.of(item.key);
        PropertyExtractor<String> ASSET_ITEM_TYPE            = item -> item.type          == null ? Set.of() : Set.of(item.type);
        PropertyExtractor<String> ASSET_ITEM_STYLE           = item -> item.style         == null ? Set.of() : Set.of(item.style);
        PropertyExtractor<String> ASSET_ITEM_SKIN_GROUP_NAME = item -> item.skinGroupName == null ? Set.of() : Set.of(item.skinGroupName);
        PropertyExtractor<String> ASSET_ITEM_SORT_TAGS       = item -> new HashSet<>(item.sortTags.toJavaList(String.class));
    }


    /** The Model Prefab storing the user prefab of the specific model.
     * @since ArkPets 3.5
     */
    public static class AssetPrefab {
        // Attr feature is still WIP
        @JSONField(defaultValue = "0.2", serialize = false, deserialize = false)
        public float   initial_position_x;
        @JSONField(defaultValue = "0.2", serialize = false, deserialize = false)
        public float   initial_position_y;
        @JSONField(defaultValue = "false", serialize = false, deserialize = false)
        public boolean transparent_mode;

        /** Initializes a prefab with the default values. */
        public AssetPrefab() {
        }

        /** Initializes a prefab.
         * @param x The initial horizontal position, as a fraction of the screen width.
         * @param y The initial vertical position, as a fraction of the screen height.
         * @param transparent Whether the transparent mode is enabled.
         */
        public AssetPrefab(float x, float y, boolean transparent) {
            this.initial_position_x = x;
            this.initial_position_y = y;
            this.transparent_mode = transparent;
        }
    }
}
