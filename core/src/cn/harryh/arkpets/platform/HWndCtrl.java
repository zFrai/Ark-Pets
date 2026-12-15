/** Copyright (c) 2022-2026, Harry Huang, Litwak913
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.platform;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Graphics;
import org.lwjgl.glfw.GLFW;

import java.util.regex.Matcher;
import java.util.regex.Pattern;


/** A snapshot of a window of the OS (its title and bounds at the time it was taken) and the operations on it.
 * The fields are not updated; use {@link #updated()} to take a new snapshot.
 */
public abstract class HWndCtrl {
    /** The title of the window. */
    public final String windowText;
    /** The top edge of the window, in screen pixels. */
    public final int posTop;
    /** The bottom edge of the window, in screen pixels. */
    public final int posBottom;
    /** The left edge of the window, in screen pixels. */
    public final int posLeft;
    /** The right edge of the window, in screen pixels. */
    public final int posRight;
    /** The width of the window, in pixels. */
    public final int windowWidth;
    /** The height of the window, in pixels. */
    public final int windowHeight;
    /** The GLFW handle of the window if it is a window of this app, otherwise 0. */
    protected long glfwHandle;

    /** Initializes a snapshot of a window.
     * @param windowText The title of the window.
     * @param windowRect The bounds of the window.
     */
    public HWndCtrl(String windowText, WindowRect windowRect) {
        this.windowText = windowText;
        posTop = windowRect.top;
        posBottom = windowRect.bottom;
        posLeft = windowRect.left;
        posRight = windowRect.right;
        windowWidth = posRight - posLeft;
        windowHeight = posBottom - posTop;
    }

    /** Returns true if the window is a foreground window now.
     */
    public abstract boolean isForeground();

    /** Returns true if the window is visible now.
     */
    public abstract boolean isVisible();

    /** Gets the center X position.
     * @return X.
     */
    public float getCenterX() {
        return posLeft + windowWidth / 2f;
    }

    /** Gets the center Y position.
     * @return Y.
     */
    public float getCenterY() {
        return posTop + windowHeight / 2f;
    }

    /** Requests to close the window.
     * @param timeout Timeout for waiting response (ms).
     * @return true=success, false=failure.
     */
    public abstract boolean close(int timeout);

    /** Gets a new HWndCtrl which contains the updated information of this window.
     * @return The up-to-dated HWndCtrl.
     */
    public abstract HWndCtrl updated();

    /** Sets the window as the foreground window.
     */
    public abstract void setForeground();

    /** Sets the window's position without activating the window.
     * @param insertAfter The window to precede the positioned window in the Z order.
     * @param x The new position of the left side of the window, in client coordinates.
     * @param y The new position of the top of the window, in client coordinates.
     * @param w The new width of the window, in pixels.
     * @param h The new height of the window, in pixels.
     */
    public abstract void setWindowPosition(HWndCtrl insertAfter, int x, int y, int w, int h);

    /** Sets the window's taskbar visibility.
     * @param enable Whether to let the window's entry visible on the taskbar.
     */
    public abstract void setTaskbar(boolean enable);

    /** Sets the window's topmost style.
     * @param enable Whether to enable the topmost style.
     */
    public abstract void setTopmost(boolean enable);

    /** Sets the window's ability to be passed through.
     * @param enable Whether the window can be passed through.
     */
    public void setTransparent(boolean enable) {
        if (glfwHandle == 0) return;
        GLFW.glfwSetWindowAttrib(glfwHandle, GLFW.GLFW_MOUSE_PASSTHROUGH, enable ? 1 : 0);
    }

    /** Sends a mouse event message to the window.
     * @param msg The window message value.
     * @param x The X-axis coordinate, related to the left border of the window.
     * @param y The Y-axis coordinate, related to the top border of the window.
     */
    public abstract void sendMouseEvent(MouseEvent msg, int x, int y);

    /** Attach a GLFW window handle to the window.
     * @param graphics The Lwjgl3Graphics instance.
     */
    public void attachGLFWWindow(Lwjgl3Graphics graphics) {
        this.glfwHandle = graphics.getWindow().getWindowHandle();
    }

    @Override
    public abstract boolean equals(Object o);

    @Override
    public abstract int hashCode();

    @Override
    public String toString() {
        return "‘" + windowText + "’ " + windowWidth + "*" + windowHeight;
    }


    /** Gives every pet window a unique title ("ArkPets", "ArkPets (2)", ...), so that pets can recognize each other's
     * windows and stack them in a stable order.
     */
    public static class NumberedTitleManager {
        private final String zeroNameFormat;
        private final String numberedNameFormat;
        private final Pattern zeroNamePattern;
        private final Pattern numberedNamePattern;

        /** @param coreName The base title, e.g. "ArkPets". */
        public NumberedTitleManager(String coreName) {
            zeroNameFormat = coreName;
            numberedNameFormat = coreName + " (%d)";
            zeroNamePattern = Pattern.compile("^" + coreName + "$");
            numberedNamePattern = Pattern.compile("^" + coreName + " \\(([0-9]+)\\)");
        }

        /** Gets the number of a pet window: 0 for the base title, n for "Title (n)", -1 for a window that is not a pet. */
        public int getNumber(HWndCtrl hWndCtrl) {
            if (hWndCtrl == null) return -1;
            return getNumber(hWndCtrl.windowText);
        }

        /** Gets the number of a pet window title: 0 for the base title, n for "Title (n)", -1 for another title. */
        public int getNumber(String windowText) {
            if (windowText.isEmpty()) return -1;
            if (zeroNamePattern.matcher(windowText).find()) return 0;
            try {
                Matcher matcher = numberedNamePattern.matcher(windowText);
                return matcher.find() ? Integer.parseInt(matcher.group(1)) : -1;
            } catch (NumberFormatException ignored) {
                return -1;
            }
        }

        /** Gets a title used by no window.
         * @throws IllegalStateException If every title up to 1024 is used.
         */
        public String getIdleTitle() {
            return getIdleTitle(java.util.Collections.emptySet());
        }

        /** Gets a title that is used by no window and is not in the given reserved set.
         * <p>
         * [Single-process] All the pets now live in one process, and a new pet window is only created on the
         * next frame of the render loop. Two pets requested in a row would therefore both see the same title
         * as idle, so the caller passes the titles it has already handed out but whose windows don't exist yet.
         * @param reserved The titles that are taken although their windows may not exist yet.
         */
        public String getIdleTitle(java.util.Collection<String> reserved) {
            String title = String.format(zeroNameFormat);
            if (!reserved.contains(title) && WindowSystem.findWindow(null, title) == null) {
                return title;
            } else {
                for (int cur = 2; cur <= 1024; cur++) {
                    title = String.format(numberedNameFormat, cur);
                    if (!reserved.contains(title) && WindowSystem.findWindow(null, title) == null)
                        return title;
                }
                throw new IllegalStateException("Failed to get idle title.");
            }
        }
    }

    /** The bounds of a window, in screen pixels. */
    public record WindowRect(int top, int bottom, int left, int right) {
        /** Initializes empty bounds. */
        public WindowRect() {
            this(0, 0, 0, 0);
        }

        public int width() { return right - left; }

        public int height() { return bottom - top; }
    }

    /** The mouse events that can be forwarded to another window. */
    public enum MouseEvent {
        EMPTY,
        MOUSEMOVE,
        LBUTTONDOWN,
        LBUTTONUP,
        RBUTTONDOWN,
        RBUTTONUP,
        MBUTTONDOWN,
        MBUTTONUP,
    }

    /** A position of the cursor, in screen pixels. */
    public record MousePoint(int x, int y) {
    }
}
