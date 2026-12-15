/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.animations;

import com.esotericsoftware.spine.AnimationState;


/** Plays {@link AnimData} on a Spine {@link AnimationState}: starts the next animation of a chain when the current
 * one completes, and refuses to interrupt an animation that is strict.
 */
public class AnimComposer {
    /** The Spine animation state that is driven. */
    protected final AnimationState state;
    protected final int coreTrackId = 0;
    /** The animation being played, or {@code null}. */
    protected AnimData playing;

    /** Initializes a composer bound to the given animation state.
     * @param boundState The Spine animation state to drive.
     */
    public AnimComposer(AnimationState boundState) {
        AnimComposer composer = this;
        state = boundState;
        state.addListener(new AnimationState.AnimationStateAdapter() {
            @Override
            public void complete(AnimationState.TrackEntry entry) {
                if (composer.playing != null && entry.getAnimation() != null) {
                    if (entry.getAnimation().getName().equals(composer.playing.animClip().fullName)) {
                        AnimData completed = composer.playing;
                        if (!completed.isLoop()) {
                            composer.reset();
                            if (completed.animNext() != null) {
                                composer.offer(completed.animNext());
                            }
                        }
                    }
                }
            }
        });
    }

    /** Requests to play an animation. The request is ignored if the same animation is already playing,
     * or if the current animation is strict and has not completed yet.
     * @param animData The animation to play, may be {@code null}.
     * @return Whether the animation has been applied.
     */
    public boolean offer(AnimData animData) {
        if (animData != null) {
            if (playing == null || (!playing.isStrict() && !playing.equals(animData))) {
                playing = animData;
                state.setAnimation(coreTrackId, playing.name(), playing.isLoop());
                onApply(playing);
                return true;
            }
        }
        return false;
    }

    /** Gets the animation being played, or {@code null}. */
    public AnimData getPlaying() {
        return playing;
    }

    /** Stops the current animation and clears the track. */
    public void reset() {
        playing = null;
        state.setEmptyAnimation(coreTrackId, 0f);
    }

    /** Called each time a new animation is applied. Does nothing by default.
     * @param playing The applied animation.
     */
    protected void onApply(AnimData playing) {
    }

    @Override
    public String toString() {
        return "AnimComposer {" + playing + '}';
    }
}
