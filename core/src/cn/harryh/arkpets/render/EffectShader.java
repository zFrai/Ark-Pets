/** Copyright (c) 2022-2026, Harry Huang, Litwak913
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;

import static cn.harryh.arkpets.Const.*;


/** The shader of the second render pass, which draws the character with its outline and shadow. */
public class EffectShader extends BaseShader {
    /** @param high Whether to use the high quality fragment shader. */
    public EffectShader(boolean high) {
        super(pass2VShader, high ? pass2FShader : pass2FShaderLow);
    }

    /** Sets the opacity of the character, from 0 to 1. */
    public void setAlpha(float alpha) {
        setUniformf("u_alpha", alpha);
    }

    /** Sets the color of the outline. */
    public void setOutlineColor(Color outlineColor) {
        setUniformf("u_outlineColor", outlineColor.r, outlineColor.g, outlineColor.b, outlineColor.a);
    }

    /** Sets the width of the outline, in pixels. */
    public void setOutlineWidth(float outlineWidth) {
        setUniformf("u_outlineWidth", outlineWidth);
    }

    /** Sets the opacity of the outline, from 0 to 1. */
    public void setOutlineAlpha(float alpha) {
        setUniformf("u_outlineAlpha", alpha);
    }

    /** Sets the color of the shadow. */
    public void setShadowColor(Color shadowColor) {
        setUniformf("u_shadowColor", shadowColor.r, shadowColor.g, shadowColor.b, shadowColor.a);
    }

    /** Sets the size of the drawn texture, which the shader needs to sample neighboring pixels. */
    public void setTextureSize(Texture texture) {
        setUniformi("u_textureSize", texture.getWidth(), texture.getHeight());
    }
}
