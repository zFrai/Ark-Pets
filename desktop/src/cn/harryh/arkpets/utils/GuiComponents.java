/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.utils;

import cn.harryh.arkpets.Const;
import cn.harryh.arkpets.i18n.I18n;
import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXTreeTableColumn;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.DoublePropertyBase;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.io.Serializable;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Function;


/** Reusable helpers that set up the JavaFX controls of the launcher (sliders, combo boxes, dialogs, toasts, ...). */
public class GuiComponents {
    /** A useful tool to initialize a {@link Slider} control.
     * @param <N> The value type of the Slider.
     */
    @SuppressWarnings("UnusedReturnValue")
    abstract public static class SliderSetup<N extends Number> {
        /** The slider being set up. */
        protected final Slider slider;
        /** The label that shows the value, or {@code null}. */
        protected Labeled display;
        /** The validated value of the slider, which the listeners observe instead of the raw slider value. */
        protected final DoubleProperty proxy;
        /** Snaps the slider to a valid value and updates {@link #proxy}. */
        protected final ChangeListener<? super Number> listener;
        /** Updates the text of {@link #display}. */
        protected ChangeListener<? super Number> listenerForDisplay;
        /** The listener set by {@link #setOnChanged(ChangeListener)}. */
        protected ChangeListener<? super Number> listenerForExternal;
        protected static final double initialValue = Double.MIN_VALUE;

        /** Sets up a slider so that it only takes valid values.
         * @param slider The slider.
         */
        public SliderSetup(Slider slider) {
            this.slider = slider;
            this.slider.setValue(Double.NaN);
            // Initialize the property proxy.
            this.proxy = new DoublePropertyBase(initialValue) {
                @Override
                public Object getBean() {
                    return SliderSetup.this;
                }

                @Override
                public String getName() {
                    return "value";
                }
            };
            // Add a listener to the slider to bind the property proxy to it.
            listener = (observable, oldValue, newValue) -> {
                double validatedValue = getValidatedValue().doubleValue();
                if (validatedValue != getSliderValue())
                    setSliderValue(validatedValue);
                else
                    this.proxy.setValue(validatedValue);
            };
            slider.valueProperty().addListener(listener);
        }

        /** Converts a raw slider value into the nearest valid value.
         * @param rawValue The raw value.
         * @return The valid value.
         */
        abstract protected N adjustValue(double rawValue);

        /** Shows the value of the slider in a label.
         * @param display The label.
         * @param format The format of the value, as in {@link String#format(String, Object...)}.
         * @param tooltipText The tooltip of the label.
         * @return This instance.
         */
        public final SliderSetup<N> setDisplay(Labeled display, String format, String tooltipText) {
            this.display = display;
            GuiPrefabs.addTooltip(display, tooltipText);
            // Add the listener to update the display's text.
            if (listenerForDisplay != null)
                proxy.removeListener(listenerForDisplay);
            listenerForDisplay = (observable, oldValue, newValue) ->
                    display.setText(String.format(format, getValidatedValue()));
            proxy.addListener(listenerForDisplay);
            return this;
        }

        /** Sets what to do when the valid value changes. Replaces the previous handler.
         * @param handler The handler, or {@code null} to remove it.
         * @return This instance.
         */
        public final SliderSetup<N> setOnChanged(ChangeListener<? super Number> handler) {
            if (listenerForExternal != null)
                proxy.removeListener(listenerForExternal);
            listenerForExternal = handler;
            if (listenerForExternal != null)
                proxy.addListener(listenerForExternal);
            return this;
        }

        /** Sets the range of the slider.
         * @return This instance.
         */
        public final SliderSetup<N> setRange(N min, N max) {
            slider.setMin(min.doubleValue());
            slider.setMax(max.doubleValue());
            return this;
        }

        /** Sets the ticks of the slider.
         * @param majorTickUnit The distance between two major ticks.
         * @param minorTickCount The number of minor ticks between two major ticks.
         * @return This instance.
         */
        public final SliderSetup<N> setTicks(N majorTickUnit, int minorTickCount) {
            slider.setMajorTickUnit(majorTickUnit.doubleValue());
            slider.setMinorTickCount(minorTickCount);
            return this;
        }

