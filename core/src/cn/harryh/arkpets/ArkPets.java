/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets;

import cn.harryh.arkpets.animations.AnimClip;
import cn.harryh.arkpets.animations.AnimData;
import cn.harryh.arkpets.animations.GeneralBehavior;
import cn.harryh.arkpets.concurrent.SocketClient;
import cn.harryh.arkpets.platform.HWndCtrl;
import cn.harryh.arkpets.platform.WindowSystem;
import cn.harryh.arkpets.render.PixmapWrapper;
import cn.harryh.arkpets.telemetry.CorePerformanceSampler;
import cn.harryh.arkpets.telemetry.wal.WalSystemInfoCodec;
import cn.harryh.arkpets.telemetry.wal.WalWriter;
import cn.harryh.arkpets.transitions.TransitionVector2;
import cn.harryh.arkpets.tray.MemberTray;
import cn.harryh.arkpets.tray.MemberTrayImpl;
import cn.harryh.arkpets.utils.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Window;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.BufferUtils;

import java.io.IOException;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

import static cn.harryh.arkpets.Const.PathConfig.tempDirPath;
import static cn.harryh.arkpets.Const.changeDirectionXThreshold;
import static cn.harryh.arkpets.Const.coreTitleManager;


/** One pet: the libGDX listener of a pet window. It renders the character, runs its behavior and physics, moves its
 * window and handles the mouse. Several pets can run in one process, one window each (see {@link PetHost}).
 */
public class ArkPets extends InputApplicationAdaptor {
    /* RENDER PROCESS */
    public Plane plane;
    /** The character. */
    public ArkChar cha;
    /** The config, read once when the pet opens. */
    public ArkConfig config;
    /** The tray menu of the pet. */
    public MemberTrayImpl tray;
    /** The behavior that chooses the animations. */
    public GeneralBehavior behavior;
    public TransitionVector2 windowPosition; // Window Position Easing

    // [Single-process] Every pet now has its own window inside one shared libGDX application. This is the
    // window of this pet: tasks for this pet are posted to it, and closing it closes only this pet.
    private Lwjgl3Window window;
    // [Single-process] Set once this pet starts closing, so that no frame or input touches freed resources.
    private volatile boolean closing = false;
    // [Single-process] The GPU info is the same for every pet of the process, so it is only reported once.
    private static final AtomicBoolean systemInfoWritten = new AtomicBoolean(false);

    private HWndCtrl hWndMine;
    private List<? extends HWndCtrl> hWndList;
    private final Cached<HWndCtrl> hWndTopmostGetter;
    private final Cached<Boolean> hWndTransparentSetter;
    private final Cached<HWndCtrl.WindowRect> hWndPosSetter;
    private final CorePerformanceSampler performanceSampler;
    private static final double minWindowIndexAge = 0.2; // seconds
    private static final long monitorInfoMaxAgeNanos = 2_000_000_000L; // 2 s
    private long monitorInfoNanos = System.nanoTime() - monitorInfoMaxAgeNanos;

    private final String APP_TITLE;
    private int offsetY = 0;
    private boolean isAlwaysTransparent = false;
    private final Cached<Boolean> isFocused;

    // Cursor hit-test cache, so that the GPU is not read back on every frame
    private static final long hitTestMaxAgeNanos = 50_000_000L; // 50 ms
    private int lastHitTestX = Integer.MIN_VALUE;
    private int lastHitTestY = Integer.MIN_VALUE;
    private long lastHitTestNanos;
    private boolean lastHitTestResult;

    // Per-frame caches, to avoid parsing and allocating the same objects on every frame
    private String outlineColorString;
    private Color outlineColor;
    private int lastWindowTop = Integer.MIN_VALUE;
    private int lastWindowBottom = Integer.MIN_VALUE;
    private int lastWindowLeft = Integer.MIN_VALUE;
    private int lastWindowRight = Integer.MIN_VALUE;

