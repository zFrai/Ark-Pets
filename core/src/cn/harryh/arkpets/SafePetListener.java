/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets;

import cn.harryh.arkpets.utils.Logger;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;

import java.util.function.Consumer;


/** Wraps the {@link ArkPets} of one window so that an error in that pet closes only that pet.
 * <p>
 * [Single-process] All the pets now share one libGDX application, which runs every window in the same loop.
 * An exception thrown by any pet would leave that loop and end the process, closing every pet.
 * This wrapper catches the errors of its own pet (in its lifecycle methods and in its input handling),
 * logs them and closes only the window of that pet.
 * Native crashes (e.g. in the graphics driver) cannot be caught this way and still end the whole process.
 */
public class SafePetListener implements ApplicationListener {
    private final ArkPets pet;
    private final Consumer<Throwable> onCreated;
    private boolean failed = false;

    /** @param pet The pet to wrap.
     * @param onCreated Called once the pet has been created: with {@code null} on success, or with the error.
     *                  The host uses it to answer the launcher's request for this pet.
     */
    public SafePetListener(ArkPets pet, Consumer<Throwable> onCreated) {
        this.pet = pet;
        this.onCreated = onCreated;
    }

    @Override
    public void create() {
        try {
            pet.create();
            // The pet registers itself as the input processor of its window; wrap it so input errors are caught too.
            InputProcessor processor = Gdx.input.getInputProcessor();
            if (processor != null)
                Gdx.input.setInputProcessor(new SafeInputProcessor(processor));
        } catch (Throwable t) {
            fail(t);
            notifyCreated(t);
            return;
        }
        notifyCreated(null);
    }

    @Override
    public void resize(int width, int height) {
        if (failed) return;
        try {
            pet.resize(width, height);
        } catch (Throwable t) {
            fail(t);
        }
    }

    @Override
    public void render() {
        if (failed) return;
        try {
            pet.render();
        } catch (Throwable t) {
            fail(t);
        }
    }

    @Override
    public void pause() {
        if (failed) return;
        try {
            pet.pause();
        } catch (Throwable t) {
            fail(t);
        }
    }

    @Override
    public void resume() {
        if (failed) return;
        try {
            pet.resume();
        } catch (Throwable t) {
            fail(t);
        }
    }

    @Override
    public void dispose() {
        try {
            pet.dispose();
        } catch (Throwable t) {
            Logger.warn("App", "Failed to dispose the pet: " + t);
        }
    }

    private void fail(Throwable t) {
        failed = true;
        try {
            pet.closeAfterFailure(t);
        } catch (Throwable t2) {
            Logger.error("App", "Failed to close the crashed pet, details see below.", t2);
        }
    }

    private void notifyCreated(Throwable result) {
        if (onCreated == null)
            return;
        try {
            onCreated.accept(result);
        } catch (Throwable t) {
            Logger.warn("App", "Failed to report the creation of the pet: " + t);
        }
    }


    /** Forwards the input events to the pet, closing the pet if one of them throws. */
    private class SafeInputProcessor implements InputProcessor {
        private final InputProcessor inner;

        SafeInputProcessor(InputProcessor inner) {
            this.inner = inner;
        }

        private boolean guard(java.util.function.BooleanSupplier event) {
            if (failed) return false;
            try {
                return event.getAsBoolean();
            } catch (Throwable t) {
                fail(t);
                return false;
            }
        }

        @Override
        public boolean keyDown(int keycode) {
            return guard(() -> inner.keyDown(keycode));
        }

        @Override
        public boolean keyUp(int keycode) {
            return guard(() -> inner.keyUp(keycode));
        }

        @Override
        public boolean keyTyped(char character) {
            return guard(() -> inner.keyTyped(character));
        }

        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            return guard(() -> inner.touchDown(screenX, screenY, pointer, button));
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            return guard(() -> inner.touchUp(screenX, screenY, pointer, button));
        }

        @Override
        public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
            return guard(() -> inner.touchCancelled(screenX, screenY, pointer, button));
        }

        @Override
        public boolean touchDragged(int screenX, int screenY, int pointer) {
            return guard(() -> inner.touchDragged(screenX, screenY, pointer));
        }

        @Override
        public boolean mouseMoved(int screenX, int screenY) {
            return guard(() -> inner.mouseMoved(screenX, screenY));
        }

        @Override
        public boolean scrolled(float amountX, float amountY) {
            return guard(() -> inner.scrolled(amountX, amountY));
        }
    }
}
