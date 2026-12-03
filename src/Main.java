import java.awt.GraphicsEnvironment;
import java.util.Locale;
import java.util.Random;
import javax.swing.SwingUtilities;

public class Main {
    private static final int TRAINING_STEPS = 2_000_000;
    private static final int TEST_STEPS = 100_000;

    public static void main(String[] args) {
        System.out.printf("Обучение: %,d шагов на стратегию. Тест: %,d шагов на встречу.%n",
                TRAINING_STEPS, TEST_STEPS);
        MatchSetup standard = runExperiment(5, 4, false);
        MatchSetup doubles = runExperiment(7, 6, true);
        if (!GraphicsEnvironment.isHeadless()
                && !(args.length == 1 && args[0].equals("--console"))) {
            SwingUtilities.invokeLater(() -> new FootballWindow(standard, doubles).open());
        }
    }

    private static MatchSetup runExperiment(int width, int height, boolean doubles) {
        int opponentActions = doubles ? Action.COUNT * Action.COUNT : Action.COUNT;
        Agent mr = new MinimaxQAgent(opponentActions);
        Agent qr = new QLearningAgent();
        train(new Football(width, height, doubles, new Random(11)), mr, 0, new Random(12));
        train(new Football(width, height, doubles, new Random(11)), qr, 1, new Random(12));

        System.out.printf("%nПоле %d×%d, игроков: %d%n", width, height, doubles ? 4 : 2);
        System.out.printf("%-20s %8s %8s %8s %8s %10s%n",
                "Встреча", "Игры", "Победы", "Пораж.", "Ничьи", "% побед*");
        printResult("MR — случайная", evaluate(width, height, doubles, mr, null, 0));
        printResult("QR — случайная", evaluate(width, height, doubles, null, qr, 1));
        printResult("MR — QR", evaluate(width, height, doubles, mr, qr, 0));
        System.out.println("* Доля побед первой стратегии среди игр, завершившихся голом.");
        return new MatchSetup(width, height, doubles, mr, qr);
    }

    private static void train(Football game, Agent agent, int player, Random random) {
        int[] actions = new int[game.playerCount()];
        for (int step = 0; step < TRAINING_STEPS; step++) {
            int state = game.state();
            fillRandomActions(actions, random);
            if (random.nextDouble() >= 0.2) {
                actions[player] = agent.choose(state, random);
            }
            int opposite = 1 - player;
            int opponentAction = actions[opposite];
            if (actions.length == 4) {
                opponentAction = opponentAction * Action.COUNT + actions[opposite + 2];
            }
            int goal = game.step(actions);
            int reward = goal == Football.NO_GOAL ? 0 : goal == player ? 1 : -1;
            agent.learn(state, actions[player], opponentAction, reward, game.state());
        }
    }

    private static Result evaluate(int width, int height, boolean doubles,
                                   Agent left, Agent right, int evaluatedTeam) {
        Football game = new Football(width, height, doubles, new Random(21));
        Random random = new Random(22);
        Random drawRandom = new Random(23);
        int[] actions = new int[game.playerCount()];
        int wins = 0;
        int losses = 0;
        int draws = 0;
        for (int step = 0; step < TEST_STEPS; step++) {
            int goal = playTurn(game, actions, left, right, random);
            boolean draw = drawRandom.nextDouble() < 1 - Agent.DISCOUNT;
            if (draw) {
                draws++;
                if (goal == Football.NO_GOAL) {
                    game.reset();
                }
            } else if (goal == evaluatedTeam) {
                wins++;
            } else if (goal != Football.NO_GOAL) {
                losses++;
            }
        }
        return new Result(wins, losses, draws);
    }

    static int playTurn(Football game, int[] actions, Agent left, Agent right, Random random) {
        int state = game.state();
        fillRandomActions(actions, random);
        if (left != null) {
            actions[0] = left.choose(state, random);
        }
        if (right != null) {
            actions[1] = right.choose(state, random);
        }
        return game.step(actions);
    }

    record MatchSetup(int width, int height, boolean doubles, Agent mr, Agent qr) {
        Football newGame(Random random) {
            return new Football(width, height, doubles, random);
        }
    }

    private static void fillRandomActions(int[] actions, Random random) {
        for (int player = 0; player < actions.length; player++) {
            actions[player] = random.nextInt(Action.COUNT);
        }
    }

    private static void printResult(String matchup, Result result) {
        int decided = result.wins() + result.losses();
        String winRate = decided == 0 ? "—"
                : String.format(Locale.ROOT, "%.2f", 100.0 * result.wins() / decided);
        System.out.printf("%-20s %8d %8d %8d %8d %10s%n", matchup,
                decided + result.draws(), result.wins(), result.losses(), result.draws(), winRate);
    }

    private record Result(int wins, int losses, int draws) {
    }
}