    /** Initializes a pet. Nothing is loaded until libGDX calls {@link #create()}.
     * @param title The title of the window, which must be unique (see {@link HWndCtrl.NumberedTitleManager}).
     * @param appConfig The config.
     * @param performanceSampler The sampler of the render performance, or {@code null} to not sample.
     */
    public ArkPets(String title, ArkConfig appConfig, CorePerformanceSampler performanceSampler) {
        APP_TITLE = title;
        this.performanceSampler = performanceSampler;

        hWndTopmostGetter = new Cached<>();
        hWndTopmostGetter.setValueProducer(this::refreshWindowIndex);
        // Enumerating all the windows is costly, so do it at most ~5 times per second regardless of the FPS
        hWndTopmostGetter.setCacheAgeProducer(() -> Math.max(minWindowIndexAge, 8.0 / getReducedFPS()));

        isFocused = new Cached<>();
        isFocused.setValueProducer(() -> hWndMine.isForeground());
        isFocused.setCacheAgeProducer(() -> 4.0 / getReducedFPS());

        hWndTransparentSetter = new Cached<>();
        hWndPosSetter = new Cached<>();
        config = appConfig;
    }

    @Override
    public void create() {
        // When the APP was created
        // 1.App setup
        Logger.info("App", "Create with title \"" + APP_TITLE + "\"");
        // [Single-process] During create() libGDX points Gdx.graphics at the window being created, so this is ours.
        window = ((Lwjgl3Graphics) Gdx.graphics).getWindow();
        Gdx.input.setInputProcessor(this);
        Gdx.graphics.setForegroundFPS(config.display_fps);
        registerDebugger();

        // Report System info early
        if (systemInfoWritten.compareAndSet(false, true))
            writeSystemInfo();

        // 2.Character setup
        Logger.info("App", "Using model asset \"" + config.character_asset + "\"");
        cha = new ArkChar(config, config.display_scale);
        behavior = new GeneralBehavior(config, cha.animList);
        cha.adjustCanvas(behavior.defaultAnim().animClip().stage);
        cha.setAnimation(behavior.defaultAnim());
        cha.setAlpha(config.opacity_normal);
        Logger.info("Animation", "Available animation stages " + behavior.getStages());

        // 3.Plane setup
        plane = new Plane();
        plane.setGravity(config.physic_gravity_acc);
        plane.setResilience(0);
        plane.setFrict(config.physic_air_friction_acc, config.physic_static_friction_acc);
        plane.setObjSize(cha.camera.getWidth(), cha.camera.getHeight());
        plane.setSpeedLimit(config.physic_speed_limit_x, config.physic_speed_limit_y);
        Monitor primaryMonitor = refreshMonitorInfo();
        plane.changePosition(0,
                primaryMonitor.getWidth() * config.initial_position_x - cha.camera.getWidth() / 2f,
                -(primaryMonitor.getHeight() * config.initial_position_y + cha.camera.getHeight())
        );

        // 4.Window position setup
        windowPosition = new TransitionVector2(
                ArkConfig.getEasingFunctionFrom(config.transition_type),
                Math.max(0, config.transition_duration)
        );
        windowPosition.reset(plane.getX(), -(cha.camera.getHeight() + plane.getY()) + offsetY);
        windowPosition.setToEnd();

        // 5.Window style setup
        hWndMine = WindowSystem.findWindow(null, APP_TITLE);
        hWndMine.attachGLFWWindow((Lwjgl3Graphics) Gdx.graphics);
        if (config.window_style_topmost)
            hWndMine.setTopmost(true);
        if (config.window_style_toolwindow)
            hWndMine.setTaskbar(false);
        updateWindow();

        // 6.Tray icon setup
        MemberTray.initLaF();
        tray = new MemberTrayImpl(this, new SocketClient());

        Logger.info("App", "Render");
    }

