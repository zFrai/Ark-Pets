/** Copyright (c) 2022-2026, Harry Huang, Half Nothing
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.tray;

import cn.harryh.arkpets.Const;
import cn.harryh.arkpets.concurrent.SocketData;
import cn.harryh.arkpets.i18n.I18n;

import javax.swing.*;
import java.awt.*;
import java.util.UUID;


/** The tray menu of one pet: the menu items and what they do.
 * A pet shows it either inside the launcher's tray icon ({@link MemberTrayProxy}) or with its own icon
 * ({@link MemberTrayImpl}) when the launcher is not running.
 */
public abstract class MemberTray {
    private static volatile boolean lafInitialized = false;

    /** The item that enters the manual mode. */
    protected JMenuItem optKeepAnimEn;
    /** The item that leaves the manual mode. */
    protected JMenuItem optKeepAnimDis;
    /** The item that enters the transparent mode. */
    protected JMenuItem optTransparentEn;
    /** The item that leaves the transparent mode. */
    protected JMenuItem optTransparentDis;
    /** The item that changes the stage of the model. */
    protected JMenuItem optChangeStage;
    /** The item that closes the pet. */
    protected JMenuItem optExit;
    /** The id of the pet, used by the launcher to route the menu actions. */
    protected final UUID uuid;
    /** The name of the pet shown in the menu. */
    protected final String name;

    /** Initializes the Swing Look-and-Feel and fonts on the EDT.
     * Callers must invoke this manually before creating any tray instances,
     * as it is no longer triggered by the class initialization.
     */
    public static void initLaF() {
        if (lafInitialized)
            return;
        Runnable init = () -> {
            if (lafInitialized)
                return;
            String laf = UIManager.getSystemLookAndFeelClassName();
            if (laf.contains("WindowsLookAndFeel")) {
                UIManager.put("MenuItem.margin", new Insets(0, -18, 0, 0));
                UIManager.put("Menu.margin", new Insets(0, -18, 0, 0));
            }
            try {
                UIManager.setLookAndFeel(laf);
            } catch (Exception ignored) {
            }
            Const.FontsConfig.REGULAR.loadFontToSwing();
            lafInitialized = true;
        };
        if (SwingUtilities.isEventDispatchThread()) {
            // This method may be invoked on the EDT, where invokeAndWait is not allowed.
            init.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(init);
            } catch (Exception ignored) {
            }
        }
    }

    /** Initializes a tray icon instance for a ArkPets.
     * @param name The name to be displayed in the menu, in the icon tooltip, etc.
     */
    public MemberTray(String name) {
        this.uuid = UUID.randomUUID();
        this.name = name;

        // Ui Components must be created on the EDT. Creating them synchronously guarantees
        // that the fields are non-null once the constructor returns.
        runOnEdtAndWait(() -> {
            optKeepAnimEn       = new JMenuItem(I18n.t("手动模式"));
            optKeepAnimDis      = new JMenuItem(I18n.t("退出手动"));
            optTransparentEn    = new JMenuItem(I18n.t("透明模式"));
            optTransparentDis   = new JMenuItem(I18n.t("取消透明"));
            optChangeStage      = new JMenuItem(I18n.t("切换形态"));
            optExit             = new JMenuItem(I18n.t("退出"));

            optKeepAnimEn.addActionListener(e -> onKeepAnimEn());
            optKeepAnimDis.addActionListener(e -> onKeepAnimDis());
            optTransparentEn.addActionListener(e -> onTransparentEn());
            optTransparentDis.addActionListener(e -> onTransparentDis());
            optChangeStage.addActionListener(e -> onChangeStage());
            optExit.addActionListener(e -> onExit());

            optKeepAnimEn.addActionListener(e -> sendOperation(SocketData.Operation.KEEP_ACTION));
            optKeepAnimDis.addActionListener(e -> sendOperation(SocketData.Operation.NO_KEEP_ACTION));
            optTransparentEn.addActionListener(e -> sendOperation(SocketData.Operation.TRANSPARENT_MODE));
            optTransparentDis.addActionListener(e -> sendOperation(SocketData.Operation.NO_TRANSPARENT_MODE));
            optChangeStage.addActionListener(e -> sendOperation(SocketData.Operation.CHANGE_STAGE));
            optExit.addActionListener(e -> sendOperation(SocketData.Operation.LOGOUT));

            optKeepAnimEn.setIcon(null);
            optKeepAnimDis.setIcon(null);
            optTransparentEn.setIcon(null);
            optTransparentDis.setIcon(null);
            optChangeStage.setIcon(null);
            optExit.setIcon(null);
        });
    }

    /** Runs the given action on the Event Dispatch Thread (EDT).
     * @param action The action to run.
     */
    protected static void runOnEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread())
            action.run();
        else
            SwingUtilities.invokeLater(action);
    }

    /** Runs the given action on the Event Dispatch Thread (EDT) and waits for it to finish.
     * @param action The action to run.
     */
    protected static void runOnEdtAndWait(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(action);
            } catch (Exception ignored) {
            }
        }
    }

    /** Called when the exit item is chosen. */
    abstract public void onExit();

    /** Called when the change stage item is chosen. */
    abstract public void onChangeStage();

    /** Called when the transparent mode is left. */
    abstract public void onTransparentDis();

    /** Called when the transparent mode is entered. */
    abstract public void onTransparentEn();

    /** Called when the manual mode is left. */
    abstract public void onKeepAnimDis();

    /** Called when the manual mode is entered. */
    abstract public void onKeepAnimEn();

    /** Removes the menu (and the icon, if any) of the pet. */
    abstract public void remove();

    /** Sends a menu action to the other side of the tray channel.
     * @param operation The action.
     */
    abstract public void sendOperation(SocketData.Operation operation);
}
