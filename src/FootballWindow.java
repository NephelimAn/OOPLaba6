import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;
import javax.swing.Timer;

final class FootballWindow {
    private static final Color BLUE = new Color(0x86CAFF);
    private static final Color ORANGE = new Color(0xFFBB78);
    private static final Color INK = new Color(0x13253B);

    private final JFrame frame = new JFrame("Футбол");
    private final JComboBox<String> fieldChoice = new JComboBox<>(new String[]{"5×4 · 1 на 1", "7×6 · 2 на 2"});
    private final JComboBox<Matchup> matchupChoice = new JComboBox<>(Matchup.values());
    private final JButton play = new JButton("Старт");
    private final JButton step = new JButton("Ход");
    private final JLabel scoreboard = new JLabel("", SwingConstants.CENTER);
    private final JLabel status = new JLabel("", SwingConstants.CENTER);
    private final Pitch pitch = new Pitch();
    private final Timer timer = new Timer(400, event -> advance());
    private final Main.MatchSetup standard;
    private final Main.MatchSetup doubles;
    private final Random random = new Random();
    private Main.MatchSetup setup;
    private Football game;
    private MatchPlayback playback;
    private int turn;
    private int blueGoals;
    private int orangeGoals;
    private String lastGoal;
    private Agent blueAgent;
    private Agent orangeAgent;

    FootballWindow(Main.MatchSetup standard, Main.MatchSetup doubles) {
        this.standard = standard;
        this.doubles = doubles;
    }

