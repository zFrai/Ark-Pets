/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.assets;

import cn.harryh.arkpets.assets.ModelItem.PropertyExtractor;
import com.github.houbb.opencc4j.util.ZhConverterUtil;

import java.util.*;
import java.util.function.Predicate;


/** The class implements the Collection of {@link ModelItem}.
 * <hr>
 * The structure of the root directory may be like what is shown below.
 * Each {@code SubDir} represents an {@code ModelItem}.
 *
 * <blockquote><pre>
 * +-RootDir
 * |-+-SubDir1 (whose name is the model name of xxx)
 * | |---xxx.atlas
 * | |---xxx.png
 * | |---xxx.skel
 * |---SubDir2
 * |---SubDir3
 * |---...</pre>
 * </blockquote>
 *
 * @since ArkPets 2.4
 */
public class ModelItemGroup implements Collection<ModelItem> {
    /** The Model Items, in order. */
    protected final ArrayList<ModelItem> modelItemList;
    // The same Model Items as a hash set, so that contains() and add() take constant time instead of scanning the
    // list. With about a thousand models, the keyword search (which checks contains() for every model in every
    // rule) went from about a million comparisons per keystroke to a few thousand.
    private final HashSet<ModelItem> modelItemSet;

    /** Initializes a group with a copy of the given Model Items.
     * @param modelItemList The Model Items.
     */
    public ModelItemGroup(Collection<ModelItem> modelItemList) {
        this.modelItemList = new ArrayList<>(modelItemList);
        this.modelItemSet = new HashSet<>(modelItemList);
    }

    /** Initializes an empty group. */
    public ModelItemGroup() {
        this(new ArrayList<>());
    }

    /** Searches the Model Items whose {@code name} and {@code appellation} match the given keywords.
     * @param keyWords The given keywords. Each keyword should be separated by a blank.
     * @return A Model Item Group. Returns {@code this} if the parameter {@code keyWords} is {@code null} or empty.
     */
    public ModelItemGroup searchByKeyWords(String keyWords) {
        if (keyWords == null || keyWords.isEmpty())
            return this;
        // Word list: uppercase and deduplicate
        String[] wordList = deduplicateArray(keyWords.toUpperCase().split(" "));
        // Word list: extend with zh-Hans and zh-Hant conversions
        String[] wordListST = deduplicateArray(concatArrays(
                wordList,
                ZhConverterUtil.toSimple(keyWords).toUpperCase().split(" "),
                ZhConverterUtil.toTraditional(keyWords).toUpperCase().split(" ")
        ));
        ModelItemGroup result = new ModelItemGroup();

        // Rule: exactly match name or appellation (e.g. "W"), so that such models come first
        String whole = keyWords.trim().toUpperCase();
        for (ModelItem model : this) {
            if ((model.name != null && model.name.toUpperCase().equals(whole))
                    || (model.appellation != null && model.appellation.toUpperCase().equals(whole)))
                result.add(model);
        }

        // Rule: match name
        for (ModelItem model : this) {
            if (!result.contains(model) && model.name != null) {
                String upper = model.name.toUpperCase();
                for (String word : wordListST) {
                    if (upper.contains(word)) {
                        result.add(model);
                        break;
                    }
                }
            }
        }

        // Rule: match appellation
        for (ModelItem model : this) {
            if (!result.contains(model) && model.appellation != null) {
                String upper = model.appellation.toUpperCase();
                for (String word : wordList) {
                    if (upper.contains(word)) {
                        result.add(model);
                        break;
                    }
                }
            }
        }

        // Rule: match Pinyin suoxie
        for (ModelItem model : this) {
            if (!result.contains(model) && model.getPinyinSuoxie() != null) {
                String upper = model.getPinyinSuoxie().toUpperCase();
                for (String word : wordList) {
                    if (upper.contains(word)) {
                        result.add(model);
                        break;
                    }
                }
            }
        }

        // Rule: match Pinyin quanpin
        for (ModelItem model : this) {
            if (!result.contains(model) && model.getPinyinQuanpin() != null) {
                String upper = model.getPinyinQuanpin().toUpperCase();
                for (String word : wordList) {
                    if (upper.contains(word)) {
                        result.add(model);
                        break;
                    }
                }
            }
        }

        // Rule: match skin group name
        for (ModelItem model : this) {
            if (!result.contains(model) && model.skinGroupName != null) {
                String upper = model.skinGroupName.toUpperCase();
                for (String word : wordListST) {
                    if (upper.contains(word)) {
                        result.add(model);
                        break;
                    }
                }
            }
        }

        return result;
    }

    /** Searches the Model Item whose relative path provided by {@code getLocation} matches the given path string.
     * @param relPath The given path string.
     * @return The first matched Model Item. Returns {@code null} if no one matched.
     */
    public ModelItem searchByRelPath(String relPath) {
        if (relPath == null || relPath.isEmpty())
            return null;
        for (ModelItem model : this)
            if (model.getLocation().equalsIgnoreCase(relPath))
                return model;
        return null;
    }

