/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.render;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;

import java.nio.ByteBuffer;
import java.util.Objects;


/** An orthographic camera whose viewport can grow or shrink on each side (its "insert"), so that the window can
 * fit the visible part of the character as it moves.
 */
public class DynamicOrthographicCamara extends OrthographicCamera {
    /** The width of the viewport without insert. */
    protected final int initWidth;
    /** The height of the viewport without insert. */
    protected final int initHeight;
    /** The margin kept around the visible pixels when fitting the insert. */
    protected final int paddingLength;
    protected final Insert curInsert = new Insert();
    protected final Insert maxInsert = new Insert();
    protected final Insert minInsert = new Insert();
    /** The cached frame buffer, see {@link #getFBO()}. */
    protected FrameBuffer fbo;

    protected static final int stepLength = 2;
    protected static final boolean cameraYDown = false;

    /** Initializes a Dynamic Orthographic Camera instance.
     * @param paddingLength The padding length of each side.
     */
    public DynamicOrthographicCamara(int initWidth, int initHeight, int paddingLength) {
        this.initWidth = initWidth;
        this.initHeight = initHeight;
        this.paddingLength = paddingLength;
        setInsert(new Insert());
    }

    /** Sets the insert, clamped between the minimum and maximum inserts, and resizes the viewport.
     * @param insert The new insert.
     */
    public void setInsert(Insert insert) {
        // Update insert
        insert.limitMax(maxInsert);
        insert.limitMin(minInsert);
        curInsert.set(insert);
        // Update camera geometry
        setToOrtho(cameraYDown, getWidth(), getHeight());
    }

    /** Sets the maximum insert of each side.
     * @param length The maximum length, in pixels.
     */
    public void setMaxInsert(int length) {
        maxInsert.set(length);
        setInsert(curInsert);
    }

    /** Sets the minimum insert of each side.
     * @param length The minimum length, in pixels.
     */
    public void setMinInsert(int length) {
        minInsert.set(length);
        setInsert(curInsert);
    }

    /** Computes the insert that fits the visible pixels of a rendered frame, with some padding.
     * A side touched by a visible pixel grows; a side with only transparent pixels shrinks.
     * @param pixmap The rendered frame.
     * @param alphaThreshold The lowest alpha (from 0 to 1) of a pixel considered visible.
     * @param flippedX Whether the frame is mirrored horizontally.
     * @param flippedY Whether the frame is mirrored vertically.
     * @return A new insert; the current one is not changed.
     */
    public Insert getFittedInsert(Pixmap pixmap, float alphaThreshold, boolean flippedX, boolean flippedY) {
        final Insert insert = curInsert.clone();
        final int edgeWidth = pixmap.getWidth() - 1;
        final int edgeHeight = pixmap.getHeight() - 1;
        final int extendedX = paddingLength;
        final int extendedY = paddingLength;
        final int reservedX = paddingLength;
        final int reservedY = paddingLength;
        final int alphaThresholdInt = Math.max(1, Math.min((int) Math.floor(alphaThreshold * 255f), 255));

        final AlphaReader alphaReader = AlphaReader.of(pixmap);

        if (flippedX)
            insert.swapHorizontal();
        if (flippedY)
            insert.swapVertical();

        // TOP
        for (int y = 0; y <= edgeHeight; y += stepLength)
            for (int x = 0; x <= edgeWidth; x += stepLength)
                if (alphaReader.getAlpha(x, y) >= alphaThresholdInt) {
                    if (y == 0)
                        insert.top += extendedY;
                    else
                        insert.top -= y - reservedY;
                    x = Integer.MAX_VALUE - stepLength;
                    y = Integer.MAX_VALUE - stepLength;
                }
        // BOTTOM
        for (int y = edgeHeight; y >= 0; y -= stepLength)
            for (int x = 0; x <= edgeWidth; x += stepLength)
                if (alphaReader.getAlpha(x, y) >= alphaThresholdInt) {
                    if (y == edgeHeight)
                        insert.bottom += extendedY;
                    else
                        insert.bottom -= edgeHeight - y - reservedY;
                    x = Integer.MAX_VALUE - stepLength;
                    y = Integer.MIN_VALUE + stepLength;
                }
        // LEFT
        for (int x = 0; x <= edgeWidth; x += stepLength)
            for (int y = 0; y <= edgeHeight; y += stepLength)
                if (alphaReader.getAlpha(x, y) >= alphaThresholdInt) {
                    if (x == 0)
                        insert.left += extendedX;
                    else
                        insert.left -= x - reservedX;
                    x = Integer.MAX_VALUE - stepLength;
                    y = Integer.MAX_VALUE - stepLength;
                }
        // RIGHT
        for (int x = edgeWidth; x >= 0; x -= stepLength)
            for (int y = 0; y <= edgeHeight; y += stepLength)
                if (alphaReader.getAlpha(x, y) >= alphaThresholdInt) {
                    if (x == edgeWidth)
                        insert.right += extendedX;
                    else
                        insert.right -= edgeWidth - x - reservedX;
                    x = Integer.MIN_VALUE + stepLength;
                    y = Integer.MAX_VALUE - stepLength;
                }

        if (flippedX)
            insert.swapHorizontal();
        if (flippedY)
            insert.swapVertical();

        return insert;
    }