    void open() {
        JButton reset = new JButton("Сначала");
        JSlider speed = new JSlider(1, 10, 4);
        speed.setPreferredSize(new Dimension(95, 24));
        speed.setToolTipText("Скорость ходов");
        JLabel speedLabel = new JLabel("Скорость");
        speedLabel.setLabelFor(speed);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        controls.add(fieldChoice);
        controls.add(matchupChoice);
        controls.add(play);
        controls.add(step);
        controls.add(reset);
        controls.add(speedLabel);
        controls.add(speed);

        scoreboard.setFont(scoreboard.getFont().deriveFont(Font.BOLD, 24f));
        scoreboard.setForeground(INK);
        scoreboard.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 0));
        status.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(status, BorderLayout.NORTH);
        bottom.add(controls, BorderLayout.SOUTH);
        frame.add(scoreboard, BorderLayout.NORTH);
        frame.add(pitch, BorderLayout.CENTER);
        frame.add(bottom, BorderLayout.SOUTH);

        play.addActionListener(event -> setRunning(!timer.isRunning()));
        step.addActionListener(event -> advance());
        reset.addActionListener(event -> restart());
        fieldChoice.addActionListener(event -> restart());
        matchupChoice.addActionListener(event -> restart());
        speed.addChangeListener(event -> setSpeed(speed.getValue()));
        setSpeed(speed.getValue());
        restart();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.pack();
        frame.setMinimumSize(frame.getSize());
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void setSpeed(int speed) {
        int delay = 1000 / speed;
        timer.setDelay(delay);
        timer.setInitialDelay(delay);
    }

    private void setRunning(boolean running) {
        if (running) {
            timer.start();
        } else {
            timer.stop();
        }
        play.setText(running ? "Пауза" : "Старт");
        step.setEnabled(!running);
    }

    private void restart() {
        setRunning(false);
        setup = fieldChoice.getSelectedIndex() == 0 ? standard : doubles;
        Matchup matchup = (Matchup) matchupChoice.getSelectedItem();
        blueAgent = matchup == Matchup.RANDOM_QR ? null : setup.mr();
        orangeAgent = matchup == Matchup.MR_RANDOM ? null : setup.qr();
        game = setup.newGame(new Random());
        playback = new MatchPlayback(game, blueAgent, orangeAgent, random);
        turn = blueGoals = orangeGoals = 0;
        lastGoal = "";
        refresh();
    }

    private void advance() {
        int goal = playback.step();
        turn++;
        if (goal == 0) {
            blueGoals++;
            lastGoal = "Гол синих на ходу " + turn;
        } else if (goal == 1) {
            orangeGoals++;
            lastGoal = "Гол оранжевых на ходу " + turn;
        }
        refresh();
    }

    private void refresh() {
        String blue = blueAgent == null ? "Случайная" : "MR";
        String orange = orangeAgent == null ? "Случайная" : "QR";
        scoreboard.setText("<html><font color='#1765a1'>← " + blue + "</font>&ensp;"
                + blueGoals + " : " + orangeGoals + "&ensp;<font color='#a55210'>" + orange + " →</font></html>");
        String event = playback.unblocked() ? "   ·   Выход из повтора"
                : lastGoal.isEmpty() ? "" : "   ·   " + lastGoal;
        status.setText("Ход " + turn + "   ·   Мяч у " + playerLabel(game.ballOwner()) + event);
        pitch.repaint();
    }

    private String playerLabel(int player) {
        String team = player % 2 == 0 ? "A" : "B";
        return game.playerCount() == 2 ? team : team + (player / 2 + 1);
    }

    private enum Matchup {
        MR_QR("MR против QR"),
        MR_RANDOM("MR против случайной"),
        RANDOM_QR("Случайная против QR");

        private final String label;

        Matchup(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    @SuppressWarnings("serial")
    private final class Pitch extends JPanel {
        Pitch() {
            setBackground(new Color(0x102B29));
            setPreferredSize(new Dimension(770, 480));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (game == null) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int columns = setup.width();
                int rows = setup.height();
                int cell = Math.min((getWidth() - 48) / (columns + 2), (getHeight() - 48) / rows);
                int left = (getWidth() - columns * cell) / 2;
                int top = (getHeight() - rows * cell) / 2;
                for (int row = 0; row < rows; row++) {
                    for (int col = 0; col < columns; col++) {
                        g.setColor((row + col) % 2 == 0 ? new Color(0x247252) : new Color(0x2A7C59));
                        g.fillRect(left + col * cell, top + row * cell, cell, cell);
                        g.setColor(new Color(0x709D84));
                        g.drawRect(left + col * cell, top + row * cell, cell, cell);
                    }
                }
                g.setStroke(new BasicStroke(2f));
                int goalTop = top + (rows / 2 - 1) * cell;
                drawGoal(g, left - cell, goalTop, cell, BLUE);
                drawGoal(g, left + columns * cell, goalTop, cell, ORANGE);
                for (int player = 0; player < game.playerCount(); player++) {
                    drawPlayer(g, player, left + game.playerX(player) * cell,
                            top + game.playerY(player) * cell, cell);
                }
            } finally {
                g.dispose();
            }
        }

        private void drawGoal(Graphics2D g, int x, int y, int cell, Color color) {
            g.setColor(new Color(0x1C4943));
            g.fillRect(x, y, cell, cell * 2);
            g.setColor(color);
            g.drawRect(x, y, cell, cell * 2);
        }

        private void drawPlayer(Graphics2D g, int player, int x, int y, int cell) {
            int margin = cell / 5;
            int diameter = cell - 2 * margin;
            g.setColor(player % 2 == 0 ? BLUE : ORANGE);
            g.fillOval(x + margin, y + margin, diameter, diameter);
            g.setColor(INK);
            g.drawOval(x + margin, y + margin, diameter, diameter);
            g.setFont(getFont().deriveFont(Font.BOLD, Math.max(12f, cell * 0.26f)));
            String label = playerLabel(player);
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(label, x + (cell - metrics.stringWidth(label)) / 2,
                    y + (cell + metrics.getAscent() - metrics.getDescent()) / 2);
            if (game.ballOwner() == player) {
                int ballSize = cell / 4;
                int ballX = x + cell - margin - ballSize / 2;
                int ballY = y + cell - margin - ballSize / 2;
                g.setColor(Color.WHITE);
                g.fillOval(ballX, ballY, ballSize, ballSize);
                g.setColor(INK);
                g.drawOval(ballX, ballY, ballSize, ballSize);
            }
        }
    }
}
