/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.assets;

import cn.harryh.arkpets.utils.Version;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.annotation.JSONField;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Objects;
import java.util.Properties;


/** The models dataset ({@code models_data.json}): the list of every available model and where its files are stored. */
public class ModelsDataset {
    /** The resource with the English names of the enemies, keyed by asset id. */
    private static final String enemyNamesPath = "/lang/enemy_names_en.properties";

    /** The storage directory of each model type. */
    public final HashMap<String, File> storageDirectory;
    /** The display name of each sort tag. */
    public final HashMap<String, String> sortTags;
    /** The version of the game data the dataset was built from. */
    public final String gameDataVersionDescription;
    /** The game server region the dataset was built from. */
    public final String gameDataServerRegion;
    /** Every model of the dataset, sorted by directory. */
    public final ModelItemGroup data;
    /** The lowest ArkPets version that can use this dataset. */
    public final Version arkPetsCompatibility;

    /** Parses a dataset from its JSON content.
     * @param jsonObject The content of the dataset file.
     * @throws DatasetKeyException If a required key is missing or invalid.
     */
    public ModelsDataset(JSONObject jsonObject) {
        this(jsonObject.toJavaObject(ModelsDatasetBean.class));
    }

    /** Builds a dataset from its deserialized bean, filling in the fields that the file does not store directly.
     * @param bean The deserialized dataset.
     * @throws DatasetKeyException If a required key is missing or invalid.
     */
    protected ModelsDataset(ModelsDatasetBean bean) {
        Objects.requireNonNull(bean);

        storageDirectory = new HashMap<>();
        if (bean.storageDirectory == null || bean.storageDirectory.isEmpty())
            throw new DatasetKeyException("storageDirectory");
        for (String key : bean.storageDirectory.keySet())
            storageDirectory.put(key, Path.of(bean.storageDirectory.get(key)).toFile());

        sortTags = bean.sortTags;
        gameDataVersionDescription = bean.gameDataVersionDescription;
        gameDataServerRegion = bean.gameDataServerRegion;

        if (bean.data == null || bean.data.isEmpty())
            throw new DatasetKeyException("data");
        Properties enemyNames = null;
        data = new ModelItemGroup();
        for (String key : bean.data.keySet()) {
            // Pre deserialization
            ModelItem modelItem = bean.data.get(key).toJavaObject(ModelItem.class);
            // Make up for `assetDir` field
            if (modelItem == null || !storageDirectory.containsKey(modelItem.type))
                throw new DatasetKeyException("type");
            modelItem.key = key;
            modelItem.assetDir = Path.of(storageDirectory.get(modelItem.type).toString(), key).toFile();
            // The dataset is built from the Chinese server, so enemies have no English name.
            // Fill it from the global server names, which also makes them searchable in English.
            if ("Enemy".equals(modelItem.type) && modelItem.assetId != null
                    && (modelItem.appellation == null || modelItem.appellation.isBlank())) {
                if (enemyNames == null)
                    enemyNames = loadEnemyNames();
                modelItem.appellation = enemyNames.getProperty(modelItem.assetId);
            }
            // Compatible to lower version dataset
            if (modelItem.assetList == null && modelItem.assetId != null && modelItem.checksum != null) {
                HashMap<String, Object> defaultFileMap = new HashMap<>();
                for (String fileType : ModelItem.extensions)
                    defaultFileMap.put(fileType, modelItem.assetId + fileType);
                modelItem.assetList = new JSONObject(defaultFileMap);
            }
            data.add(modelItem);
        }
        data.sort();

        arkPetsCompatibility = new Version(bean.arkPetsCompatibility);
    }


    /** Loads the English names of the enemies.
     * @return The names keyed by asset id, empty if the resource is missing or unreadable.
     */
    private static Properties loadEnemyNames() {
        Properties names = new Properties();
        try (InputStream in = ModelsDataset.class.getResourceAsStream(enemyNamesPath)) {
            if (in != null)
                names.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            // Missing names only mean the enemies keep their Chinese name.
        }
        return names;
    }

    /** Thrown when a required key of the dataset is missing or invalid. */
    public static class DatasetKeyException extends IllegalArgumentException {
        /** @param keyName The name of the key. */
        public DatasetKeyException(String keyName) {
            super("The key \"" + keyName + "\" not found or invalid.");
        }
    }


    /** The raw structure of the dataset file, as deserialized by fastjson. */
    protected static class ModelsDatasetBean implements Serializable {
        private HashMap<String, String> storageDirectory;
        private HashMap<String, String> sortTags;
        private String gameDataVersionDescription;
        private String gameDataServerRegion;
        private HashMap<String, JSONObject> data;
        private int[] arkPetsCompatibility;

        @JSONField
        public void setStorageDirectory(HashMap<String, String> storageDirectory) {
            this.storageDirectory = storageDirectory;
        }

        @JSONField
        public void setSortTags(HashMap<String, String> sortTags) {
            this.sortTags = sortTags;
        }

        @JSONField
        public void setGameDataVersionDescription(String gameDataVersionDescription) {
            this.gameDataVersionDescription = gameDataVersionDescription;
        }

        @JSONField
        public void setGameDataServerRegion(String gameDataServerRegion) {
            this.gameDataServerRegion = gameDataServerRegion;
        }

        @JSONField
        public void setData(HashMap<String, JSONObject> data) {
            this.data = data;
        }

        @JSONField
        public void setArkPetsCompatibility(int[] arkPetsCompatibility) {
            this.arkPetsCompatibility = arkPetsCompatibility;
        }
    }
}
