/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.utils;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputProcessor;

import java.util.HashMap;


/** A libGDX application that also tracks the mouse and keyboard state of its window.
 * <p>
 * Subclasses receive simplified callbacks ({@link #onMouseDown()}, {@link #onMouseDrag()}, ...) and can query the
 * current input state with the getters, instead of implementing the raw {@link InputProcessor} methods.
 * The raw methods are marked as deprecated so that subclasses do not override them by mistake.
 */
abstract public class InputApplicationAdaptor extends ApplicationAdapter implements InputProcessor {
    // Mouse
    private int mouseX = 0;
    private int mouseY = 0;
    private int mouseDeltaX = 0;
    private int mouseDeltaY = 0;
    private int mouseButton = 0;
    private int lastDragDeltaX = 0;
    private int lastDragDeltaY = 0;
    private int lastMoveDeltaX = 0;
    private int lastMoveDeltaY = 0;
    private boolean isMouseDragging = false;
    private boolean isMouseDown = false;

    // Keyboard
    // Each modifier keeps one bit per side (0b10 = left key held, 0b01 = right key held),
    // so releasing one side does not clear the state while the other side is still held.
    private byte isAltPressed = 0b00;
    private byte isCtrlPressed = 0b00;
    private byte isShiftPressed = 0b00;
    private boolean isLeftPressed = false;
    private boolean isRightPressed = false;
    private boolean isUpPressed = false;
    private boolean isDownPressed = false;

    private final HashMap<Character, Runnable> keyHandlerMap = new HashMap<>();

    private long lastActiveNanoTime = System.nanoTime();

    /** Called when a mouse button is pressed on the window. See {@link #getMouseButton()}. */
    abstract protected void onMouseDown();

    /** Called when the mouse moves while a button is held. See {@link #getMouseDeltaX()}. */
    abstract protected void onMouseDrag();

    /** Called when a mouse button is released. Called before the dragging state is cleared. */
    abstract protected void onMouseUp();

    /** Called when the mouse moves over the window with no button held. */
    abstract protected void onMouseMoved();

    /** Called when a key is pressed, after the key state has been updated.
     * @param keycode The libGDX key code, see {@link Keys}.
     */
    abstract protected void onKeyDown(int keycode);

    /** Called when a key is released, after the key state has been updated.
     * @param keycode The libGDX key code, see {@link Keys}.
     */
    abstract protected void onKeyUp(int keycode);

    @Override
    abstract public void create();

    @Override
    abstract public void render();

    @Override
    abstract public void resize(int w, int h);

    @Override
    abstract public void dispose();

    /** Gets the X coordinate of the mouse, relative to the window (left is 0). */
    public final int getMouseX() {
        return mouseX;
    }

    /** Gets the Y coordinate of the mouse, relative to the window (top is 0). */
    public final int getMouseY() {
        return mouseY;
    }

    /** Gets the horizontal distance between the press point and the current point of the current drag. */
    public final int getMouseDeltaX() {
        return mouseDeltaX;
    }

    /** Gets the vertical distance between the press point and the current point of the current drag. */
    public final int getMouseDeltaY() {
        return mouseDeltaY;
    }

    /** Gets the last pressed or released mouse button, see {@link com.badlogic.gdx.Input.Buttons}. */
    public final int getMouseButton() {
        return mouseButton;
    }

    /** Gets the horizontal distance dragged since the drag last changed direction. */
    public final int getLastDragDeltaX() {
        return lastDragDeltaX;
    }

    /** Gets the vertical distance dragged since the drag last changed direction. */
    public final int getLastDragDeltaY() {
        return lastDragDeltaY;
    }

    /** Gets the horizontal distance moved (without button) since the move last changed direction. */
    public final int getLastMoveDeltaX() {
        return lastMoveDeltaX;
    }

    /** Gets the vertical distance moved (without button) since the move last changed direction. */
    public final int getLastMoveDeltaY() {
        return lastMoveDeltaY;
    }

    /** Gets the time in seconds since the last click, drag or key event. Used by the eco mode. */
    public final double getLastActiveDeltaTime() {
        return (System.nanoTime() - lastActiveNanoTime) / 1_000_000_000.0;
    }

    /** Whether the mouse is being dragged with a button held. */
    public final boolean isMouseDragging() {
        return isMouseDragging;
    }

    /** Whether a mouse button is held on the window. */
    public final boolean isMouseDown() {
        return isMouseDown;
    }

    /** Registers an action to run when a character is typed on the window (case-insensitive).
     * @param character The character, e.g. {@code 'D'}.
     * @param handler The action to run.
     */
    public final void registerKeyTyped(char character, Runnable handler) {
        keyHandlerMap.put(Character.toLowerCase(character), handler);
    }

    /** Whether either Alt key is held. */
    public final boolean isAltPressed() {
        return isAltPressed != 0b00;
    }

    /** Whether either Ctrl key is held. */
    public final boolean isCtrlPressed() {
        return isCtrlPressed != 0b00;
    }

