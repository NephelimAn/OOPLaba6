import java.util.HashMap;
import java.util.Map;
import java.util.Random;

final class MinimaxQAgent implements Agent {
    private final Map<Integer, PositionValues> table = new HashMap<>();
    private final MatrixGame solver;
    private final int opponentActions;

    MinimaxQAgent(int opponentActions) {
        this.opponentActions = opponentActions;
        solver = new MatrixGame(Action.COUNT, opponentActions);
    }

    @Override
    public int choose(int state, Random random) {
        PositionValues values = table.get(state);
        if (values == null) {
            return random.nextInt(Action.COUNT);
        }
        double sample = random.nextDouble();
        int lastPossible = 0;
        for (int action = 0; action < Action.COUNT; action++) {
            if (values.policy[action] > 0) {
                lastPossible = action;
                sample -= values.policy[action];
                if (sample < 0) {
                    return action;
                }
            }
        }
        return lastPossible;
    }

    @Override
    public void learn(int state, int action, int opponentAction, int reward, int nextState) {
        PositionValues next = table.get(nextState);
        double target = reward;
        if (reward == 0 && next != null) {
            target = DISCOUNT * next.value;
        }
        PositionValues values = table.get(state);
        if (values == null) {
            if (target == 0) {
                return;
            }
            values = new PositionValues(opponentActions);
            table.put(state, values);
        }
        int index = action * opponentActions + opponentAction;
        double change = 0.25 * (target - values.q[index]);
        if (Math.abs(change) > 1e-10) {
            values.q[index] += change;
            values.value = solver.solve(values.q, values.policy);
        }
    }

    private static final class PositionValues {
        final double[] q;
        final double[] policy = new double[Action.COUNT];
        double value;

        PositionValues(int opponentActions) {
            q = new double[Action.COUNT * opponentActions];
        }
    }
}