    /** Gets the total width.
     * @return The total width.
     */
    public int getWidth() {
        return curInsert.left + curInsert.right + initWidth;
    }

    /** Gets the total height.
     * @return The total height.
     */
    public int getHeight() {
        return curInsert.top + curInsert.bottom + initHeight;
    }

    /** Gets the FrameBuffer Object that has the same width and height with this camera.
     * Note that the returned FrameBuffer Object may be a cached one.
     * @return The FrameBuffer Object.
     */
    public FrameBuffer getFBO() {
        if (fbo == null) {
            fbo = new FrameBuffer(Pixmap.Format.RGBA8888, getWidth(), getHeight(), false);
        } else if (fbo.getWidth() != getWidth() || fbo.getHeight() != getHeight()) {
            fbo.dispose();
            fbo = new FrameBuffer(Pixmap.Format.RGBA8888, getWidth(), getHeight(), false);
        }
        return fbo;
    }

    /** Gets the current insert.
     * @return The insert object;
     */
    public Insert getInsert() {
        return curInsert;
    }

    /** Whether the insert is at its maximum. */
    public boolean isInsertMaxed() {
        return curInsert.equals(maxInsert);
    }

    /** Sets the insert to its maximum. */
    public void setInsertMaxed() {
        setInsert(maxInsert);
    }

    /** Releases the cached frame buffer.
     * [Single-process] A frame buffer belongs to the GL context of its own window (unlike textures, it is not
     * shared between windows), so it must be disposed while that window's context is current.
     */
    public void dispose() {
        if (fbo != null) {
            fbo.dispose();
            fbo = null;
        }
    }

    @Override
    public String toString() {
        return "DynamicOrthographicCamara " + getWidth() + "*" + getHeight() + " {Insert: " + curInsert + "}";
    }


    /** Reads the alpha value of a pixmap's pixels.
     * For RGBA8888 pixmaps the pixel buffer is read directly, which is far faster than calling
     * {@link Pixmap#getPixel(int, int)} (a native call) for each of the millions of pixels scanned.
     */
    @FunctionalInterface
    protected interface AlphaReader {
        int getAlpha(int x, int y);

        static AlphaReader of(Pixmap pixmap) {
            if (pixmap.getFormat() == Pixmap.Format.RGBA8888) {
                final ByteBuffer pixels = pixmap.getPixels();
                final int rowStride = pixmap.getWidth() * 4;
                return (x, y) -> pixels.get(y * rowStride + x * 4 + 3) & 0xFF;
            }
            return (x, y) -> pixmap.getPixel(x, y) & 0x000000FF;
        }
    }


    /** The extra length of each side of the viewport, in pixels. It may be negative. */
    public static class Insert {
        /** The extra length of the top side. */
        public int top;
        /** The extra length of the bottom side. */
        public int bottom;
        /** The extra length of the left side. */
        public int left;
        /** The extra length of the right side. */
        public int right;

        /** Initializes an insert with a length for each side. */
        public Insert(int top, int bottom, int left, int right) {
            this.top = top;
            this.bottom = bottom;
            this.left = left;
            this.right = right;
        }

        /** Initializes an insert with the same length on each side. */
        public Insert(int length) {
            set(length, length, length, length);
        }

        /** Initializes an empty insert. */
        public Insert() {
            set(0);
        }

        /** Lowers each side to at most the given insert.
         * @param maxInsert The maximum insert, or {@code null} for no limit.
         */
        public void limitMax(Insert maxInsert) {
            if (maxInsert == null)
                return;
            top = Math.min(top, maxInsert.top);
            bottom = Math.min(bottom, maxInsert.bottom);
            left = Math.min(left, maxInsert.left);
            right = Math.min(right, maxInsert.right);
        }

        /** Raises each side to at least the given insert.
         * @param minInsert The minimum insert, or {@code null} for no limit.
         */
        public void limitMin(Insert minInsert) {
            if (minInsert == null)
                return;
            top = Math.max(top, minInsert.top);
            bottom = Math.max(bottom, minInsert.bottom);
            left = Math.max(left, minInsert.left);
            right = Math.max(right, minInsert.right);
        }

        /** Swaps the left and right sides. */
        public void swapHorizontal() {
            left += right;
            right = left - right;
            left -= right;
        }

        /** Swaps the top and bottom sides. */
        public void swapVertical() {
            bottom += top;
            top = bottom - top;
            bottom -= top;
        }

        /** Sets the length of each side. */
        public void set(int top, int bottom, int left, int right) {
            this.top = top;
            this.bottom = bottom;
            this.left = left;
            this.right = right;
        }

        /** Sets the same length on each side. */
        public void set(int length) {
            set(length, length, length, length);
        }

        /** Copies the lengths of another insert. */
        public void set(Insert insert) {
            set(insert.top, insert.bottom, insert.left, insert.right);
        }

        @Override
        @SuppressWarnings("MethodDoesntCallSuperMethod")
        public Insert clone() {
            return new Insert(top, bottom, left, right);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Insert insert = (Insert) o;
            return top == insert.top && bottom == insert.bottom && left == insert.left && right == insert.right;
        }

        @Override
        public int hashCode() {
            return Objects.hash(top, bottom, left, right);
        }

        @Override
        public String toString() {
            return "^" + top + " v" + bottom + " <" + left + " >" + right;
        }
    }
}
