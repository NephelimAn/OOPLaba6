import java.util.HashMap;
import java.util.Map;
import java.util.Random;

final class QLearningAgent implements Agent {
    private final Map<Integer, double[]> table = new HashMap<>();

    @Override
    public int choose(int state, Random random) {
        double[] values = table.get(state);
        if (values == null) {
            return random.nextInt(Action.COUNT);
        }
        int best = 0;
        int ties = 1;
        for (int action = 1; action < values.length; action++) {
            if (values[action] > values[best]) {
                best = action;
                ties = 1;
            } else if (values[action] == values[best] && random.nextInt(++ties) == 0) {
                best = action;
            }
        }
        return best;
    }

    @Override
    public void learn(int state, int action, int opponentAction, int reward, int nextState) {
        double target = reward;
        double[] next = table.get(nextState);
        if (reward == 0 && next != null) {
            double best = next[0];
            for (double value : next) {
                best = Math.max(best, value);
            }
            target = DISCOUNT * best;
        }
        double[] values = table.get(state);
        if (values == null) {
            if (target == 0) {
                return;
            }
            values = new double[Action.COUNT];
            table.put(state, values);
        }
        values[action] += 0.25 * (target - values[action]);
    }
}