        /** Sets the value of the slider; it is snapped to a valid value.
         * @return This instance.
         */
        public final SliderSetup<N> setSliderValue(double newValue) {
            slider.setValue(newValue);
            return this;
        }

        /** Disables or enables the slider.
         * @return This instance.
         */
        public final SliderSetup<N> setDisable(boolean disable) {
            slider.setDisable(disable);
            return this;
        }

        /** Gets the raw value of the slider. */
        public final double getSliderValue() {
            return slider.getValue();
        }

        /** Gets the valid value nearest to the raw value of the slider. */
        public final N getValidatedValue() {
            return adjustValue(getSliderValue());
        }
    }


    /** A useful tool to initialize a {@link ComboBox} control whose items are numeric values.
     * @param <N> The value type of the items.
     */
    @SuppressWarnings("UnusedReturnValue")
    public static class ComboBoxSetup<N extends Serializable> {
        /** The combo box being set up. */
        protected final ComboBox<NamedItem<N>> comboBox;

        /** @param comboBox The combo box. */
        public ComboBoxSetup(ComboBox<NamedItem<N>> comboBox) {
            this.comboBox = comboBox;
        }

        /** Replaces the items of the combo box.
         * @return This instance.
         */
        @SafeVarargs
        public final ComboBoxSetup<N> setItems(NamedItem<N>... elements) {
            comboBox.getItems().setAll(elements);
            return this;
        }

        /** Selects the item with the given value, adding it first if there is none.
         * @param targetValue The value.
         * @param defaultName The name of the added item.
         * @return This instance.
         */
        public final ComboBoxSetup<N> selectValue(N targetValue, String defaultName) {
            if (NamedItem.match(comboBox.getItems(), targetValue) == null)
                comboBox.getItems().add(new NamedItem<>(defaultName, targetValue));
            comboBox.getSelectionModel().select(NamedItem.match(comboBox.getItems(), targetValue));
            return this;
        }

