/** Copyright (c) 2022-2026, Harry Huang, Litwak913
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;


/** A shader program loaded from internal files, which fails fast if it does not compile. */
public class BaseShader extends ShaderProgram {
    /** Loads and compiles a shader program.
     * @param vertexShader The internal path of the vertex shader.
     * @param fragmentShader The internal path of the fragment shader.
     * @throws RuntimeException If the shaders do not compile; the message holds the compiler log.
     */
    public BaseShader(String vertexShader, String fragmentShader) {
        super(Gdx.files.internal(vertexShader), Gdx.files.internal(fragmentShader));
        if (!isCompiled()) {
            throw new RuntimeException(
                    "Failed to compile shaders, source: " + vertexShader + " & " + fragmentShader + ", log: " + getLog()
            );
        }
    }
}
