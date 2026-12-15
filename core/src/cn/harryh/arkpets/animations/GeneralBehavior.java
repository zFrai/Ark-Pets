/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.animations;

import cn.harryh.arkpets.ArkConfig;
import cn.harryh.arkpets.animations.AnimClip.AnimStage;
import cn.harryh.arkpets.animations.AnimClip.AnimType;
import cn.harryh.arkpets.animations.StochasticMatrix.StochasticState;

import java.util.*;


/** The behavior used by every character: picks its animations by type (idle, sit, sleep, move, special...)
 * and switches between them with one {@link StochasticMatrix} per stage of the character.
 */
public class GeneralBehavior extends Behavior {
    /** The config, which tells which kinds of animation are allowed. */
    protected ArkConfig config;
    /** The current stage. */
    protected AnimStage stageCur;
    /** The animations of the current stage. */
    protected AnimClipGroup stageAnimList;
    /** Iterates the stages in order, restarted after the last one. */
    protected Iterator<AnimStage> stageItr;
    /** The stages that have an idle animation, sorted by id. */
    protected final ArrayList<AnimStage> stageList;
    /** The animations of each stage. */
    protected final HashMap<AnimStage, AnimClipGroup> stageAnimMap;
    /** The transition matrix of each stage. */
    protected final HashMap<AnimStage, StochasticMatrix> stageAnimWeightMap;
    // Animations of the current stage, refreshed by nextStage()
    private AnimData cachedDefaultAnim;
    private AnimData cachedMoveAnim;
    private AnimData cachedClickEndAnim;

    /** Initializes the behavior of a character and enters its first stage.
     * @param config The config, which tells which kinds of animation are allowed.
     * @param animList Every animation of the character.
     * @throws NoSuchElementException If no stage of the character has an idle animation.
     */
    public GeneralBehavior(ArkConfig config, AnimClipGroup animList) {
        super();

        this.config = config;
        stageAnimMap = animList.clusterByStage();
        stageAnimMap.entrySet().removeIf(e -> e.getValue().getLoopAnimData(AnimType.IDLE) == null);
        stageAnimWeightMap = new HashMap<>();
        stageAnimMap.forEach((k, v) -> stageAnimWeightMap.put(k, getMatrix(v)));

        stageList = new ArrayList<>(stageAnimWeightMap.keySet().stream().toList());
        stageList.sort(Comparator.comparing(AnimStage::id));
        if (stageList.isEmpty())
            throw new NoSuchElementException("Animation stage map was empty because no animation's name was matched.");
        stageItr = stageList.iterator();

        nextStage();
    }

    private StochasticMatrix getMatrix(AnimClipGroup animClips) {
        StochasticMatrix mat = StochasticMatrix.createDefault();

        // Bind and disable states based on config
        AnimData idleAnim, sitAnim, sleepAnim, moveAnim, specialAnim;
        if ((idleAnim = animClips.getLoopAnimData(AnimType.IDLE)) != null) {
            mat.bind(StochasticState.IDLE, idleAnim);
        } else {
            mat.disable(StochasticState.IDLE);
        }
        if ((sitAnim = animClips.getLoopAnimData(AnimType.SIT)) != null && config.behavior_allow_sit) {
            mat.bind(StochasticState.SIT, sitAnim);
        } else {
            mat.disable(StochasticState.SIT);
        }
        if ((sleepAnim = animClips.getLoopAnimData(AnimType.SLEEP)) != null && config.behavior_allow_sleep) {
            mat.bind(StochasticState.SLEEP, sleepAnim);
        } else {
            mat.disable(StochasticState.SLEEP);
        }
        if ((moveAnim = animClips.getLoopAnimData(AnimType.MOVE)) != null && config.behavior_allow_walk) {
            mat.bind(StochasticState.MOVE_L, moveAnim.derive(-1));
            mat.bind(StochasticState.MOVE_R, moveAnim.derive(+1));
        } else {
            mat.disable(StochasticState.MOVE_L);
            mat.disable(StochasticState.MOVE_R);
        }
        if ((specialAnim = animClips.getStrictAnimData(AnimType.SPECIAL)) != null && config.behavior_allow_special) {
            mat.bind(StochasticState.SPECIAL, specialAnim.join(idleAnim == null ? specialAnim : idleAnim));
        } else {
            mat.disable(StochasticState.SPECIAL);
        }

        // Scale the incoming weights of IDLE based on the activation value:
        // the higher the activation level, the less likely the character stays idle.
        float factor = 1 + (8 - Math.max(0, Math.min(16, config.behavior_ai_activation))) / 8f;
        mat.scaleIncoming(StochasticState.IDLE, factor);

        return mat;
    }

    /** Switches to the next stage (back to the first one after the last), and resets the automatic animation. */
    public void nextStage() {
        if (!stageItr.hasNext())
            stageItr = stageList.iterator();
        stageCur = stageItr.next();
        stageAnimList = stageAnimMap.get(stageCur);
        currentMatrix = stageAnimWeightMap.get(stageCur);
        currentState = StochasticState.IDLE;
        actionAutoGetter.removeCachedValue();
        // The animations of a stage never change, so they are looked up once per stage instead of on every call.
        // defaultAnim() in particular is called on every frame while the character is falling.
        cachedDefaultAnim = stageAnimList.getLoopAnimData(AnimType.IDLE);
        cachedMoveAnim = stageAnimList.getLoopAnimData(AnimType.MOVE);
        cachedClickEndAnim = buildClickEndAnim();
    }

    /** Gets the stages that have at least an idle animation, i.e. the stages the character can switch to. */
    public Set<AnimStage> getStages() {
        return stageAnimMap.keySet();
    }

    /** Gets the stage the character is currently in. */
    public AnimStage getCurrentStage() {
        return stageCur;
    }

    @Override
    public AnimData defaultAnim() {
        return cachedDefaultAnim;
    }

    @Override
    public AnimData walkAnim(int mobility) {
        return cachedMoveAnim == null ? null : cachedMoveAnim.derive(mobility);
    }

    @Override
    public AnimData clickEnd() {
        return cachedClickEndAnim;
    }

    /** Builds the animation played on click: the interact (or else attack) animation, played once and
     * not interruptible, then back to the default animation.
     */
    private AnimData buildClickEndAnim() {
        AnimData a1 = stageAnimList.getStreamedAnimData(AnimType.ATTACK);
        AnimData a2 = stageAnimList.getStreamedAnimData(AnimType.INTERACT);
        AnimData a3 = a2 == null ? a1 : a2;
        if (a3 == null) return cachedDefaultAnim;
        return new AnimData(a3.animClip(), a3.animNext(), false, true, a3.mobility()).join(cachedDefaultAnim);
    }

    @Override
    public AnimData dropped() {
        return clickEnd();
    }
}