    @Override
    public void render() {
        if (closing)
            return; // [Single-process] The resources may be freed already, while the window waits to be destroyed
        if (performanceSampler != null)
            performanceSampler.beginFrame();

        // 1.Render the next frame.
        cha.render();
        Gdx.graphics.setForegroundFPS((int) getReducedFPS());

        // 2.Select a new animation.
        AnimData newAnim;
        if (tray.keepAnim == null) {
            if (behavior.isAutoAnimExpired()) {
                newAnim = behavior.autoAnim(); // AI anim.
            } else {
                newAnim = null;
            }
        } else {
            newAnim = tray.keepAnim;
        }

        if (!isMouseDragging()) { // If no dragging:
            plane.updatePosition(Gdx.graphics.getDeltaTime());
            if (cha.getPlaying().mobility() != 0) {
                int mobility = cha.getPlaying().mobility();
                if (tray.keepAnim == null && willReachBorder(mobility)) {
                    // Turn around if auto-walk cause the collision from screen border.
                    newAnim = cha.getPlaying();
                    mobility = -mobility;
                    newAnim = new AnimData(newAnim.animClip(), null, newAnim.isLoop(), newAnim.isStrict(), mobility);
                    tray.keepAnim = tray.keepAnim == null ? null : newAnim;
                }
                walkWindow(config.behavior_walk_speed * (isCtrlPressed() ? 2 : 1) * mobility);
            }
        } else { // If dragging:
            newAnim = behavior.dragging();
        }
        if (plane.getDropping()) { // If dropping, do not change anim.
            newAnim = behavior.defaultAnim();
        } else if (plane.getDropped()) { // If dropped, play the dropped anim.
            newAnim = behavior.dropped();
        } else if (tray.keepAnim != null) { // If action-mode is enabled.
            if (isLeftPressed()) newAnim = behavior.walkAnim(-1);      // Left pressed
            else if (isRightPressed()) newAnim = behavior.walkAnim(1); // Right pressed
        }
        changeAnimation(newAnim); // Apply the new anim.

        // 3.Window properties.
        windowPosition.reset(plane.getX(), -(cha.camera.getHeight() + plane.getY()) + offsetY);
        windowPosition.addProgress(Gdx.graphics.getDeltaTime());
        updateWindow();

        // 4.Outline.
        boolean renderOutline = switch (ArkConfig.getRenderOutlineFrom(
                tray.keepAnim != null ? config.render_outline_emphasis : config.render_outline
        )) {
            case ALWAYS -> true;
            case PRESSING -> isMouseDown();
            case FOCUSED -> isFocused.getValue();
            case DRAGGING -> isMouseDragging();
            default -> false;
        };
        cha.setOutlineAlpha(renderOutline ? 1f : 0f);
        cha.setOutlineColor(getOutlineColor(
                tray.keepAnim != null ? config.render_outline_emphasis_color : config.render_outline_color
        ));

        if (performanceSampler != null) {
            performanceSampler.endFrame(
                    Gdx.graphics.getDeltaTime(),
                    cha.camera.getWidth(),
                    cha.camera.getHeight()
            );
        }
    }

    @Override
    public void resize(int x, int y) {
        Logger.debug("Window", "Resized to " + x + " * " + y);
    }

    @Override
    public void dispose() {
        Logger.info("App", "Dispose");
        // [Single-process] The process keeps running after this pet, so its tray menu and its connection to
        // the launcher must be cleaned up here. Before, the end of the process did it.
        closing = true;
        if (tray != null)
            tray.remove();
    }

    /* SINGLE-PROCESS LIFECYCLE */

    /** Runs a task on this pet's own window, at the start of its next frame.
     * <p>
     * [Single-process] Replaces {@code Gdx.app.postRunnable}. With several windows, an app-wide task may run while
     * the GL context of another pet is current, so a task that touches this pet's GPU resources must go through
     * its own window. An error in the task closes only this pet instead of the whole process.
     * @param task The task to run.
     */
    public void postRunnable(Runnable task) {
        if (window == null || closing)
            return;
        window.postRunnable(() -> {
            if (closing)
                return;
            try {
                task.run();
            } catch (Throwable t) {
                closeAfterFailure(t);
            }
        });
    }

    /** Closes this pet only, leaving the other pets of the process running.
     * <p>
     * [Single-process] Replaces {@code Gdx.app.exit()}, which would now close every pet. The resources are freed
     * from a task on this pet's window because that is when its GL context is current.
     */
    public void closePet() {
        if (window == null || closing)
            return;
        window.postRunnable(() -> {
            if (closing)
                return;
            closing = true;
            Logger.info("App", "Closing the pet \"" + APP_TITLE + "\"");
            releaseResources();
            window.closeWindow();
        });
    }

