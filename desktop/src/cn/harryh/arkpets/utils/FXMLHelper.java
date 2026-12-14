/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.utils;

import cn.harryh.arkpets.controllers.Controller;
import cn.harryh.arkpets.i18n.I18n;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.layout.Pane;
import javafx.scene.text.Text;

import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.Objects;


/** The class provides some functions to load a JavaFX FXML.
 * @since ArkPets 3.0
 */
public class FXMLHelper {
    /** The text width that the icon offsets of {@code btn-with-icon} buttons are designed for,
     * i.e. two Simplified Chinese characters in a 12px font.
     */
    private static final double ICON_TEXT_DESIGN_WIDTH = 24;
    /** The additional gap between an icon and a translated text that is longer than the designed width. */
    private static final double ICON_TEXT_EXTRA_GAP = 6;

    private FXMLHelper() {
    }

    /** Loads an FXML document.
     * @param location The resource path to the FXML document.
     * @return A record containing the controller and the FXML object hierarchy.
     * @throws IOException If an I/O exception occurs during loading.
     */
    public static <T extends Application> LoadFXMLResult<T> loadFXML(URL location)
            throws IOException {
        FXMLLoader fxml = new FXMLLoader(location, I18n.getBundle());
        Node content = Objects.requireNonNull(fxml.load());
        applyLocaleStylesheet(content);
        Controller<T> controller = Objects.requireNonNull(fxml.getController());
        return new LoadFXMLResult<>(controller, content);
    }

    /** Loads an FXML document.
     * @param location The resource path to the FXML document.
     * @return A record containing the controller and the FXML object hierarchy.
     * @throws IOException If an I/O exception occurs during loading.
     */
    public static <T extends Application> LoadFXMLResult<T> loadFXML(String location)
            throws IOException {
        return loadFXML(FXMLHelper.class.getResource(location));
    }

    /** Appends the stylesheet of the current language, if there is one, to the given node.
     * The stylesheet is looked up at {@code /lang/<language>.css}. It lets a language adjust
     * the layout (e.g. widen some buttons) for its longer texts without affecting other languages.
     * @param content The root node of a loaded FXML document.
     */
    private static void applyLocaleStylesheet(Node content) {
        if (content instanceof Parent parent) {
            URL css = FXMLHelper.class.getResource("/lang/" + I18n.getLanguage() + ".css");
            if (css != null)
                parent.getStylesheets().add(css.toExternalForm());
        }
        if (!I18n.SOURCE.equals(I18n.getLanguage()))
            content.lookupAll(".btn-with-icon").forEach(node -> {
                if (node instanceof Labeled labeled)
                    keepIconBeforeText(labeled);
            });
    }

    /** Keeps the icon of a button right before its text.
     * The icons of the buttons styled as {@code btn-with-icon} are placed at a fixed offset from the center,
     * which is designed for the short Simplified Chinese texts. This method shifts the icon according to the
     * actual text width, so that it does not overlap a longer translated text.
     * @param labeled The button whose graphic is an icon pane.
     */
    private static void keepIconBeforeText(Labeled labeled) {
        if (!(labeled.getGraphic() instanceof Parent icon))
            return;
        List<Node> shapes = List.copyOf(icon.getChildrenUnmodifiable());
        double[] originalX = shapes.stream().mapToDouble(Node::getTranslateX).toArray();
        Runnable update = () -> {
            Text measurer = new Text(labeled.getText());
            measurer.setFont(labeled.getFont());
            double extra = measurer.getLayoutBounds().getWidth() - ICON_TEXT_DESIGN_WIDTH;
            double shift = extra > 0 ? -extra / 2 - ICON_TEXT_EXTRA_GAP : 0;
            for (int i = 0; i < shapes.size(); i++)
                shapes.get(i).setTranslateX(originalX[i] + shift);
        };
        labeled.textProperty().addListener((observable, oldValue, newValue) -> update.run());
        labeled.fontProperty().addListener((observable, oldValue, newValue) -> update.run());
        update.run();
    }


    /** Result record that containing the returned value of the {@link #loadFXML(URL)} method.
     * @param controller The controller instance of the loaded FXML.
     * @param content The object hierarchy from the loaded FXML.
     * @param <T> The type of the target JavaFX application.
     * @see Controller
     */
    public record LoadFXMLResult<T extends Application>(Controller<T> controller, Node content) {
        /** Invokes the {@link Controller#initializeWith(Application)} method of the controller.
         * @param app The bound JavaFX application.
         * @return The controller instance.
         */
        public Controller<T> initializeWith(T app) {
            controller.initializeWith(app);
            return controller;
        }

        /** Adds the object hierarchy to a node's children list.
         * @param parent The given parent node.
         */
        public void addToNode(Pane parent) {
            parent.getChildren().add(content);
        }
    }
}
