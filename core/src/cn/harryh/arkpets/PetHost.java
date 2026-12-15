/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets;

import cn.harryh.arkpets.concurrent.PetHostChannel;
import cn.harryh.arkpets.telemetry.CorePerformanceSampler;
import cn.harryh.arkpets.utils.Logger;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowConfiguration;
import com.badlogic.gdx.graphics.Color;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static cn.harryh.arkpets.Const.*;


/** Runs every pet of the process, one window per pet, inside a single libGDX application.
 * <p>
 * [Single-process] Before, every pet was a separate Java process with its own libGDX application and one window.
 * Now the first launch starts this process with one pet, and each further launch asks it (through
 * {@link PetHostChannel}) to open one more window. This saves one JVM, one copy of the libraries and one set of
 * threads per extra pet. Every window is drawn by the same render loop, on the same thread.
 * <p>
 * The process ends when its last pet closes, or when the launcher closes it.
 */
public final class PetHost {
    private final CorePerformanceSampler performanceSampler;
    // Titles handed out to pets whose windows don't exist yet, see NumberedTitleManager#getIdleTitle(Collection)
    private final Set<String> reservedTitles = Collections.synchronizedSet(new HashSet<>());
    // Launch requests waiting for their pet to be created; failed if the render loop stops first
    private final Set<CompletableFuture<Void>> pendingRequests = ConcurrentHashMap.newKeySet();
    private final PetHostChannel.Server server;
    private volatile Lwjgl3Application app;
    private volatile boolean stopped = false;
    private volatile Throwable firstPetError;
    private volatile int createdPets = 0;

    /** @param performanceSampler The sampler of the first pet, or {@code null} to not sample. */
    public PetHost(CorePerformanceSampler performanceSampler) {
        this.performanceSampler = performanceSampler;
        this.server = new PetHostChannel.Server(this::requestPet);
    }

    /** Creates the listener of the first pet, which is given to the {@link Lwjgl3Application} constructor.
     * Once this pet is created, the host starts accepting requests for more pets.
     * @param config The config of the first pet.
     * @param title The window title of the first pet.
     * @param windowConfig The application configuration, whose window settings are filled for the first pet.
     * @return The listener of the first window.
     */
    public SafePetListener createFirstPet(ArkConfig config, String title, Lwjgl3WindowConfiguration windowConfig) {
        // Only the first pet feeds the performance sampler: it measures one frame loop, and every window shares it.
        ArkPets pet = new ArkPets(title, config, performanceSampler);
        configureWindow(windowConfig, title, pet);
        return new SafePetListener(pet, error -> {
            if (error != null) {
                firstPetError = error;
                return;
            }
            createdPets++;
            // Gdx.app is the application that is running this very callback.
            app = (Lwjgl3Application) Gdx.app;
            server.start();
        });
    }

    /** Builds the window settings of a pet. They are the same settings that a single-pet process used.
     * @param title The window title.
     * @param pet The pet, so that a close request from the OS (e.g. Alt+F4) closes it the proper way.
     * @param target The configuration to fill.
     */
    public static void configureWindow(Lwjgl3WindowConfiguration target, String title, ArkPets pet) {
        target.setDecorated(false);
        target.setResizable(false);
        target.setWindowedMode(coreWidthDefault, coreHeightDefault);
        target.setWindowPosition(0, 0);
        target.setTitle(title);
        target.setInitialVisible(true);
        target.setInitialBackgroundColor(Color.CLEAR);
        target.setWindowListener(new Lwjgl3WindowAdapter() {
            @Override
            public boolean closeRequested() {
                // Free the pet's resources on its own window first; the pet then closes the window itself.
                if (pet != null)
                    pet.closePet();
                return pet == null;
            }
        });
    }

    /** Called by the channel thread when the launcher asks for one more pet. */
    private CompletableFuture<Void> requestPet(File configFile) {
        CompletableFuture<Void> result = new CompletableFuture<>();
        Lwjgl3Application application = app;
        if (stopped || application == null) {
            result.completeExceptionally(new IllegalStateException("The pet process is shutting down"));
            return result;
        }
        pendingRequests.add(result);
        result.whenComplete((v, e) -> pendingRequests.remove(result));
        // Windows may only be created on the render thread, so the work is posted to the render loop.
        application.postRunnable(() -> {
            try {
                openPet(application, configFile, result);
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        return result;
    }

    /** Opens a new pet window. Runs on the render thread. */
    private void openPet(Lwjgl3Application application, File configFile, CompletableFuture<Void> result) {
        // Each pet reads the config when it opens, like a new process did before, and keeps it for its whole life.
        ArkConfig config = configFile == null ? ArkConfig.getConfig() : ArkConfig.getConfig(configFile);
        if (config == null)
            throw new IllegalStateException("Failed to read the config file");
        String title = coreTitleManager.getIdleTitle(reservedTitles);
        reservedTitles.add(title);
        Logger.info("PetHost", "Opening a new pet \"" + title + "\" with model " + config.character_asset);

        ArkPets pet = new ArkPets(title, config, null);
        SafePetListener listener = new SafePetListener(pet, error -> {
            // The window exists now (or never will), so its title is no longer just reserved.
            reservedTitles.remove(title);
            if (error == null) {
                createdPets++;
                result.complete(null);
            } else {
                result.completeExceptionally(error);
            }
        });
        Lwjgl3WindowConfiguration windowConfig = new Lwjgl3WindowConfiguration();
        configureWindow(windowConfig, title, pet);
        // The new window shares the GL context of the first one, so textures and shaders are shared between pets.
        application.newWindow(listener, windowConfig);
    }

    /** Called once the render loop has ended, i.e. when every pet has closed. */
    public void stop() {
        stopped = true;
        server.stop();
        IllegalStateException error = new IllegalStateException("The pet process is shutting down");
        pendingRequests.forEach(request -> request.completeExceptionally(error));
    }

    /** The error of the first pet, if it failed and no other pet was ever opened; the process then reports it. */
    public Throwable getStartupError() {
        return createdPets == 0 ? firstPetError : null;
    }
}