    /** Collects the values of a specified property of the Model Items.
     * @param property A property extractor.
     * @return A Set that contains all the possible values of the property.
     * @param <T> The type of the property value.
     */
    public <T> Set<T> extract(PropertyExtractor<T> property) {
        HashSet<T> result = new HashSet<>();
        for (ModelItem item : this)
            result.addAll(property.apply(item));
        return result;
    }

    /** Returns a new Model Item Group consisting of the Model Items that match the given predicate.
     * @param predicate A predicate to apply to each Model Item to determine if it should be included.
     * @return A Model Item Group.
     */
    public ModelItemGroup filter(Predicate<ModelItem> predicate) {
        return new ModelItemGroup(modelItemList.stream().filter(predicate).toList());
    }

    /** Returns a new Model Item Group consisting of the Model Items whose property satisfied the requirements.
     * @param property A property extractor.
     * @param filterValues The property values to be matched.
     * @param mode The {@link ModelItemGroup.FilterMode}.
     * @return A Model Item Group.
     * @param <T> The type of the property value.
     */
    public <T> ModelItemGroup filter(PropertyExtractor<T> property, Set<T> filterValues, int mode) {
        final boolean TRUE = (mode & FilterMode.MATCH_REVERSE) == 0;
        return filter(item -> {
            Set<T> itemValues = property.apply(item);
            if ((mode & FilterMode.MATCH_ANY) != 0) {
                for (T value : itemValues)
                    if (filterValues.contains(value))
                        return TRUE;
            } else {
                if (itemValues.containsAll(filterValues))
                    return TRUE;
            }
            return !TRUE;
        });
    }

    /** Returns a new Model Item Group consisting of the Model Items whose property satisfied the requirements.
     * @param property A property extractor.
     * @param filterValues The property values to be matched.
     * @return A Model Item Group.
     * @param <T> The type of the property value.
     */
    public <T> ModelItemGroup filter(PropertyExtractor<T> property, Set<T> filterValues) {
        return filter(property, filterValues, 0);
    }

    /** Sorts the Model Items by their {@code assetDir} in natural order.
     */
    public void sort() {
        modelItemList.sort(Comparator.comparing(model -> model.assetDir, Comparator.naturalOrder()));
    }

    /** Concatenates three arrays into a new one. */
    protected static String[] concatArrays(String[] array1, String[] array2, String[] array3) {
        String[] result = new String[array1.length + array2.length + array3.length];
        System.arraycopy(array1, 0, result, 0, array1.length);
        System.arraycopy(array2, 0, result, array1.length, array2.length);
        System.arraycopy(array3, 0, result, array1.length + array2.length, array3.length);
        return result;
    }

    /** Removes the duplicates of an array, keeping the first occurrence of each value. */
    protected static String[] deduplicateArray(String[] array) {
        return Arrays.stream(array).distinct().toArray(String[]::new);
    }


    /** The flags of {@link #filter(PropertyExtractor, Set, int)}, which can be combined with {@code |}. */
    public static class FilterMode {
        public static final int MATCH_ANY     = 0b1;
        public static final int MATCH_REVERSE = 0b10;
    }


    @Override
    public Iterator<ModelItem> iterator() {
        // Wraps the list iterator so that a removal through it (e.g. by removeIf) also updates the hash set.
        Iterator<ModelItem> inner = modelItemList.iterator();
        return new Iterator<>() {
            private ModelItem last;

            @Override
            public boolean hasNext() {
                return inner.hasNext();
            }

            @Override
            public ModelItem next() {
                last = inner.next();
                return last;
            }

            @Override
            public void remove() {
                inner.remove();
                modelItemSet.remove(last);
            }
        };
    }

    @Override
    public boolean add(ModelItem modelItem) {
        // A group never holds the same model twice
        return modelItemSet.add(modelItem) && modelItemList.add(modelItem);
    }

    @Override
    public boolean addAll(Collection<? extends ModelItem> c) {
        int size = size();
        c.forEach(this::add);
        return size != size();
    }

    @Override
    public boolean contains(Object o) {
        return modelItemSet.contains(o);
    }

    @Override
    public boolean containsAll(Collection<?> c) {
        return modelItemSet.containsAll(c);
    }

    @Override
    public boolean remove(Object o) {
        modelItemSet.remove(o);
        return modelItemList.remove(o);
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        boolean changed = modelItemList.removeAll(c);
        if (changed)
            rebuildSet();
        return changed;
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        boolean changed = modelItemList.retainAll(c);
        if (changed)
            rebuildSet();
        return changed;
    }

    @Override
    public void clear() {
        modelItemList.clear();
        modelItemSet.clear();
    }

    private void rebuildSet() {
        modelItemSet.clear();
        modelItemSet.addAll(modelItemList);
    }

    @Override
    public boolean isEmpty() {
        return modelItemList.isEmpty();
    }

    @Override
    public int size() {
        return modelItemList.size();
    }

    @Override
    public Object[] toArray() {
        return modelItemList.toArray();
    }

    @Override
    public <T> T[] toArray(T[] a) {
        return modelItemList.toArray(a);
    }
}
