import java.util.Random;

final class MatchPlayback {
    private static final int HISTORY_LENGTH = 24;
    private static final int REPEAT_LIMIT = 4;

    private final Football game;
    private final int[] actions;
    private final Agent blue;
    private final Agent orange;
    private final Random random;
    private final int[] history = new int[HISTORY_LENGTH];
    private int cursor;
    private int historySize;
    private boolean unblocked;

    MatchPlayback(Football game, Agent blue, Agent orange, Random random) {
        this.game = game;
        this.blue = blue;
        this.orange = orange;
        this.random = random;
        actions = new int[game.playerCount()];
    }

    int step() {
        int state = game.state();
        int occurrences = 1;
        for (int i = 0; i < historySize; i++) {
            if (history[i] == state) {
                occurrences++;
            }
        }
        history[cursor] = state;
        cursor = (cursor + 1) % history.length;
        historySize = Math.min(historySize + 1, history.length);

        unblocked = occurrences >= REPEAT_LIMIT;
        if (unblocked) {
            game.chooseUnblockedMove(actions, random);
            return game.step(actions);
        }
        int goal = Main.playTurn(game, actions, blue, orange, random);
        if (goal != Football.NO_GOAL) {
            cursor = 0;
            historySize = 0;
        }
        return goal;
    }

    boolean unblocked() {
        return unblocked;
    }
}