    /** Closes this pet after an unexpected error, without affecting the other pets.
     * Must be called from the render thread, with this pet's window being the current one.
     * <p>
     * [Single-process] Before, an error ended the pet's own process. Now it would end the process of every pet,
     * so the error is logged and only this pet is closed.
     * @param error The error that occurred.
     */
    public void closeAfterFailure(Throwable error) {
        Logger.error("App", "The pet \"" + APP_TITLE + "\" crashed and will be closed, details see below.", error);
        if (closing)
            return;
        closing = true;
        if (tray != null) {
            // Tell the launcher's tray that this pet is gone, as if the user had chosen "exit".
            tray.sendOperation(cn.harryh.arkpets.concurrent.SocketData.Operation.LOGOUT);
            tray.remove();
        }
        releaseResources();
        Lwjgl3Window target = window != null ? window : ((Lwjgl3Graphics) Gdx.graphics).getWindow();
        target.closeWindow();
    }

    /** Whether this pet is closing or closed. */
    public boolean isClosing() {
        return closing;
    }

    private void releaseResources() {
        try {
            if (cha != null)
                cha.dispose();
        } catch (Throwable t) {
            Logger.warn("App", "Failed to release the GPU resources of the pet: " + t);
        }
    }

    /* INTERFACES */
    public boolean canChangeStage() {
        return behavior != null && behavior.getStages().size() > 1;
    }

    /** Changes to the next stage of the model (e.g. another form), if it has more than one. */
    public void changeStage() {
        if (canChangeStage()) {
            behavior.nextStage();
            cha.adjustCanvas(behavior.getCurrentStage());
            plane.setObjSize(cha.camera.getWidth(), cha.camera.getHeight());
            Logger.info("Animation", "Changed to " + behavior.getCurrentStage());
            changeAnimation(behavior.defaultAnim());
        }
    }

    /** Enables or disables the transparent mode, where the pet is dimmed and the mouse passes through it. */
    public void setTransparentMode(boolean enable) {
        isAlwaysTransparent = enable;
        cha.setAlpha(enable ? config.opacity_dim : config.opacity_normal);
    }

    private void changeAnimation(AnimData animData) {
        if (cha.setAnimation(animData))
            offsetY = (int) (animData.animClip().type.offsetY * config.display_scale);
    }

    private void changeMobilitySign(int sign) {
        cha.position.reset(cha.position.end().x, cha.position.end().y, sign);
        if (cha.getPlaying() != null && cha.getPlaying().mobility() != 0) {
            AnimData anim = cha.getPlaying();
            cha.setAnimation(anim.derive(Math.abs(anim.mobility()) * sign));
        }
        AnimData keepAnim = tray.keepAnim;
        if (keepAnim != null && keepAnim.mobility() != 0) {
            tray.keepAnim = keepAnim.derive(Math.abs(keepAnim.mobility()) * sign);
        }
    }

    /* INPUT PROCESS */
    @Override
    protected void onMouseDown() {
        if (closing) return; // [Single-process] Ignore input while this pet is closing
        if (!isMouseAtSolidPixel()) {
            // Transfer mouse event
            RelativeWindowPosition rwp = getUnderlyingRWP();
            if (rwp != null)
                rwp.sendMouseEvent(switch (getMouseButton()) {
                    case Input.Buttons.LEFT -> HWndCtrl.MouseEvent.LBUTTONDOWN;
                    case Input.Buttons.RIGHT -> HWndCtrl.MouseEvent.RBUTTONDOWN;
                    case Input.Buttons.MIDDLE -> HWndCtrl.MouseEvent.MBUTTONDOWN;
                    default -> HWndCtrl.MouseEvent.EMPTY;
                });
        } else {
            if (getMouseButton() == Input.Buttons.LEFT) {
                // Left Click: Play the specified animation
                changeAnimation(behavior.clickStart());
                tray.hideDialog();
            } else if (getMouseButton() == Input.Buttons.RIGHT) {
                // Right Click: Toggle the menu
                tray.toggleDialog((int) (plane.getX() + getMouseX()), (int) (-plane.getY() - cha.camera.getHeight()));
            }
        }
    }

