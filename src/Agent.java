import java.util.Random;

interface Agent {
    double DISCOUNT = 0.9;

    int choose(int state, Random random);

    void learn(int state, int action, int opponentAction, int reward, int nextState);
}
