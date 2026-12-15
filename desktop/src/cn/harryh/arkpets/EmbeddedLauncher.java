/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets;

import cn.harryh.arkpets.i18n.I18n;
import cn.harryh.arkpets.platform.WindowSystem;
import cn.harryh.arkpets.telemetry.CorePerformanceSampler;
import cn.harryh.arkpets.telemetry.HeartbeatSession;
import cn.harryh.arkpets.telemetry.wal.WalConfigCodec;
import cn.harryh.arkpets.telemetry.wal.WalCoreHeartbeatCodec;
import cn.harryh.arkpets.telemetry.wal.WalWriter;
import cn.harryh.arkpets.utils.ArgPending;
import cn.harryh.arkpets.utils.Logger;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.system.Configuration;
import org.lwjgl.system.MemoryUtil;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.Map;
import java.util.Objects;

import static cn.harryh.arkpets.Const.*;


/** The bootstrap for ArkPets the libGDX app.
 * @see ArkPets
 */
public class EmbeddedLauncher {
    /** The config file given with {@code --config}, or {@code null} for the default one. */
    public static File customConfig;

    // Please note that on macOS your application needs to be started with the -XstartOnFirstThread JVM argument

    /** Starts the pet process, with its first pet.
     * @param args The command line arguments, e.g. {@code --config <file>}.
     */
    public static void main(String[] args) {
        // Disable assistive technologies
        System.setProperty("javax.accessibility.assistive_technologies", "");
        ArgPending.argCache = args;
        // Config
        new ArgPending("--config", args) {
            protected void process(String command, String addition) {
                customConfig = new File(addition);
            }
        };
        ArkConfig appConfig = Objects.requireNonNull(customConfig == null ? ArkConfig.getConfig() : ArkConfig.getConfig(customConfig));
        // Logger
        Logger.initialize(LogConfig.logCorePath, LogConfig.logCoreMaxKeep);
        try {
            Logger.setLevel(appConfig.logging_level);
        } catch (Exception ignored) {
        }
        // Language
        I18n.setLanguage(appConfig.launcher_language);
        new ArgPending(LogConfig.errorArg, args) {
            protected void process(String command, String addition) {
                Logger.setLevel(Logger.ERROR);
            }
        };
        new ArgPending(LogConfig.warnArg, args) {
            protected void process(String command, String addition) {
                Logger.setLevel(Logger.WARN);
            }
        };
        new ArgPending(LogConfig.infoArg, args) {
            protected void process(String command, String addition) {
                Logger.setLevel(Logger.INFO);
            }
        };
        new ArgPending(LogConfig.debugArg, args) {
            protected void process(String command, String addition) {
                Logger.setLevel(Logger.DEBUG);
                Logger.info("System", "Enable the debug feature");
                isDebugEnabled = true;
            }
        };
        new ArgPending("--load-lib", args) {
            @Override
            protected void process(String command, String addition) {
                Logger.info("System", "Loading the specified library \"" + addition + "\"");
                try {
                    System.load(addition);
                } catch (UnsatisfiedLinkError e) {
                    Logger.error("System", "Failed to load the specified library, details see below.", e);
                }
            }
        };
        Logger.info("System", "Entering the app of EmbeddedLauncher");
        Logger.info("System", "ArkPets version is " + appVersion);
        Logger.debug("System", "Default charset is " + Charset.defaultCharset());
        // Init temp folder
        File temp = new File(PathConfig.tempDirPath);
        if (!(temp.exists() || temp.mkdir())) {
            Logger.error("System", "Failed to create the temporary directory.");
        }
        // Start telemetry heartbeat
        CorePerformanceSampler performanceSampler = appConfig.enable_telemetry ? new CorePerformanceSampler() : null;
        writeConfigRecord(WalConfigCodec.WalConfigSnapshot.collect(appConfig));
        HeartbeatSession<WalCoreHeartbeatCodec.WalHeartbeatEvent> session = new HeartbeatSession<>(WalCoreHeartbeatCodec.INSTANCE,
                (startTime, stopped) -> new WalCoreHeartbeatCodec.WalHeartbeatEvent(
                        appConfig.character_asset,
                        startTime,
                        stopped,
                        performanceSampler == null ? null : performanceSampler.snapshot()
                ));

        PetHost host = null;
        try {
            WindowSystem.init();
            Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
            // Configure ANGLE
            Logger.info("System", "Using ANGLE renderer");
            config.setOpenGLEmulation(Lwjgl3ApplicationConfiguration.GLEmulation.ANGLE_GLES20, 2, 0);
            Configuration.OPENGL_EXPLICIT_INIT.set(true);
            // Configure FPS
            config.setForegroundFPS(fpsDefault);
            config.setIdleFPS(fpsDefault);
            // Configure window display (shared by every pet window of the process)
            config.setTransparentFramebuffer(true);
            // [Single-process] The window layout and title are now set by PetHost.configureWindow, because the
            // pets opened later in this same process need exactly the same window settings.
            final String TITLE = coreTitleManager.getIdleTitle();
            // Handle GLFW error
            GLFW.glfwSetErrorCallback(new GLFWErrorCallback() {
                @Override
                public void invoke(int error, long description) {
                    if (error != GLFW.GLFW_NO_ERROR) {
                        String descriptionString = MemoryUtil.memUTF8(description);
                        Logger.error("System", "Detected a GLFW error: (Code " + error + ") " + descriptionString);
                    }
                }
            });
            // Instantiate the App
            // [Single-process] The app starts with the first pet. PetHost then listens for the launcher's requests
            // and opens every further pet as one more window of this same app. This call returns once all of them close.
            host = new PetHost(performanceSampler);
            new Lwjgl3Application(host.createFirstPet(appConfig, TITLE, config), config);
            host.stop();
        } catch (Exception e) {
            if (host != null)
                host.stop();
            WindowSystem.free();
            Logger.error("System", "A fatal error occurs in the runtime of Lwjgl3Application, details see below.", e);
            session.crash(e);
            System.exit(-1);
        }
        WindowSystem.free();
        // [Single-process] A crash of the first pet no longer escapes the app (so that it cannot take other pets
        // down), so it is reported here, keeping the old behaviour for the launcher: a non-zero exit code.
        Throwable startupError = host == null ? null : host.getStartupError();
        if (startupError != null) {
            Logger.error("System", "The pet failed to start, details see below.", startupError);
            session.crash(startupError instanceof Exception ex ? ex : new RuntimeException(startupError));
            System.exit(-1);
        }
        Logger.info("System", "Exited from EmbeddedLauncher successfully");
        session.finish();
        System.exit(0);
    }

    private static void writeConfigRecord(Map<String, Object> config) {
        try (WalWriter writer = WalWriter.open(ProcessHandle.current().pid())) {
            writer.append(WalConfigCodec.INSTANCE, config);
        } catch (IOException e) {
            Logger.warn("System", "Failed to write config snapshot");
        }
    }
}