    @Override
    protected void onMouseDrag() {
        if (closing) return; // [Single-process] Ignore input while this pet is closing
        if (getMouseButton() != Input.Buttons.RIGHT) {
            // Update window position
            int x = (int) (windowPosition.now().x + getMouseDeltaX());
            int y = (int) (windowPosition.now().y + getMouseDeltaY());
            plane.changePosition(Gdx.graphics.getDeltaTime(), x, -(cha.camera.getHeight() + y));
            windowPosition.setToEnd();
            if (Math.abs(getLastDragDeltaX()) >= changeDirectionXThreshold && config.behavior_direction_switching >= 2)
                changeMobilitySign((int) Math.signum(getLastDragDeltaX()));
        }
    }

    @Override
    protected void onMouseUp() {
        if (closing) return; // [Single-process] Ignore input while this pet is closing
        if (isMouseDragging()) {
            if (Math.abs(getLastDragDeltaX()) >= changeDirectionXThreshold && config.behavior_direction_switching >= 1)
                changeMobilitySign((int) Math.signum(getLastDragDeltaX()));
        } else if (!isMouseAtSolidPixel()) {
            // Transfer mouse event
            RelativeWindowPosition rwp = getUnderlyingRWP();
            if (rwp != null)
                rwp.sendMouseEvent(switch (getMouseButton()) {
                    case Input.Buttons.LEFT -> HWndCtrl.MouseEvent.LBUTTONUP;
                    case Input.Buttons.RIGHT -> HWndCtrl.MouseEvent.RBUTTONUP;
                    case Input.Buttons.MIDDLE -> HWndCtrl.MouseEvent.MBUTTONUP;
                    default -> HWndCtrl.MouseEvent.EMPTY;
                });
        } else if (getMouseButton() == Input.Buttons.LEFT) {
            // Left Click: Play the specified animation
            changeAnimation(behavior.clickEnd());
            tray.hideDialog();
        }
    }

    @Override
    protected void onMouseMoved() {
        if (closing) return; // [Single-process] Ignore input while this pet is closing
        if (!isMouseAtSolidPixel()) {
            // Transfer mouse event
            RelativeWindowPosition rwp = getUnderlyingRWP();
            if (rwp != null)
                rwp.sendMouseEvent(HWndCtrl.MouseEvent.MOUSEMOVE);
        } else {
            if (Math.abs(getLastMoveDeltaX()) >= changeDirectionXThreshold && config.behavior_direction_switching >= 3)
                changeMobilitySign((int) Math.signum(getLastMoveDeltaX()));
        }
    }

    @Override
    protected void onKeyDown(int keycode) {
        if (closing) return; // [Single-process] Ignore input while this pet is closing
        if (tray.keepAnim != null) { // Switch animation in action mode
            AnimData data;
            if (isUpPressed()) {
                do {
                    data = behavior.prevAnim();
                } while (data != null && data.animClip().type == AnimClip.AnimType.MOVE); // Skip Move Animation
                if (data != null) {
                    tray.keepAnim = data;
                    Logger.debug("Animation", "Switch to previous " + data);
                }
            } else if (isDownPressed()) {
                do {
                    data = behavior.nextAnim();
                } while (data != null && data.animClip().type == AnimClip.AnimType.MOVE);
                if (data != null) {
                    tray.keepAnim = data;
                    Logger.debug("Animation", "Switch to next " + data);
                }
            }
        }
    }

    @Override
    protected void onKeyUp(int keycode) {
    }

    private boolean isMouseAtSolidPixel() {
        int pixel = cha.getPixel(getMouseX(), cha.camera.getHeight() - getMouseY() - 1);
        return (pixel & 0x000000FF) > 0;
    }

