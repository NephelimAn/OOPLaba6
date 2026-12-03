import java.util.Arrays;
import java.util.Random;

final class Football {
    static final int NO_GOAL = -1;
    private final int width;
    private final int height;
    private final int[] start;
    private final int[] positions;
    private final int[] order;
    private final Random random;
    private int ball;

    Football(int width, int height, boolean doubles, Random random) {
        this.width = width;
        this.height = height;
        this.random = random;
        int upper = height / 2 - 1;
        int lower = height / 2;
        start = doubles
                ? new int[]{cell(width - 2, upper), cell(1, lower),
                            cell(width - 2, lower), cell(1, upper)}
                : new int[]{cell(width - 2, upper), cell(1, lower)};
        positions = new int[start.length];
        order = new int[start.length];
        reset();
        ball = 1;
    }

    int playerCount() {
        return positions.length;
    }

    int playerX(int player) {
        return positions[player] % width;
    }

    int playerY(int player) {
        return positions[player] / width;
    }

    int ballOwner() {
        return ball;
    }

    void chooseUnblockedMove(int[] actions, Random choice) {
        Arrays.fill(actions, Action.STAY.ordinal());
        int candidates = 0;
        int chosenPlayer = 0;
        Action chosenAction = Action.STAY;
        for (int player = 0; player < positions.length; player++) {
            for (Action action : Action.ALL) {
                int x = playerX(player) + action.dx;
                int y = playerY(player) + action.dy;
                if (x >= 0 && x < width && y >= 0 && y < height
                        && occupant(cell(x, y)) == -1 && choice.nextInt(++candidates) == 0) {
                    chosenPlayer = player;
                    chosenAction = action;
                }
            }
        }
        actions[chosenPlayer] = chosenAction.ordinal();
    }

    int state() {
        int key = ball;
        for (int position : positions) {
            key = key * (width * height) + position;
        }
        return key;
    }

    void reset() {
        System.arraycopy(start, 0, positions, 0, start.length);
        ball = random.nextInt(positions.length);
    }

    int step(int[] actions) {
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        for (int i = order.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int player = order[i];
            order[i] = order[j];
            order[j] = player;
        }
        for (int player : order) {
            int goal = move(player, Action.ALL[actions[player]]);
            if (goal != NO_GOAL) {
                reset();
                return goal;
            }
        }
        return NO_GOAL;
    }

    private int move(int player, Action action) {
        int position = positions[player];
        int x = position % width + action.dx;
        int y = position / width + action.dy;
        if (x < 0 || x >= width) {
            int team = player % 2;
            boolean correctGate = team == 0 ? x == -1 : x == width;
            boolean goalRow = y == height / 2 - 1 || y == height / 2;
            return ball == player && correctGate && goalRow ? team : NO_GOAL;
        }
        if (action == Action.STAY || y < 0 || y >= height) {
            return NO_GOAL;
        }
        int target = cell(x, y);
        int other = occupant(target);
        if (other != -1) {
            if (ball == player) {
                ball = other;
            }
            return NO_GOAL;
        }
        positions[player] = target;
        return NO_GOAL;
    }

    private int occupant(int cell) {
        for (int player = 0; player < positions.length; player++) {
            if (positions[player] == cell) {
                return player;
            }
        }
        return -1;
    }

    private int cell(int x, int y) {
        return y * width + x;
    }
}