        /** Sets what to do when another item is selected. Clearing the selection is ignored.
         * @return This instance.
         */
        public final ComboBoxSetup<N> setOnNonNullValueUpdated(ChangeListener<NamedItem<N>> listener) {
            comboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue != null)
                    listener.changed(observable, oldValue, newValue);
            });
            return this;
        }
    }


    /** A useful tool to transform a {@link Canvas} into a dot picker control
     * that allows user to pick a dot on a 2D plane.
     * Note that the dot's x and y property ranges from {@code 0} (left/top) to {@code 1} (right/bottom),
     * which is called "the relative position".
     */
    public static class DotPickerSetup {
        public static final Color themeColor = GuiPrefabs.COLOR_INFO;
        public static final Color alarmColor = GuiPrefabs.COLOR_WARNING;
        public static final double metaLengthFactor = 0.025;
        public static final double referLineThreshold = 0.025;

        /** The canvas the picker draws on. */
        public final Canvas canvas;
        /** The graphics context of the canvas. */
        public final GraphicsContext gc;

        /** The handler called when a dot is picked. */
        protected EventHandler<ActionEvent> listener;
        protected boolean picked = false;
        protected boolean pending = false;
        protected double pickedRelX = 0;
        protected double pickedRelY = 0;
        protected double pendingRelX = 0;
        protected double pendingRelY = 0;

        /** Turns a canvas into a dot picker.
         * @param canvas The canvas.
         */
        public DotPickerSetup(Canvas canvas) {
            this.canvas = canvas;
            this.gc = canvas.getGraphicsContext2D();
            canvas.setCursor(Cursor.CROSSHAIR);
            canvas.setOnMouseClicked(e -> {
                setRelXY(e.getX() / canvas.getWidth(), e.getY() / canvas.getHeight());
                if (listener != null)
                    listener.handle(new ActionEvent(this, canvas));
            });
            canvas.setOnMouseDragged(e -> setPendingRelXY(e.getX() / canvas.getWidth(), e.getY() / canvas.getHeight()));
            canvas.setOnMouseMoved(e -> setPendingRelXY(e.getX() / canvas.getWidth(), e.getY() / canvas.getHeight()));
            canvas.setOnMouseExited(e -> {
                pending = false;
                repaint();
            });
        }

        /** Gets the relative X position of the picked dot, from 0 (left) to 1 (right). */
        public final double getRelX() {
            return pickedRelX;
        }

        /** Gets the relative Y position of the picked dot, from 0 (top) to 1 (bottom). */
        public final double getRelY() {
            return pickedRelY;
        }

        /** Sets what to do when the user picks a dot. */
        public final void setOnDotPicked(EventHandler<ActionEvent> listener) {
            this.listener = listener;
        }

        /** Picks a dot at the given relative position and redraws. */
        public final void setRelXY(double x, double y) {
            picked = true;
            pickedRelX = x;
            pickedRelY = y;
            repaint();
        }

        /** Shows the dot under the cursor (not picked yet) and redraws. */
        protected final void setPendingRelXY(double x, double y) {
            pending = true;
            pendingRelX = x;
            pendingRelY = y;
            repaint();
        }

        /** Redraws the picker. A position near the center snaps to it, and a guide line is drawn. */
        protected void repaint() {
            double maxSide = Math.max(canvas.getWidth(), canvas.getHeight());
            double lineSize = maxSide * metaLengthFactor / 2;
            double dotSize = maxSide * metaLengthFactor * 2;
            gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
            // Rectangle
            gc.setFill(Color.WHITE);
            gc.fillRoundRect(lineSize / 2, lineSize / 2,
                    canvas.getWidth() - lineSize, canvas.getHeight() - lineSize, dotSize, dotSize);
            gc.setLineWidth(lineSize);
            gc.setStroke(themeColor.deriveColor(0, 1, 1, 0.7));
            gc.strokeRoundRect(lineSize / 2, lineSize / 2,
                    canvas.getWidth() - lineSize, canvas.getHeight() - lineSize, dotSize, dotSize);
            // Reference lines
            if (picked) {
                pickedRelX = Math.abs(pickedRelX - 0.5) <= referLineThreshold ? 0.5 : pickedRelX;
                pickedRelY = Math.abs(pickedRelY - 0.5) <= referLineThreshold ? 0.5 : pickedRelY;
            }
            if (pending) {
                gc.setFill(alarmColor.deriveColor(0, 1, 1, 0.5));
                if (Math.abs(pendingRelX - 0.5) <= referLineThreshold) {
                    pendingRelX = 0.5;
                    gc.fillRect(canvas.getWidth() / 2 - lineSize / 2, lineSize,
                            lineSize, canvas.getHeight() - lineSize * 2);
                }
                if (Math.abs(pendingRelY - 0.5) <= referLineThreshold) {
                    pendingRelY = 0.5;
                    gc.fillRect(lineSize, canvas.getHeight() / 2 - lineSize / 2,
                            canvas.getWidth() - lineSize * 2, lineSize);
                }
            }
            // Dots
            if (picked) {
                gc.setFill(themeColor);
                gc.fillRoundRect(pickedRelX * canvas.getWidth() - dotSize / 2,
                        pickedRelY * canvas.getHeight() - dotSize / 2,
                        dotSize, dotSize, dotSize, dotSize);
            }
            if (pending) {
                gc.setFill(themeColor.deriveColor(0, 1, 1, 0.3));
                gc.fillRoundRect(pendingRelX * canvas.getWidth() - dotSize / 2,
                        pendingRelY * canvas.getHeight() - dotSize / 2,
                        dotSize, dotSize, dotSize, dotSize);
            }
        }
    }


    /** A useful tool to make a {@link TabPane} to be responsive to its content's height.
     */
    public static class TabPaneSetup {
        private final TabPane tabPane;
        private final Duration animDuration;
        private final double tabHeaderHeight;

        private final static double defaultTabHeaderHeight = 50.0;

        /** @param tabPane The tab pane.
         * @param animDuration The duration of the height animation.
         */
        public TabPaneSetup(TabPane tabPane, Duration animDuration) {
            this(tabPane, animDuration, defaultTabHeaderHeight);
        }

        /** @param tabPane The tab pane.
         * @param animDuration The duration of the height animation.
         * @param tabHeaderHeight The height of the tab headers, added to the height of the content.
         */
        public TabPaneSetup(TabPane tabPane, Duration animDuration, double tabHeaderHeight) {
            this.tabPane = tabPane;
            this.animDuration = animDuration;
            this.tabHeaderHeight = tabHeaderHeight;
        }

        /** Makes the tab pane animate its height to fit the content of each selected tab. */
        public void makeResponsive() {
            tabPane.getSelectionModel().clearSelection();
            tabPane.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> responseTabHeight(newValue));
        }

        private void responseTabHeight(Tab tab) {
            if (tab != null && tab.getContent() instanceof Region tabContent) {
                tabContent.applyCss();
                tabContent.layout();

                double targetHeight = tabContent.prefHeight(-1) + tabHeaderHeight;

                Timeline timeline = new Timeline(
                        new KeyFrame(Duration.ZERO, new KeyValue(tabPane.prefHeightProperty(), tabPane.getHeight())),
                        new KeyFrame(animDuration, new KeyValue(tabPane.prefHeightProperty(), targetHeight))
                );
                timeline.play();
            }
        }
    }


    /** A useful tool to create a {@link TreeTableColumn}.
     * @param <S> The type of the cell items.
     * @param <T> The type of the cell values.
     */
    @SuppressWarnings("UnusedReturnValue")
    public static class TreeTableColumnSetup<S, T> {
        private final TreeTableColumn<S, T> column;

        /** @param column The column to set up. */
        public TreeTableColumnSetup(TreeTableColumn<S, T> column) {
            this.column = column;
        }

        /** Sets up a new column. */
        public TreeTableColumnSetup() {
            this(new JFXTreeTableColumn<>());
        }

        /** Sets the header text of the column.
         * @return This instance.
         */
        public TreeTableColumnSetup<S, T> setText(String text) {
            column.setText(text);
            return this;
        }

        /** Sets whether the user can move the column.
         * @return This instance.
         */
        public TreeTableColumnSetup<S, T> setReorderable(boolean reorderable) {
            column.setReorderable(reorderable);
            return this;
        }

        /** Sets how the value of a cell is read from its row item.
         * @return This instance.
         */
        public TreeTableColumnSetup<S, T> setValueExtractor(Function<S, T> extractor) {
            column.setCellValueFactory(cellDataFeatures -> {
                S rawValue = cellDataFeatures.getValue().getValue();
                if (rawValue == null || extractor == null)
                    return null;
                return new SimpleObjectProperty<>(extractor.apply(rawValue));
            });
            return this;
        }

        /** Adds the column to a tree table.
         * @return This instance.
         */
        public TreeTableColumnSetup<S, T> attachTo(TreeTableView<S> treeTableView) {
            treeTableView.getColumns().add(column);
            return this;
        }
    }


    /** A slider of integers. */
    public static final class SimpleIntegerSliderSetup extends SliderSetup<Integer> {
        /** @param slider The slider. */
        public SimpleIntegerSliderSetup(Slider slider) {
            super(slider);
        }

        @Override
        protected Integer adjustValue(double rawValue) {
            return Math.toIntExact(Math.round(rawValue));
        }
    }


    /** A slider of integers that are multiples of a given number. */
    public static final class SimpleMultipleIntegerSliderSetup extends SliderSetup<Integer> {
        private final float commonMultiple;

        /** @param slider The slider.
         * @param commonMultiple The number every value is a multiple of.
         */
        public SimpleMultipleIntegerSliderSetup(Slider slider, float commonMultiple) {
            super(slider);
            this.commonMultiple = commonMultiple;
        }

        @Override
        protected Integer adjustValue(double rawValue) {
            return Math.toIntExact(Math.round(Math.round(rawValue / commonMultiple) * commonMultiple));
        }
    }


    /** An item of a combo box: a value and the name shown for it. */
    public record NamedItem<N extends Serializable>(String name, N value) {
        @Override
        public String toString() {
            return name;
        }

        /** Finds the item with the given value.
         * @return The first matching item, or {@code null}.
         */
        public static <N extends Serializable> NamedItem<N> match(List<NamedItem<N>> candidateOptions, N targetValue) {
            for (NamedItem<N> i : candidateOptions)
                if (targetValue.equals(i.value))
                    return i;
            return null;
        }
    }


    /** A colored bar with an icon and a text, shown at the top of a pane while a condition holds. */
    abstract public static class NoticeBar {
        protected static final double borderRadius = 8;
        protected static final double internalSpacing = 8;
        protected static final double iconScale = 0.75;
        protected static final double inserts = 4;
        protected static final double widthScale = 0.85;
        /** The pane the bar is added to. */
        protected final Pane container;
        /** The bar, or {@code null} while it is hidden. */
        protected Pane noticeBar;

        /** @param root The pane the bar is added to. */
        public NoticeBar(Pane root) {
            container = root;
        }

        /** Shows or hides the bar according to {@link #isToActivate()}. */
        public final void refresh() {
            if (isToActivate())
                activate();
            else
                suppress();
        }

        /** Shows the bar, with an animation. Does nothing if it is already shown. */
        public final void activate() {
            if (noticeBar == null) {
                noticeBar = getNoticeBar(getWidth(), getHeight());
                container.getChildren().add(noticeBar);
                ScaleTransition transition = new ScaleTransition(Const.durationFast, noticeBar);
                transition.setFromY(0.1);
                transition.setToY(1);
                transition.play();
            }
        }

        /** Hides the bar, with an animation. Does nothing if it is already hidden. */
        public final void suppress() {
            if (noticeBar != null) {
                final Pane finalNoticeBar = noticeBar;
                noticeBar = null;
                ScaleTransition transition = new ScaleTransition(Const.durationFast, finalNoticeBar);
                transition.setFromY(1);
                transition.setToY(0.1);
                transition.setOnFinished(e -> container.getChildren().remove(finalNoticeBar));
                transition.play();
            }
        }

        /** Gets the color of the bar. */
        abstract protected Color getColor();

        /** Gets the SVG path of the icon. */
        abstract protected String getIconSVGPath();

        /** Gets the text of the bar. */
        abstract protected String getText();

        /** Whether the bar should be shown. Subclasses that use {@link #refresh()} must override it. */
        protected boolean isToActivate() {
            throw new UnsupportedOperationException("Unimplemented method invoked");
        }

        /** Gets the height of the bar. */
        protected double getHeight() {
            return Font.getDefault().getSize() * 2;
        }

        /** Gets the width of the bar, a fraction of the width of the parent. */
        protected double getWidth() {
            Region region = (Region) container.getParent();
            double regionWidth = region.getWidth() - region.getInsets().getLeft() - region.getInsets().getRight();
            return regionWidth * widthScale;
        }

        /** Builds the bar. It is clickable only if the subclass overrides {@link #onClick(MouseEvent)}. */
        protected Pane getNoticeBar(double width, double height) {
            // Colors
            Color color = getColor();
            BackgroundFill bgFill = new BackgroundFill(
                    color.deriveColor(0, 0.5, 1.5, 0.25),
                    new CornerRadii(borderRadius),
                    new Insets(inserts)
            );
            // Layouts
            HBox bar = new HBox(internalSpacing);
            bar.setBackground(new Background(bgFill));
            bar.setMinSize(width, height);
            bar.setAlignment(Pos.CENTER_LEFT);
            SVGPath icon = new SVGPath();
            icon.setContent(getIconSVGPath());
            icon.setFill(color);
            icon.setScaleX(iconScale);
            icon.setScaleY(iconScale);
            icon.setTranslateX(inserts);
            Label label = new Label(getText());
            label.setMinWidth(width * widthScale * widthScale);
            label.setPadding(new Insets(inserts));
            label.setTextFill(color);
            label.setWrapText(true);
            bar.getChildren().addAll(icon, label);
            // Click event
            try {
                Method onClick = getClass().getDeclaredMethod("onClick", MouseEvent.class);
                if (!NoticeBar.class.equals(onClick.getDeclaringClass())) {
                    // If the method "onClick" has been overridden:
                    bar.setCursor(Cursor.HAND);
                    bar.setOnMouseClicked(this::onClick);
                }
            } catch (Exception ignored) {
            }
            return bar;
        }

        /** Called when the bar is clicked. Does nothing unless overridden. */
        protected void onClick(MouseEvent event) {
        }
    }


    /** A dialog that explains something to the user, e.g. what an option does or why a value is risky. */
    abstract public static class Handbook {
        public boolean hasShown = false;

        /** Initializes a handbook that has not been shown yet. */
        public Handbook() {
        }

        /** Gets the title of the dialog. */
        abstract protected String getTitle();

        /** Gets the header of the dialog. */
        abstract protected String getHeader();

        /** Gets the text of the dialog. */
        abstract protected String getContent();

        /** Gets the icon of the dialog. */
        abstract protected SVGPath getIcon();

        /** Whether the handbook has been shown. */
        protected boolean hasShown() {
            return hasShown;
        }

        /** Marks the handbook as shown. */
        protected void setShown() {
            hasShown = true;
        }

        /** Shows the handbook in a dialog.
         * @param root The pane the dialog is shown on.
         */
        public void show(StackPane root) {
            GuiPrefabs.Dialogs.createCommonDialog(root,
                    getIcon(),
                    getTitle(),
                    getHeader(),
                    getContent(),
                    null
            ).show();
            setShown();
        }

        /** Shows the handbook unless it has been shown before.
         * @param root The pane the dialog is shown on.
         */
        public void showIfNotShownBefore(StackPane root) {
            if (!hasShown())
                show(root);
        }
    }


    /** A handbook that tells why the value of an option is invalid. */
    abstract public static class ControlDangerHandbook extends Handbook {
        /** Initializes the handbook. */
        public ControlDangerHandbook() {
            super();
        }

        @Override
        public String getTitle() {
            return I18n.t("无效配置");
        }

        @Override
        protected SVGPath getIcon() {
            return GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_DANGER, GuiPrefabs.COLOR_DANGER);
        }
    }


    /** A handbook that warns about a risky value of an option. */
    abstract public static class ControlWarningHandbook extends Handbook {
        /** Initializes the handbook. */
        public ControlWarningHandbook() {
            super();
        }

        @Override
        public String getTitle() {
            return I18n.t("临界警告");
        }

        @Override
        protected SVGPath getIcon() {
            return GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_WARNING_ALT, GuiPrefabs.COLOR_WARNING);
        }
    }


    /** A handbook that explains an option; its header is the text of the option's control. */
    abstract public static class ControlHelpHandbook extends Handbook {
        private final Labeled control;

        /** @param control The control of the option. */
        public ControlHelpHandbook(Labeled control) {
            super();
            this.control = control;
        }

        @Override
        public String getTitle() {
            return I18n.t("选项说明");
        }

        @Override
        public String getHeader() {
            return control.getText();
        }

        @Override
        protected SVGPath getIcon() {
            return GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_HELP_ALT, GuiPrefabs.COLOR_INFO);
        }
    }


    /** A button that opens a handbook, shown as an icon next to an option. */
    abstract public static class HandbookEntrance {
        private static final double scale = 2.0 / 3;
        /** The pane the handbook is shown on. */
        protected final StackPane root;
        /** The button. */
        protected final ButtonBase target;
        /** The handbook. */
        protected final Handbook handbook;

        /** Turns a button into the entrance of a handbook.
         * @param root The pane the handbook is shown on.
         * @param target The button.
         */
        public HandbookEntrance(StackPane root, ButtonBase target) {
            this.root = root;
            this.target = target;
            handbook = getHandbook();

            SVGPath graphic = getIcon();
            graphic.setScaleX(scale);
            graphic.setScaleY(scale);
            target.setText("");
            target.setGraphic(graphic);
            if (target instanceof JFXButton jfxButton)
                jfxButton.setRipplerFill(Color.GRAY);
            target.setOnAction(e -> getHandbook().show(root));
        }

        /** Gets the icon of the button. */
        abstract protected SVGPath getIcon();

        /** Creates the handbook. */
        abstract protected Handbook getHandbook();
    }


    /** An entrance shown only while the value of an option is invalid. */
    abstract public static class DangerHandbookEntrance extends HandbookEntrance {
        /** @param root The pane the handbook is shown on.
         * @param target The button.
         */
        public DangerHandbookEntrance(StackPane root, ButtonBase target) {
            super(root, target);
            refresh();
        }

        /** Shows or hides the button according to the current value. */
        public void refresh() {
            target.setVisible(getEntranceVisibleCondition());
        }

        /** Shows or hides the button, and shows the handbook once the first time the value becomes invalid. */
        public void refreshAndEnsureDisplayed() {
            if (getEntranceVisibleCondition())
                handbook.showIfNotShownBefore(root);
            target.setVisible(getEntranceVisibleCondition());
        }

        /** Whether the button should be shown. */
        abstract protected boolean getEntranceVisibleCondition();

        @Override
        protected SVGPath getIcon() {
            return GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_DANGER, GuiPrefabs.COLOR_DANGER);
        }
    }


    /** An entrance shown only while the value of an option is risky. */
    abstract public static class WarningHandbookEntrance extends HandbookEntrance {
        /** @param root The pane the handbook is shown on.
         * @param target The button.
         */
        public WarningHandbookEntrance(StackPane root, ButtonBase target) {
            super(root, target);
            refresh();
        }

        /** Shows or hides the button according to the current value. */
        public void refresh() {
            target.setVisible(getEntranceVisibleCondition());
        }

        /** Shows or hides the button, and shows the handbook once the first time the value becomes risky. */
        public void refreshAndEnsureDisplayed() {
            if (getEntranceVisibleCondition())
                handbook.showIfNotShownBefore(root);
            target.setVisible(getEntranceVisibleCondition());
        }

        /** Whether the button should be shown. */
        abstract protected boolean getEntranceVisibleCondition();

        @Override
        protected SVGPath getIcon() {
            return GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_WARNING, GuiPrefabs.COLOR_WARNING);
        }
    }


    /** An entrance, always shown, that explains an option. */
    abstract public static class HelpHandbookEntrance extends HandbookEntrance {
        /** @param root The pane the handbook is shown on.
         * @param target The button.
         */
        public HelpHandbookEntrance(StackPane root, ButtonBase target) {
            super(root, target);
        }

        @Override
        protected SVGPath getIcon() {
            return GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_HELP, GuiPrefabs.COLOR_INFO);
        }
    }


    /** A small message shown at the bottom of the launcher, with optional buttons, that fades out by itself. */
    public static final class Toast {
        private final HBox pane;
        private Timeline line;

        /** @param toastPane The pane the toast is drawn in. */
        public Toast(HBox toastPane) {
            this.pane = toastPane;
        }

        private void buildToast(String text, String okText, String cancelText, Runnable okPressed, Runnable cancelPressed, SVGPath icon) {
            pane.getChildren().clear();
            if (icon != null) {
                pane.getChildren().add(icon);
            }
            Text txt = new Text(text);
            txt.setTextAlignment(TextAlignment.CENTER);
            pane.getChildren().add(txt);
            if (okPressed != null) {
                JFXButton okButton = new JFXButton();
                okButton.setRipplerFill(Color.GRAY);
                if (okText != null) {
                    okButton.setText(okText);
                    okButton.setPrefWidth(60.0);
                    okButton.getStyleClass().add("btn-primary");
                } else {
                    okButton.setGraphic(GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_CHECK, GuiPrefabs.COLOR_THEME));
                    okButton.setPrefWidth(20.0);
                    okButton.getStyleClass().add("btn-plain-dark");
                }
                okButton.setOnAction(e -> {
                    okPressed.run();
                    GuiPrefabs.fadeOutNode(pane, Const.durationFast, null);
                });
                okButton.setPrefHeight(20.0);
                pane.getChildren().add(okButton);
            }
            if (cancelPressed != null) {
                JFXButton cancelButton = new JFXButton();
                cancelButton.setRipplerFill(Color.GRAY);
                if (cancelText != null) {
                    cancelButton.setText(cancelText);
                    cancelButton.setPrefWidth(60.0);
                } else {
                    cancelButton.setGraphic(GuiPrefabs.Icons.getIcon(GuiPrefabs.Icons.SVG_CANCEL, GuiPrefabs.COLOR_THEME));
                    cancelButton.setPrefWidth(20.0);
                }
                cancelButton.getStyleClass().add("btn-plain-dark");
                cancelButton.setOnAction(e -> {
                    cancelPressed.run();
                    GuiPrefabs.fadeOutNode(pane, Const.durationFast, null);
                });
                cancelButton.setPrefHeight(20.0);
                pane.getChildren().add(cancelButton);
            }
        }

        /** Shows the toast.
         * @param time How long it stays fully visible, or {@code null} to keep it until a button is pressed.
         * @param onDismissed Called once it has faded out, or {@code null}.
         */
        public void playAnim(Duration time, Runnable onDismissed) {
            if (line != null) line.stop();
            if (time != null) {
                Duration timeWait = new Duration(time.toMillis() + Const.durationFast.toMillis());
                Duration timeHide = new Duration(timeWait.toMillis() + Const.durationFast.toMillis());
                line = new Timeline(
                        new KeyFrame(Duration.ZERO, new KeyValue(pane.opacityProperty(), 0)),
                        new KeyFrame(Const.durationFast, new KeyValue(pane.opacityProperty(), 1)),
                        new KeyFrame(timeWait, new KeyValue(pane.opacityProperty(), 1)),
                        new KeyFrame(timeHide, new KeyValue(pane.opacityProperty(), 0))
                );
            } else {
                GuiPrefabs.fadeInNode(pane, Const.durationFast, null);
                return;
            }
            line.setOnFinished(e -> {
                pane.setVisible(false);
                pane.setManaged(false);
                if (onDismissed != null) onDismissed.run();
            });
            line.setCycleCount(1);
            pane.setVisible(true);
            pane.setManaged(true);
            line.play();
        }

        /** Show a simple toast.
         */
        public void showText(String text, Duration time) {
            buildToast(text, null, null, null, null, null);
            playAnim(time, null);
        }

        /** Show a simple toast with icon.
         */
        public void showText(String text, SVGPath icon, Duration time) {
            buildToast(text, null, null, null, null, icon);
            playAnim(time, null);
        }

        /** Show a toast with undo button.
         */
        public void showUndo(String text, Runnable undoPressed, Runnable onDismissed, Duration time) {
            buildToast(text, null, I18n.t("撤销"), null, () -> {
                line.stop();
                undoPressed.run();
            }, null);
            playAnim(time, onDismissed);
        }

        /** Show a toast with undo button and custom icon.
         */
        public void showUndo(String text, Runnable undoPressed, Runnable onDismissed, SVGPath icon, Duration time) {
            buildToast(text, null, I18n.t("撤销"), null, () -> {
                line.stop();
                undoPressed.run();
            }, icon);
            playAnim(time, onDismissed);
        }

        /** Show a toast with undo button and custom text.
         */
        public void showUndo(String text, String undoText, Runnable undoPressed, Runnable onDismissed, Duration time) {
            buildToast(text, null, undoText, null, () -> {
                line.stop();
                undoPressed.run();
            }, null);
            playAnim(time, onDismissed);
        }

        /** Show a toast with undo button, custom text and icon.
         */
        public void showUndo(String text, String undoText, Runnable undoPressed, Runnable onDismissed, SVGPath icon, Duration time) {
            buildToast(text, null, undoText, null, () -> {
                line.stop();
                undoPressed.run();
            }, icon);
            playAnim(time, onDismissed);
        }

        /** Show a toast with ok and cancel button.
         */
        public void showOkCancel(String text, Runnable okPressed, Runnable cancelPressed, Duration time) {
            buildToast(text, null, null, okPressed, cancelPressed, null);
            playAnim(time, null);
        }

        /** Show a toast with ok, cancel button and custom icon.
         */
        public void showOkCancel(String text, Runnable okPressed, Runnable cancelPressed, SVGPath icon, Duration time) {
            buildToast(text, null, null, okPressed, cancelPressed, icon);
            playAnim(time, null);
        }

        /** Show a toast with custom ok and cancel button.
         */
        public void showOkCancel(String text, String okText, String cancelText, Runnable okPressed, Runnable cancelPressed, Duration time) {
            buildToast(text, okText, cancelText, okPressed, cancelPressed, null);
            playAnim(time, null);
        }

        /** Show a toast with custom ok, cancel button and icon.
         */
        public void showOkCancel(String text, String okText, String cancelText, Runnable okPressed, Runnable cancelPressed, SVGPath icon, Duration time) {
            buildToast(text, okText, cancelText, okPressed, cancelPressed, icon);
            playAnim(time, null);
        }
    }
}