    /** Checks whether the system cursor is over a solid pixel of the pet.
     * Unlike {@link #isMouseAtSolidPixel()}, this works even if the window does not receive mouse events,
     * because it queries the global cursor position.
     * @return {@code true} if the cursor is over a solid pixel, or if a mouse button is being held on the window.
     */
    private boolean isCursorOverSolidPixel() {
        if (isMouseDragging() || Gdx.input.isTouched())
            return true; // Keep capturing the mouse until the current click or drag ends
        if (!WindowSystem.isMousePosAvailable())
            return true; // Keep the original behavior if the cursor cannot be tracked
        HWndCtrl.MousePoint cursor = WindowSystem.getMousePos();
        int relX = cursor.x() - (int) windowPosition.now().x;
        int relY = cursor.y() - (int) windowPosition.now().y;
        int width = cha.camera.getWidth();
        int height = cha.camera.getHeight();
        if (relX < 0 || relY < 0 || relX >= width || relY >= height)
            return false;
        // Reading a pixel back from the GPU stalls the pipeline, so reuse the last result
        // while the cursor stays at the same relative position and the result is still fresh
        long now = System.nanoTime();
        if (relX == lastHitTestX && relY == lastHitTestY && now - lastHitTestNanos < hitTestMaxAgeNanos)
            return lastHitTestResult;
        int pixel = cha.getPixel(relX, height - relY - 1);
        lastHitTestX = relX;
        lastHitTestY = relY;
        lastHitTestNanos = now;
        lastHitTestResult = (pixel & 0x000000FF) > 0;
        return lastHitTestResult;
    }

    /* WINDOW OPERATIONS */
    private void updateWindow() {
        if (hWndMine == null)
            return;
        // Transparent style
        // The transparent pixels of the window let the mouse pass through, so that the pet never blocks clicks
        // on the windows below it (e.g. the taskbar or a dock). Forwarding the clicks via window messages is not
        // reliable, since many modern apps ignore synthetic mouse messages.
        hWndTransparentSetter.setValue(isAlwaysTransparent || !isCursorOverSolidPixel());
        if (hWndTransparentSetter.isChanged()) {
            hWndMine.setTransparent(hWndTransparentSetter.getValue());
        }
        // Window position
        int rectTop = (int) windowPosition.now().y;
        int rectBottom = rectTop + cha.camera.getHeight();
        int rectLeft = (int) windowPosition.now().x;
        int rectRight = rectLeft + cha.camera.getWidth();
        HWndCtrl top = hWndTopmostGetter.getValue();
        if (rectTop != lastWindowTop || rectBottom != lastWindowBottom
                || rectLeft != lastWindowLeft || rectRight != lastWindowRight) {
            // Only allocate a new rect when the window actually moves or resizes
            lastWindowTop = rectTop;
            lastWindowBottom = rectBottom;
            lastWindowLeft = rectLeft;
            lastWindowRight = rectRight;
            hWndPosSetter.setValue(new HWndCtrl.WindowRect(rectTop, rectBottom, rectLeft, rectRight));
        }
        if (hWndPosSetter.isChanged()) {
            HWndCtrl.WindowRect rect = hWndPosSetter.getValue();
            hWndMine.setWindowPosition(top,
                    rect.left(), rect.top(), rect.width(), rect.height());
        }
    }

    private RelativeWindowPosition getUnderlyingRWP() {
        if (hWndList == null)
            return null;
        int absX = getMouseX() + (int) (windowPosition.now().x);
        int absY = getMouseY() + (int) (windowPosition.now().y);
        for (HWndCtrl hWndCtrl : hWndList) {
            if (coreTitleManager.getNumber(hWndCtrl) < 0)
                if (hWndCtrl.posLeft <= absX && hWndCtrl.posRight > absX)
                    if (hWndCtrl.posTop <= absY && hWndCtrl.posBottom > absY) {
                        int relX = absX - hWndCtrl.posLeft;
                        int relY = absY - hWndCtrl.posTop;
                        return new RelativeWindowPosition(hWndCtrl, relX, relY);
                    }
        }
        return null;
    }

