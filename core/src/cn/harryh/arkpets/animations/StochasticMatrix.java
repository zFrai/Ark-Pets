/** Copyright (c) 2022-2026, Harry Huang, Litwak913
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.animations;


/** The stochastic matrix (markov matrix) to manage the transition of auto-played animations in a natural way.
 */
public class StochasticMatrix {
    /** One row per state: the weights of the transitions from that state. */
    protected final StochasticMatrixRow[] weights;
    /** The disabled states, shared by every row, e.g. a state whose animation the model does not have. */
    protected final boolean[] disabled;
    /** The animation bound to each state. */
    protected final AnimData[] binds;

    private static final int[][] DEFAULT_WEIGHTS = new int[][]{
            // IDLE SIT SLEEP MOVE_L MOVE_R SPECIAL
            {40, 20, 10, 10, 10, 10}, // IDLE -> ?
            {30, 40, 20, 10, 10, 10}, // SIT -> ?
            {20, 20, 60, 0, 0, 0}, // SLEEP -> ?
            {40, 10, 0, 20, 20, 10}, // MOVE_L -> ?
            {40, 10, 0, 20, 20, 10}, // MOVE_R -> ?
            {50, 20, 10, 10, 10, 0} // SPECIAL -> ?
    };

    /** One stochastic state corresponding to an auto-played animation.
     */
    public enum StochasticState {
        IDLE,
        SIT,
        SLEEP,
        MOVE_L,
        MOVE_R,
        SPECIAL;

        // values() returns a new array on every call, so it is cached once.
        private static final StochasticState[] VALUES = values();

        /** Gets the state that follows this one, wrapping around after the last state. */
        public StochasticState next() {
            return VALUES[(ordinal() + 1) % VALUES.length];
        }

        /** Gets the state that precedes this one, wrapping around before the first state. */
        public StochasticState prev() {
            return VALUES[(ordinal() - 1 + VALUES.length) % VALUES.length];
        }

        /** Gets the state of the given ordinal, without allocating a new array like {@code values()} does. */
        static StochasticState of(int ordinal) {
            return VALUES[ordinal];
        }

        /** Gets the number of states. */
        static int count() {
            return VALUES.length;
        }
    }

    /** One row of the stochastic matrix. Each element represents the weight of transition to the corresponding state.
     * @param weights The weights array of the states.
     * @param disabledRef The reference to the disabled states array. If a state is disabled, its weight is ignored.
     */
    private record StochasticMatrixRow(int[] weights, boolean[] disabledRef) {
        /** @throws IllegalArgumentException If there is not one weight per state. */
        public StochasticMatrixRow {
            if (weights.length != StochasticState.count())
                throw new IllegalArgumentException("Weights length mismatch");
        }

        /** Draws a random state, each enabled state being chosen with a probability proportional to its weight.
         * @return The drawn state, or {@code null} if no enabled state has a weight.
         */
        public StochasticState random() {
            // A plain loop instead of an IntStream, to avoid allocating a stream on every draw.
            int sum = 0;
            for (int i = 0; i < weights.length; i++)
                if (!disabledRef[i])
                    sum += weights[i];
            int rnd = (int) (Math.random() * sum);
            int acc = 0;
            for (int i = 0; i < weights.length; i++) {
                if (disabledRef[i])
                    continue;
                acc += weights[i];
                if (rnd < acc)
                    return StochasticState.of(i);
            }
            return null;
        }
    }

    /** Creates a stochastic matrix with the default weights.
     * @return A new stochastic matrix instance.
     */
    public static StochasticMatrix createDefault() {
        return new StochasticMatrix(DEFAULT_WEIGHTS);
    }

    /** Initializes the stochastic matrix with given weights.
     * @param weights The weights 2D array. Each row corresponds to a state,
     *                and each column corresponds to the weight of transition to another state.
     */
    public StochasticMatrix(int[][] weights) {
        if (weights.length != StochasticState.count())
            throw new IllegalArgumentException("Weights length mismatch");
        this.weights = new StochasticMatrixRow[weights.length];
        this.disabled = new boolean[StochasticState.count()];
        this.binds = new AnimData[StochasticState.count()];
        // Clone the weight arrays to prevent this matrix from modifying the given ones.
        for (int i = 0; i < weights.length; i++)
            this.weights[i] = new StochasticMatrixRow(weights[i].clone(), this.disabled);
    }

    /** Gets the animation of the first enabled state after the given one, used to cycle animations in action mode.
     * @param state The current state.
     * @return The animation, or the one of the given state if no other state is enabled.
     */
    public AnimData nextAnimOf(StochasticState state) {
        StochasticState newState = state;
        for (int i = 0; i < StochasticState.count(); i++) {
            newState = newState.next();
            if (!disabled[newState.ordinal()])
                return binds[newState.ordinal()];
        }
        return binds[state.ordinal()];
    }

    /** Gets the animation of the first enabled state before the given one, used to cycle animations in action mode.
     * @param state The current state.
     * @return The animation, or the one of the given state if no other state is enabled.
     */
    public AnimData prevAnimOf(StochasticState state) {
        StochasticState newState = state;
        for (int i = 0; i < StochasticState.count(); i++) {
            newState = newState.prev();
            if (!disabled[newState.ordinal()])
                return binds[newState.ordinal()];
        }
        return binds[state.ordinal()];
    }

    /** Gets the next state to transit to from the given state.
     * @param state The current state.
     * @return The next state, or the given state if no transition is available.
     */
    public StochasticState transitedAnimOf(StochasticState state) {
        StochasticState newState = weights[state.ordinal()].random();
        return newState == null ? state : newState;
    }

    /** Gets the animation bound to the given state, or {@code null}. */
    public AnimData getStateAnim(StochasticState state) {
        return binds[state.ordinal()];
    }

    /** Binds an animation to a state.
     * @param state The state.
     * @param anim The animation played in that state.
     */
    public void bind(StochasticState state, AnimData anim) {
        binds[state.ordinal()] = anim;
    }

    /** Scales the weights of transitioning into the given state, i.e. the column of the state in the matrix.
     * <p>
     * The weight of a positive transition never drops below 1, so that the state remains reachable
     * even if the factor is zero.
     * @param state The target state of the transitions to be scaled.
     * @param factor The scale factor, which must not be negative.
     */
    public void scaleIncoming(StochasticState state, float factor) {
        if (factor < 0)
            throw new IllegalArgumentException("Scale factor cannot be negative");
        int ord = state.ordinal();
        for (StochasticMatrixRow row : weights) {
            int weight = row.weights[ord];
            if (weight > 0)
                row.weights[ord] = Math.max(1, Math.round(weight * factor));
        }
    }

    /** Disables a state, so that it is never transited to. */
    public void disable(StochasticState state) {
        disabled[state.ordinal()] = true;
    }

    /** Whether every state is disabled. */
    public boolean isAllDisabled() {
        for (boolean d : disabled)
            if (!d)
                return false;
        return true;
    }

    /** Gets a copy of the weights for debugging. The weight of a disabled state is shown as negative. */
    public int[][] getDebugMatrix() {
        int[][] matrix = new int[StochasticState.count()][StochasticState.count()];
        for (int i = 0; i < weights.length; i++) {
            StochasticMatrixRow row = weights[i];
            for (int j = 0; j < row.weights.length; j++) {
                if (row.disabledRef[j]) matrix[i][j] = -row.weights[j];
                else matrix[i][j] = row.weights[j];
            }
        }
        return matrix;
    }
}
