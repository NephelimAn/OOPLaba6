import java.util.Arrays;

final class MatrixGame {
    private static final double EPSILON = 1e-10;
    private final int rows;
    private final int columns;
    private final int rhs;
    private final double[][] tableau;
    private final int[] basis;

    MatrixGame(int rows, int columns) {
        this.rows = rows;
        this.columns = columns;
        rhs = columns + rows;
        tableau = new double[rows + 1][rhs + 1];
        basis = new int[rows];
    }

    double solve(double[] payoff, double[] policy) {
        // Q is bounded by [-1, 1]. A positive shift preserves the optimal strategies.
        // Solve max sum(y) with (Q + 2)y <= 1. Its dual yields the row strategy.
        for (int row = 0; row < rows; row++) {
            Arrays.fill(tableau[row], 0);
            for (int col = 0; col < columns; col++) {
                tableau[row][col] = payoff[row * columns + col] + 2;
            }
            basis[row] = columns + row;
            tableau[row][basis[row]] = 1;
            tableau[row][rhs] = 1;
        }
        double[] objective = tableau[rows];
        Arrays.fill(objective, 0);
        Arrays.fill(objective, 0, columns, -1);
        for (int entering = enteringColumn(); entering >= 0; entering = enteringColumn()) {
            int leaving = leavingRow(entering);
            pivot(leaving, entering);
            basis[leaving] = entering;
        }

        double sum = 0;
        for (int row = 0; row < rows; row++) {
            policy[row] = Math.max(0, objective[columns + row]);
            sum += policy[row];
        }
        for (int row = 0; row < rows; row++) {
            policy[row] /= sum;
        }
        return 1 / sum - 2;
    }

    // Bland's rule uses variable indices to break ties and avoid cycling.
    private int enteringColumn() {
        for (int col = 0; col < rhs; col++) {
            if (tableau[rows][col] < -EPSILON) {
                return col;
            }
        }
        return -1;
    }

    private int leavingRow(int entering) {
        int best = -1;
        double minimum = Double.POSITIVE_INFINITY;
        for (int row = 0; row < rows; row++) {
            double coefficient = tableau[row][entering];
            if (coefficient <= EPSILON) {
                continue;
            }
            double ratio = tableau[row][rhs] / coefficient;
            if (best == -1 || ratio < minimum - EPSILON
                    || (Math.abs(ratio - minimum) <= EPSILON && basis[row] < basis[best])) {
                minimum = ratio;
                best = row;
            }
        }
        if (best == -1) {
            throw new IllegalStateException("Unbounded matrix game");
        }
        return best;
    }

    private void pivot(int leaving, int entering) {
        double[] pivotRow = tableau[leaving];
        double divisor = pivotRow[entering];
        for (int col = 0; col <= rhs; col++) {
            pivotRow[col] /= divisor;
        }
        for (int row = 0; row <= rows; row++) {
            if (row == leaving) {
                continue;
            }
            double[] current = tableau[row];
            double multiplier = current[entering];
            for (int col = 0; col <= rhs; col++) {
                current[col] -= multiplier * pivotRow[col];
            }
        }
    }
}