    private HWndCtrl refreshWindowIndex() {
        // Monitors rarely change, so they don't need to be queried as often as the windows
        long now = System.nanoTime();
        if (now - monitorInfoNanos >= monitorInfoMaxAgeNanos) {
            refreshMonitorInfo();
            monitorInfoNanos = now;
        }
        hWndList = WindowSystem.getWindowList(true);
        HWndCtrl minWindow = null;
        // The vertical ranges (lowY, highY] already covered by an upper window, in z-order
        ArrayList<int[]> coveredRanges = new ArrayList<>();
        // The windows whose top edge is not covered by an upper window
        ArrayList<HWndCtrl> topEdgeWindows = new ArrayList<>();
        int myPos = (int) (windowPosition.now().x + cha.camera.getWidth() / 2f);
        int minNum = 2048;
        int myNum = coreTitleManager.getNumber(APP_TITLE);
        final float quantityProduct = 1;
        if (plane != null) {
            // Reset plane additions.
            plane.barriers.clear();
            plane.pointCharges.clear();
        }
        for (HWndCtrl hWndCtrl : hWndList) {
            int wndNum = coreTitleManager.getNumber(hWndCtrl);
            // Distinguish non-peer windows from peers.
            if (wndNum == -1) {
                boolean isBlackListWindow = false;
                for (Pattern pattern : Const.titleBlacklist) {
                    if (pattern.matcher(hWndCtrl.windowText).find()) {
                        isBlackListWindow = true;
                        break;
                    }
                }
                if (isBlackListWindow) continue;
                if (hWndCtrl.posLeft <= myPos && myPos <= hWndCtrl.posRight) {
                    // This window and the app are share the same vertical line.
                    if (-hWndCtrl.posBottom < plane.borderTop() && -hWndCtrl.posTop > plane.borderBottom()) {
                        // This window is "under" the app.
                        int highY = -hWndCtrl.posTop;
                        int lowY = -hWndCtrl.posBottom;
                        if (highY > lowY) {
                            // Record this window if its top edge is not covered by an upper window.
                            if (!isCovered(coveredRanges, highY))
                                topEdgeWindows.add(hWndCtrl);
                            // Mark the window's y-range in the vertical line.
                            coveredRanges.add(new int[]{lowY, highY});
                        }
                    }
                }
            } else {
                if (config.behavior_do_peer_repulsion && wndNum != myNum && plane != null) {
                    // This window is peer window, set as point charges.
                    plane.setPointCharge(-hWndCtrl.getCenterY(), hWndCtrl.getCenterX(), quantityProduct);
                }
                // Find the last peer window to handle the z-index.
                if (wndNum > myNum && wndNum < minNum) {
                    minNum = coreTitleManager.getNumber(hWndCtrl);
                    minWindow = hWndCtrl;
                }
            }
            // Window iteration end.
        }
        if (minWindow == null) {
            // Set as the top window if there is no peer.
            minWindow = WindowSystem.getTopmostWindow();
        }
        if (plane != null) {
            // Set barriers according to the vertical line, from top to bottom.
            int borderTop = (int) plane.borderTop();
            float borderBottom = plane.borderBottom();
            topEdgeWindows.sort((a, b) -> Integer.compare(a.posTop, b.posTop));
            for (HWndCtrl temp : topEdgeWindows) {
                int h = -temp.posTop;
                if (h <= borderTop && h > borderBottom)
                    plane.setBarrier(-temp.posTop, temp.posLeft, temp.windowWidth, false);
            }
        }
        return config.window_style_topmost ? minWindow : null; // Return the last peer window.
    }

    private static boolean isCovered(List<int[]> ranges, int y) {
        for (int[] range : ranges)
            if (range[0] < y && y <= range[1])
                return true;
        return false;
    }

    private Monitor refreshMonitorInfo() {
        List<Monitor> monitors = Monitor.getMonitors();
        if (monitors.isEmpty()) {
            Logger.error("App", "Failed to get monitors information since no monitor has been found");
            throw new RuntimeException("Failed to refresh monitors config.");
        }
        plane.world.clear();
        boolean flag = true;
        for (Monitor m : monitors) {
            if (!flag) break;
            flag = config.display_multi_monitors;
            float left = m.getVirtualX();
            float right = left + m.getWidth();
            float top = -m.getVirtualY();
            float bottom = top - m.getHeight() + config.display_margin_bottom;
            plane.world.add(new Plane.RectArea(left, right, top, bottom));
        }
        return monitors.get(0); // Return the primary monitor.
    }

    /* WINDOW WALKING RELATED */
    private void walkWindow(float speed) {
        float distance = speed * config.display_scale * Gdx.graphics.getDeltaTime();
        int bias = Math.abs(distance - (int) distance) >= Math.random() ? (int) Math.signum(distance) : 0;
        int intDistance = (int) distance + bias;
        plane.changePosition(Gdx.graphics.getDeltaTime(), plane.getX() + intDistance, plane.getY());
    }

