import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.ArrayList;
import java.util.Random;

public class PacmanGame extends JPanel implements ActionListener, KeyListener {

    // ---- Ukuran papan ----
    static final int COLS = 19;
    static final int ROWS = 21;
    static final int CELL = 28;

    // ---- Data maze ----
    boolean[][] wall = new boolean[ROWS][COLS];
    boolean[][] dot  = new boolean[ROWS][COLS];
    int dotsLeft = 0;

    // ---- Pacman ----
    int pacRow, pacCol;
    int dirRow = 0, dirCol = 0;      // arah gerak sekarang
    int nextDirRow = 0, nextDirCol = 0; // arah yang diminta pemain

    // ---- Hantu ----
    class Ghost {
        int row, col;
        Color color;
        Random rnd = new Random();
        Ghost(int r, int c, Color ghostColor) { row = r; col = c; color = ghostColor; }

        void move() {
            List<int[]> options = new ArrayList<>();
            int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1}};
            for (int[] d : dirs) {
                int nr = row + d[0], nc = col + d[1];
                if (isOpen(nr, nc)) options.add(d);
            }
            if (options.isEmpty()) return;

            int[] chosen;
            // 40% kejar pacman, 60% acak -> supaya tidak terlalu sulit
            if (rnd.nextInt(100) < 40) {
                chosen = options.get(0);
                int best = Integer.MAX_VALUE;
                for (int[] d : options) {
                    int nr = row + d[0], nc = col + d[1];
                    int dist = Math.abs(nr - pacRow) + Math.abs(nc - pacCol);
                    if (dist < best) { best = dist; chosen = d; }
                }
            } else {
                chosen = options.get(rnd.nextInt(options.size()));
            }
            row += chosen[0];
            col += chosen[1];
        }
    }

    List<Ghost> ghosts = new ArrayList<>();

    // ---- Status game ----
    int score = 0;
    boolean gameOver = false;
    boolean win = false;
    Timer timer;

    public PacmanGame() {
        setPreferredSize(new Dimension(COLS * CELL, ROWS * CELL + 30));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);

        buildMaze();

        pacRow = ROWS - 6;
        pacCol = COLS / 2;
        dot[pacRow][pacCol] = false;

        ghosts.add(new Ghost(1, 1, Color.RED));
        ghosts.add(new Ghost(1, COLS - 2, Color.PINK));
        ghosts.add(new Ghost(ROWS - 2, COLS - 2, Color.ORANGE));

        timer = new Timer(180, this);
        timer.start();
    }

    // Membuat pola dinding + titik secara terprogram supaya selalu valid
    void buildMaze() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                boolean isBorder = (r == 0 || r == ROWS - 1 || c == 0 || c == COLS - 1);
                boolean isPillar = (r % 3 == 2) && (c % 2 == 1) && r > 1 && r < ROWS - 2;
                wall[r][c] = isBorder || isPillar;
                if (!wall[r][c]) {
                    dot[r][c] = true;
                    dotsLeft++;
                }
            }
        }
    }

    boolean isOpen(int r, int c) {
        if (r < 0 || r >= ROWS || c < 0 || c >= COLS) return false;
        return !wall[r][c];
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (gameOver || win) return;

        // coba arah baru yang diminta pemain, kalau tidak bisa lanjut arah lama
        if (isOpen(pacRow + nextDirRow, pacCol + nextDirCol)) {
            dirRow = nextDirRow;
            dirCol = nextDirCol;
        }
        if (isOpen(pacRow + dirRow, pacCol + dirCol)) {
            pacRow += dirRow;
            pacCol += dirCol;
        }

        if (dot[pacRow][pacCol]) {
            dot[pacRow][pacCol] = false;
            dotsLeft--;
            score += 10;
            if (dotsLeft == 0) win = true;
        }

        for (Ghost g : ghosts) g.move();

        for (Ghost g : ghosts) {
            if (g.row == pacRow && g.col == pacCol) {
                gameOver = true;
                timer.stop();
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Header
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        String header = gameOver ? ("Game Over: " + score)
                        : win ? ("You Win: " + score)
                        : ("Score: " + score);
        g2.drawString(header, 10, 20);

        int top = 30;

        // Dinding & titik
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int x = c * CELL, y = top + r * CELL;
                if (wall[r][c]) {
                    g2.setColor(new Color(51, 51, 204));
                    g2.fillRoundRect(x + 1, y + 1, CELL - 2, CELL - 2, 6, 6);
                } else if (dot[r][c]) {
                    g2.setColor(Color.WHITE);
                    g2.fillOval(x + CELL / 2 - 3, y + CELL / 2 - 3, 6, 6);
                }
            }
        }

        // Pacman
        int px = pacCol * CELL, py = top + pacRow * CELL;
        g2.setColor(Color.YELLOW);
        int startAngle = 30;
        if (dirCol == -1) startAngle = 210;
        else if (dirRow == -1) startAngle = 120;
        else if (dirRow == 1) startAngle = 300;
        g2.fillArc(px + 2, py + 2, CELL - 4, CELL - 4, startAngle, 300);

        // Hantu
        for (Ghost gh : ghosts) {
            int gx = gh.col * CELL, gy = top + gh.row * CELL;
            g2.setColor(gh.color);
            g2.fillArc(gx + 2, gy + 2, CELL - 4, CELL - 4, 0, 180);
            g2.fillRect(gx + 2, gy + CELL / 2, CELL - 4, CELL / 2 - 2);
            g2.setColor(Color.WHITE);
            g2.fillOval(gx + 6, gy + 8, 6, 6);
            g2.fillOval(gx + CELL - 12, gy + 8, 6, 6);
        }

        if (gameOver || win) {
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 22));
            String msg = gameOver ? "GAME OVER" : "YOU WIN!";
            g2.drawString(msg, getWidth() / 2 - 60, getHeight() / 2);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g2.drawString("Tekan R untuk main lagi", getWidth() / 2 - 80, getHeight() / 2 + 24);
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP:    nextDirRow = -1; nextDirCol = 0; break;
            case KeyEvent.VK_DOWN:  nextDirRow = 1;  nextDirCol = 0; break;
            case KeyEvent.VK_LEFT:  nextDirRow = 0;  nextDirCol = -1; break;
            case KeyEvent.VK_RIGHT: nextDirRow = 0;  nextDirCol = 1; break;
            case KeyEvent.VK_R:
                if (gameOver || win) restart();
                break;
        }
    }

    void restart() {
        for (boolean[] row : wall) java.util.Arrays.fill(row, false);
        for (boolean[] row : dot) java.util.Arrays.fill(row, false);
        dotsLeft = 0;
        score = 0;
        gameOver = false;
        win = false;
        dirRow = dirCol = nextDirRow = nextDirCol = 0;
        buildMaze();
        pacRow = ROWS - 6;
        pacCol = COLS / 2;
        dot[pacRow][pacCol] = false;
        ghosts.clear();
        ghosts.add(new Ghost(1, 1, Color.RED));
        ghosts.add(new Ghost(1, COLS - 2, Color.PINK));
        ghosts.add(new Ghost(ROWS - 2, COLS - 2, Color.ORANGE));
        timer.start();
        repaint();
    }

    @Override public void keyReleased(KeyEvent e) {}
    @Override public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        JFrame frame = new JFrame("Pacman - Java Swing");
        PacmanGame game = new PacmanGame();
        frame.add(game);
        frame.pack();
        frame.setResizable(false);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}