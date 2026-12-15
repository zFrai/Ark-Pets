/** Copyright (c) 2022-2026, Harry Huang, Litwak913
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.render;

import static cn.harryh.arkpets.Const.pass1FShader;
import static cn.harryh.arkpets.Const.pass1VShader;


/** The shader of the first render pass, which draws the Spine skeleton as is. */
public class RawShader extends BaseShader {
    /** Loads and compiles the shader. */
    public RawShader() {
        super(pass1VShader, pass1FShader);
    }

    /** Sets the opacity, from 0 to 1. */
    public void setAlpha(float alpha) {
        setUniformf("u_alpha", alpha);
    }
}