    private boolean willReachBorder(float speed) {
        if (plane == null)
            return false;
        if (speed > 0)
            return plane.getX() >= plane.borderRight() - cha.camera.getWidth();
        if (speed < 0)
            return plane.getX() <= plane.borderLeft();
        return false;
    }


    /* UTILS */
    private Color getOutlineColor(String colorString) {
        // Parsing the color string involves a regex match and a new Color, so only redo it when the string changes
        if (outlineColor == null || !colorString.equals(outlineColorString)) {
            outlineColor = ArkConfig.getGdxColorFrom(colorString);
            outlineColorString = colorString;
        }
        return outlineColor;
    }

    private double getReducedFPS() {
        if (!config.eco_mode)
            return config.display_fps;
        double t = getLastActiveDeltaTime() / 60.0;
        double k = 1.0 + 0.5 * (Math.exp(-0.5 * t + 0.5) - 1.0);
        return Math.max(0.0, Math.min(1.0, k)) * config.display_fps;
    }

    private void registerDebugger() {
        Logger.debug("App", "OpenGL version is " + Gdx.gl.glGetString(GL20.GL_VERSION));
        Logger.debug("App", "OpenGL vendor is " + Gdx.gl.glGetString(GL20.GL_VENDOR));
        if (Const.isDebugEnabled) {
            registerKeyTyped('D', () -> {
                int heap = (int) Math.ceil((Gdx.app.getJavaHeap() >> 10) / 1024f);
                Logger.debug("Debugger", "FPS" + Gdx.graphics.getFramesPerSecond() + ", Heap" + heap + "MB");
            });
            registerKeyTyped('P', () -> Logger.debug("Debugger", "Showing plane info\n" + plane.getDebugMsg()));
            registerKeyTyped('S', () -> {
                FileHandle file = new FileHandle(tempDirPath).child("snapshot-" + System.currentTimeMillis() + ".png");
                PixmapWrapper pw = PixmapWrapper.fromCamera(cha.camera);
                pw.savePixmap(file, true);
                pw.dispose();
                Logger.debug("Debugger", "Saved snapshot to: " + file.path());
            });
            registerKeyTyped('W', () -> {
                StringBuilder builder = new StringBuilder("Showing window list\n");
                WindowSystem.getWindowList(true).forEach(hWndCtrl -> builder.append(hWndCtrl).append("\n"));
                Logger.debug("Debugger", builder.toString());
            });
            registerKeyTyped('M', () -> {
                Logger.debug("Debugger", "Matrix info");
                Logger.debug("Debugger", "Current state: " + behavior.getCurrentMatrixState());
                for (int[] m : behavior.getDebugMatrix()) {
                    Logger.debug("Debugger", Arrays.toString(m));
                }
            });
        }
    }

    private record RelativeWindowPosition(HWndCtrl hWndCtrl, int relX, int relY) {
        public void sendMouseEvent(HWndCtrl.MouseEvent msg) {
            if (msg == HWndCtrl.MouseEvent.EMPTY) return;
            //Logger.debug("Input", "Transfer mouse event " + msg + " to `" + hWndCtrl.windowText + "` @ " + relX + ", " + relY);
            hWndCtrl.updated().sendMouseEvent(msg, relX, relY);
        }
    }

    private void writeSystemInfo() {
        IntBuffer tmp = BufferUtils.newIntBuffer(1);
        Gdx.gl.glGetIntegerv(GL20.GL_MAX_TEXTURE_SIZE, tmp);
        int textureSize = tmp.get(0);
        tmp.put(0, 0);
        Gdx.gl.glGetIntegerv(GL20.GL_MAX_RENDERBUFFER_SIZE, tmp);
        int renderbufferSize = tmp.get(0);
        try (WalWriter writer = WalWriter.open(ProcessHandle.current().pid())) {
            writer.append(WalSystemInfoCodec.INSTANCE, new WalSystemInfoCodec.SystemInfo(
                    Gdx.gl.glGetString(GL20.GL_VENDOR),
                    Gdx.gl.glGetString(GL20.GL_VERSION),
                    Gdx.gl.glGetString(GL20.GL_RENDERER),
                    textureSize,
                    renderbufferSize
            ));
        } catch (IOException e) {
            Logger.warn("System", "Failed to write system info");
        }
    }
}