    /** Whether either Shift key is held. */
    public final boolean isShiftPressed() {
        return isShiftPressed != 0b00;
    }

    /** Whether the left arrow key is held. */
    public final boolean isLeftPressed() {
        return isLeftPressed;
    }

    /** Whether the right arrow key is held. */
    public final boolean isRightPressed() {
        return isRightPressed;
    }

    /** Whether the up arrow key is held. */
    public final boolean isUpPressed() {
        return isUpPressed;
    }

    /** Whether the down arrow key is held. */
    public final boolean isDownPressed() {
        return isDownPressed;
    }

    @Deprecated
    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        lastActiveNanoTime = System.nanoTime();
        if (pointer <= 0) {
            Logger.debug("Input", "Click+ Btn " + button + " @ " + screenX + ", " + screenY);
            mouseX = screenX;
            mouseY = screenY;
            mouseDeltaX = 0;
            mouseDeltaY = 0;
            lastDragDeltaX = 0;
            lastDragDeltaY = 0;
            lastMoveDeltaX = 0;
            lastMoveDeltaY = 0;
            mouseButton = button;
            isMouseDown = true;
            onMouseDown();
        }
        return true;
    }

    @Deprecated
    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        lastActiveNanoTime = System.nanoTime();
        if (pointer <= 0) {
            Logger.debug("Input", "Click- Btn " + button + " @ " + screenX + ", " + screenY);
            mouseX = screenX;
            mouseY = screenY;
            mouseDeltaX = 0;
            mouseDeltaY = 0;
            mouseButton = button;
            isMouseDown = false;
            onMouseUp();
        }
        isMouseDragging = false;
        return false;
    }

    @Deprecated
    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        lastActiveNanoTime = System.nanoTime();
        if (pointer <= 0) {
            mouseDeltaX = screenX - mouseX;
            mouseDeltaY = screenY - mouseY;
            lastDragDeltaX = mouseDeltaX * lastDragDeltaX <= 0 ? mouseDeltaX : lastDragDeltaX + mouseDeltaX;
            lastDragDeltaY = mouseDeltaY * lastDragDeltaY <= 0 ? mouseDeltaY : lastDragDeltaY + mouseDeltaY;
            isMouseDragging = true;
            onMouseDrag();
        }
        return false;
    }

    @Deprecated
    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        return touchUp(screenX, screenY, pointer, button);
    }

    @Deprecated
    @Override
    public boolean mouseMoved(int screenX, int screenY) {
        int dx = screenX - mouseX;
        int dy = screenY - mouseY;
        mouseX = screenX;
        mouseY = screenY;
        lastMoveDeltaX = dx * lastMoveDeltaX <= 0 ? dx : lastMoveDeltaX + dx;
        lastMoveDeltaY = dy * lastMoveDeltaY <= 0 ? dy : lastMoveDeltaY + dy;
        onMouseMoved();
        return true;
    }

    @Deprecated
    @Override
    public boolean scrolled(float a, float b) {
        return false;
    }

    @Deprecated
    @Override
    public boolean keyDown(int keycode) {
        lastActiveNanoTime = System.nanoTime();
        switch (keycode) {
            case Keys.ALT_LEFT -> isAltPressed |= 0b10;
            case Keys.ALT_RIGHT -> isAltPressed |= 0b01;
            case Keys.CONTROL_LEFT -> isCtrlPressed |= 0b10;
            case Keys.CONTROL_RIGHT -> isCtrlPressed |= 0b01;
            case Keys.SHIFT_LEFT -> isShiftPressed |= 0b10;
            case Keys.SHIFT_RIGHT -> isShiftPressed |= 0b01;
            case Keys.LEFT -> isLeftPressed = true;
            case Keys.RIGHT -> isRightPressed = true;
            case Keys.UP -> isUpPressed = true;
            case Keys.DOWN -> isDownPressed = true;
        }
        onKeyDown(keycode);
        return true;
    }

    @Deprecated
    @Override
    public boolean keyUp(int keycode) {
        lastActiveNanoTime = System.nanoTime();
        switch (keycode) {
            case Keys.ALT_LEFT -> isAltPressed &= 0b01;
            case Keys.ALT_RIGHT -> isAltPressed &= 0b10;
            case Keys.CONTROL_LEFT -> isCtrlPressed &= 0b01;
            case Keys.CONTROL_RIGHT -> isCtrlPressed &= 0b10;
            case Keys.SHIFT_LEFT -> isShiftPressed &= 0b01;
            case Keys.SHIFT_RIGHT -> isShiftPressed &= 0b10;
            case Keys.LEFT -> isLeftPressed = false;
            case Keys.RIGHT -> isRightPressed = false;
            case Keys.UP -> isUpPressed = false;
            case Keys.DOWN -> isDownPressed = false;
        }
        onKeyUp(keycode);
        return true;
    }

    @Deprecated
    @Override
    public boolean keyTyped(char character) {
        lastActiveNanoTime = System.nanoTime();
        Runnable handler = keyHandlerMap.get(Character.toLowerCase(character));
        if (handler != null)
            handler.run();
        return true;
    }
}
