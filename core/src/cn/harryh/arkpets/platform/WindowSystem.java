/** Copyright (c) 2022-2026, Harry Huang, Litwak913
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.platform;

import cn.harryh.arkpets.utils.Logger;
import com.sun.jna.Platform;

import java.util.ArrayList;
import java.util.List;


/** The window systems ArkPets can control, and the static entry points to control the current one.
 * Only {@link #USER32} (Windows) is implemented; on the other systems these methods do nothing.
 * {@link #init()} must be called before any other method.
 */
public enum WindowSystem {
    AUTO,
    USER32,
    X11,
    MUTTER,
    KWIN,
    QUARTZ,
    NULL;

    private static WindowSystem PLATFORM = null;

    // [Single-process] Every pet of the process enumerates all the windows a few times per second. With several
    // pets in one process, they now share one enumeration made at most every windowListMaxAgeNanos.
    private static final long windowListMaxAgeNanos = 100_000_000L; // 100 ms
    private static List<? extends HWndCtrl> cachedVisibleWindowList = null;
    private static long cachedVisibleWindowListNanos;

    /** Detects the window system of the current OS.
     * @return The window system, or {@link #NULL} if it is not recognized.
     */
    public static WindowSystem detectWindowSystem() {
        if (Platform.isWindows()) {
            return WindowSystem.USER32;
        } else if (Platform.isMac()) {
            return WindowSystem.QUARTZ;
        } else if (Platform.isLinux()) {
            // The variables may be unset, so the constants are compared first to avoid a NullPointerException
            String desktop = System.getenv("XDG_CURRENT_DESKTOP");
            String type = System.getenv("XDG_SESSION_TYPE");
            if ("GNOME".equals(desktop)) {
                return WindowSystem.MUTTER;
            } else if ("KDE".equals(desktop)) {
                return WindowSystem.KWIN;
            } else if ("x11".equals(type)) {
                return WindowSystem.X11;
            }
        }
        return WindowSystem.NULL;
    }

    /** Initializes the platform window system.
     */
    public static void init() {
        PLATFORM = detectWindowSystem();
        Logger.info("System", "Using " + PLATFORM.toString() + " Window System");
    }

    /** Finds a window.
     * @param className The window's class name.
     * @param windowText The window's title.
     * @return The HWndCtrl, which may be null indicates not found.
     */
    public static HWndCtrl findWindow(String className, String windowText) {
        switch (PLATFORM) {
            case USER32 -> {
                return User32HWndCtrl.find(className, windowText);
            }
            default -> {
                return new NullHWndCtrl();
            }
        }
    }

    /** Gets the list of current windows.
     * @param onlyVisible Whether exclude the invisible window.
     * @return A list of HWndCtrls, in z-order (topmost first). It must not be modified, since it may be shared.
     */
    public static List<? extends HWndCtrl> getWindowList(boolean onlyVisible) {
        switch (PLATFORM) {
            case USER32 -> {
                if (!onlyVisible)
                    return User32HWndCtrl.getWindowList(false);
                synchronized (WindowSystem.class) {
                    long now = System.nanoTime();
                    if (cachedVisibleWindowList == null || now - cachedVisibleWindowListNanos >= windowListMaxAgeNanos) {
                        cachedVisibleWindowList = java.util.Collections.unmodifiableList(User32HWndCtrl.getWindowList(true));
                        cachedVisibleWindowListNanos = now;
                    }
                    return cachedVisibleWindowList;
                }
            }
            default -> {
                return new ArrayList<>();
            }
        }
    }

    /** Gets the topmost window.
     * @return The topmost window's HWndCtrl.
     */
    public static HWndCtrl getTopmostWindow() {
        switch (PLATFORM) {
            case USER32 -> {
                return User32HWndCtrl.getTopmostWindow();
            }
            default -> {
                return new NullHWndCtrl();
            }
        }
    }

    /** Checks whether the current window system supports {@link #getMousePos()}.
     * @return {@code true} if the global mouse position is available.
     */
    public static boolean isMousePosAvailable() {
        return PLATFORM == USER32;
    }

    /** Gets the mouse position.
     * @return The MousePoint record.
     */
    public static HWndCtrl.MousePoint getMousePos() {
        switch (PLATFORM) {
            case USER32 -> {
                return User32HWndCtrl.getMousePos();
            }
            default -> {
                return new HWndCtrl.MousePoint(0, 0);
            }
        }
    }

    /** Frees all the resources.
     */
    public static void free() {
        // TODO
    }
}
