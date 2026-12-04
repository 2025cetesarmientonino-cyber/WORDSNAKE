import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import javax.swing.*;

public class Main extends JFrame {

    private static final Color BG = new Color(5, 10, 28);
    private static final Color GREEN = new Color(80, 255, 120);
    private static final Color CYAN = new Color(45, 220, 255);
    private static final Color WHITE = new Color(235, 245, 255);
    private static final String HIGH_SCORE_FILE = "highscores.txt";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainContainer = new JPanel(cardLayout);

    private ArrayList<DataManager.WordData> allWords;
    private boolean soundEnabled = true;
    private boolean musicEnabled = false;

    private JComboBox<String> categoryBox;
    private JComboBox<String> languageBox;
    private JComboBox<String> difficultyBox;

    private SetupPanel setupPanel;
    private GamePanel activeGame;
    private final HashMap<String, JPanel> screens = new HashMap<>();

    public Main() {
        setTitle("WORDSNAKE - Learn Anything. One Word at a Time.");
        // App icon: several sizes so Windows can pick the sharpest one
        java.util.ArrayList<Image> icons = new java.util.ArrayList<>();
        for (int iconSize : new int[]{16, 24, 32, 48, 64, 128, 256}) {
            icons.add(createAppIcon(iconSize));
        }
        setIconImages(icons);

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApp();
            }
        });
        setSize(1100, 760);
        setMinimumSize(new Dimension(950, 680));
        setLocationRelativeTo(null);
        setResizable(true);

        allWords = DataManager.loadWords();

        mainContainer.setBackground(BG);
        setContentPane(mainContainer);

        showMainMenu();
        setVisible(true);
    }

    private void showMainMenu() {
        mainContainer.add(new MainMenuPanel(), "MENU");
        cardLayout.show(mainContainer, "MENU");
    }

    private void showSetup() {
        if (setupPanel != null) {
            mainContainer.remove(setupPanel);
        }

        setupPanel = new SetupPanel();
        mainContainer.add(setupPanel, "SETUP");
        mainContainer.revalidate();
        cardLayout.show(mainContainer, "SETUP");
    }

    private void showGame() {
        String category = (String) categoryBox.getSelectedItem();
        String language = (String) languageBox.getSelectedItem();
        String difficulty = (String) difficultyBox.getSelectedItem();

        ArrayList<DataManager.WordData> selected = new ArrayList<>();

        for (DataManager.WordData word : allWords) {
            boolean categoryMatch =
                    category.equals("All Categories")
                    || word.category.equalsIgnoreCase(category);

            boolean languageMatch =
                    language.equals("All Languages")
                    || word.language.equalsIgnoreCase(language);

            if (categoryMatch && languageMatch) {
                selected.add(word);
            }
        }

        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "No words found for the selected category and language.",
                    "No Words Available",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        if (activeGame != null) {
            activeGame.stop();
            mainContainer.remove(activeGame);
        }

        activeGame = new GamePanel(selected, difficulty);
        mainContainer.add(activeGame, "GAME");
        mainContainer.revalidate();
        cardLayout.show(mainContainer, "GAME");

        SoundManager.startMusic();   // plays only if Music is ON in Settings
    }

    // =========================================================
    // APP ICON: a snake built from square letter tiles, shaped like
    // the letter S. The body tiles spell W-O-R-D-S-N-A-K-E.
    // =========================================================

    private static Color blend(Color a, Color b, float f) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * f),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * f),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * f)
        );
    }

    private static java.awt.image.BufferedImage createAppIcon(int size) {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(
                size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);

        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Draw in a 100 x 100 space, scaled to the real size
        g.scale(size / 100.0, size / 100.0);

        // Dark rounded background with a neon edge
        g.setPaint(new GradientPaint(
                0, 0, new Color(16, 34, 66),
                100, 100, new Color(5, 12, 30)));
        g.fillRoundRect(0, 0, 100, 100, 24, 24);

        g.setColor(new Color(0, 210, 255, 210));
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(2, 2, 96, 96, 22, 22);

        // The snake forms the letter S (3 columns x 5 rows of tiles).
        // Tail first, head last. The 9 body tiles spell W-O-R-D-S-N-A-K-E.
        int[][] path = {
                {1, 4}, {2, 4},
                {2, 3},
                {2, 2}, {1, 2}, {0, 2},
                {0, 1},
                {0, 0}, {1, 0}, {2, 0}
        };
        String letters = "WORDSNAKE";

        double tile = 15;
        double pitch = 17;
        double originX = 19;
        double originY = 8.5;

        boolean showLetters = size >= 64;
        boolean showGlow = size >= 32;

        for (int i = 0; i < path.length; i++) {
            double cellX = originX + path[i][0] * pitch;
            double cellY = originY + path[i][1] * pitch;
            boolean head = i == path.length - 1;
            float f = i / (float) (path.length - 1);

            // The tail is thinner, the head is a little bigger
            double scale = head ? 1.16 : Math.min(1.0, 0.70 + 0.30 * i / 6.0);
            double w = tile * scale;
            double x = cellX + (tile - w) / 2.0 + (head ? 0.6 : 0);
            double y = cellY + (tile - w) / 2.0;

            Color top = head
                    ? new Color(205, 255, 140)
                    : blend(new Color(25, 140, 100), new Color(90, 240, 130), f);
            Color bottom = head
                    ? new Color(105, 235, 100)
                    : blend(new Color(10, 95, 75), new Color(30, 190, 105), f);

            if (showGlow) {
                g.setColor(new Color(60, 255, 140, 38));
                g.fill(new java.awt.geom.RoundRectangle2D.Double(
                        x - 1.5, y - 1.5, w + 3, w + 3, 7, 7));
            }

            g.setPaint(new GradientPaint(
                    (float) x, (float) y, top,
                    (float) x, (float) (y + w), bottom));
            g.fill(new java.awt.geom.RoundRectangle2D.Double(
                    x, y, w, w, 4, 4));

            if (head) {
                // Eyes
                double eye = w * 0.36;
                double pupil = w * 0.17;

                g.setColor(Color.WHITE);
                g.fill(new java.awt.geom.Ellipse2D.Double(x + w * 0.48, y + w * 0.12, eye, eye));
                g.fill(new java.awt.geom.Ellipse2D.Double(x + w * 0.48, y + w * 0.52, eye, eye));
                g.setColor(new Color(10, 20, 30));
                g.fill(new java.awt.geom.Ellipse2D.Double(x + w * 0.60, y + w * 0.21, pupil, pupil));
                g.fill(new java.awt.geom.Ellipse2D.Double(x + w * 0.60, y + w * 0.61, pupil, pupil));

                // Forked tongue
                g.setColor(new Color(255, 90, 130));
                g.setStroke(new BasicStroke(2.2f,
                        BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                double tongueY = y + w / 2;
                g.draw(new java.awt.geom.Line2D.Double(x + w, tongueY, x + w + 6, tongueY));
                g.draw(new java.awt.geom.Line2D.Double(x + w + 6, tongueY, x + w + 10, tongueY - 3.5));
                g.draw(new java.awt.geom.Line2D.Double(x + w + 6, tongueY, x + w + 10, tongueY + 3.5));
            } else if (showLetters) {
                g.setFont(new Font("Segoe UI", Font.BOLD, 11));
                FontMetrics fm = g.getFontMetrics();
                String letter = String.valueOf(letters.charAt(i));

                g.setColor(new Color(5, 28, 38));
                g.drawString(
                        letter,
                        (float) (x + (w - fm.stringWidth(letter)) / 2.0),
                        (float) (y + (w - (fm.getAscent() + fm.getDescent())) / 2.0
                                + fm.getAscent())
                );
            }
        }

        g.dispose();
        return image;
    }

    // Closes the program. A game in progress still saves its score.
    private void exitApp() {
        if (activeGame != null) {
            int unsaved = activeGame.unsavedScore();

            if (unsaved > 0) {
                saveHighScore(unsaved);
            }
        }

        System.exit(0);
    }

    // Stops and removes the running game, then shows the main menu
    private void goToMenu() {
        SoundManager.stopMusic();

        if (activeGame != null) {
            // Leaving mid-game still counts: save the score (only if above 0)
            int unsaved = activeGame.unsavedScore();

            if (unsaved > 0) {
                saveHighScore(unsaved);
            }

            activeGame.stop();
            mainContainer.remove(activeGame);
            activeGame = null;
        }

        mainContainer.revalidate();
        mainContainer.repaint();
        cardLayout.show(mainContainer, "MENU");
    }

    // Difficulty settings: speed (timer delay in ms) and number of lives
    private int delayFor(String difficulty) {
        return difficulty.equals("Easy") ? 180
                : difficulty.equals("Hard") ? 90 : 130;
    }

    private int livesFor(String difficulty) {
        return difficulty.equals("Easy") ? 4
                : difficulty.equals("Hard") ? 2 : 3;
    }

    private String difficultyHint(String difficulty) {
        String speed = difficulty.equals("Easy") ? "Slow snake"
                : difficulty.equals("Hard") ? "Fast snake" : "Medium speed";

        return speed + "   |   " + livesFor(difficulty) + " lives";
    }

    // Shows a screen, replacing the old one with the same name
    private void showScreen(String name, JPanel panel) {
        JPanel old = screens.put(name, panel);

        if (old != null) {
            mainContainer.remove(old);
        }

        mainContainer.add(panel, name);
        mainContainer.revalidate();
        cardLayout.show(mainContainer, name);
    }

    private void showHighScores() {
        showScreen("SCORES", new HighScoresPanel());
    }

    // Reads highscores.txt ("Score: N" lines) and returns scores, best first
    private ArrayList<Integer> readScores() {
        ArrayList<Integer> scores = new ArrayList<>();

        try (BufferedReader reader =
                     new BufferedReader(new FileReader(HIGH_SCORE_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();

                if (line.startsWith("Score:")) {
                    try {
                        scores.add(Integer.parseInt(line.substring(6).trim()));
                    } catch (NumberFormatException ignored) {
                        // skip a damaged line
                    }
                }
            }
        } catch (IOException e) {
            // No file yet: no scores
        }

        scores.sort(Collections.reverseOrder());
        return scores;
    }

    private void saveHighScore(int score) {
        try (PrintWriter writer =
                     new PrintWriter(new FileWriter(HIGH_SCORE_FILE, true))) {
            writer.println("Score: " + score);
        } catch (IOException e) {
            System.out.println("Unable to save high score.");
        }
    }

    private void showHowToPlay() {
        showScreen("HOWTO", new HowToPlayPanel());
    }

    private void showSettings() {
        showScreen("SETTINGS", new SettingsPanel());
    }

    private JLabel createLabel(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, size));
        label.setForeground(color);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    // =========================================================
    // MAIN MENU
    // =========================================================

    private class MainMenuPanel extends JPanel {

        MainMenuPanel() {
            setOpaque(false);
            setLayout(new GridBagLayout());

            JPanel content = new JPanel();
            content.setOpaque(false);
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

            content.add(Box.createVerticalStrut(12));
            content.add(new SnakeLogo());
            content.add(Box.createVerticalStrut(4));

            content.add(createLabel("ARCADE WORD CHALLENGE", 14, CYAN));
            content.add(Box.createVerticalStrut(8));
            content.add(createLabel(
                    "Learn Anything. One Word at a Time.",
                    16,
                    new Color(180, 205, 220)
            ));
            content.add(Box.createVerticalStrut(28));

            content.add(makeMenuButton("PLAY GAME", "play", GREEN,
                    () -> showSetup()));
            content.add(Box.createVerticalStrut(13));

            content.add(makeMenuButton("HIGH SCORES", "chart", CYAN,
                    () -> showHighScores()));
            content.add(Box.createVerticalStrut(13));

            content.add(makeMenuButton("HOW TO PLAY", "book", CYAN,
                    () -> showHowToPlay()));
            content.add(Box.createVerticalStrut(13));

            content.add(makeMenuButton("SETTINGS", "gear",
                    new Color(170, 130, 255),
                    () -> showSettings()));
            content.add(Box.createVerticalStrut(13));

            content.add(makeMenuButton("QUIT GAME", "power",
                    new Color(255, 100, 115),
                    () -> exitApp()));
            content.add(Box.createVerticalStrut(22));

            content.add(createLabel(
                    "WORD LIBRARY: " + allWords.size() + " WORDS",
                    12,
                    new Color(130, 160, 185)
            ));

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.anchor = GridBagConstraints.CENTER;
            add(content, gbc);
        }

        private NeonButton makeMenuButton(
                String text, String icon, Color accent, Runnable action) {
            NeonButton button = new NeonButton(text, icon, accent);
            button.addActionListener(e -> action.run());
            return button;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            paintTechBackground((Graphics2D) graphics, getWidth(), getHeight());
        }
    }

    // =========================================================
    // SNAKE LOGO
    // =========================================================

    private class SnakeLogo extends JPanel {

        SnakeLogo() {
            setOpaque(false);
            setPreferredSize(new Dimension(570, 205));
            setMaximumSize(new Dimension(570, 205));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            int w = getWidth();

            // Soft glow behind the title
            g.setColor(new Color(40, 255, 130, 28));
            g.fillOval(w / 2 - 190, 18, 380, 160);

            // Title, centered in two lines
            g.setFont(new Font("Segoe UI", Font.BOLD, 60));
            FontMetrics fm = g.getFontMetrics();

            int wordX = (w - fm.stringWidth("WORD")) / 2;
            int snakeX = (w - fm.stringWidth("SNAKE")) / 2;

            g.setColor(new Color(0, 0, 0, 110));
            g.drawString("WORD", wordX + 3, 99);

            g.setPaint(new GradientPaint(
                    wordX, 50, new Color(120, 255, 245),
                    wordX + fm.stringWidth("WORD"), 100, new Color(20, 185, 255)
            ));
            g.drawString("WORD", wordX, 96);

            g.setColor(new Color(0, 0, 0, 110));
            g.drawString("SNAKE", snakeX + 3, 163);

            g.setPaint(new GradientPaint(
                    snakeX, 110, new Color(170, 255, 130),
                    snakeX + fm.stringWidth("SNAKE"), 160, new Color(30, 220, 105)
            ));
            g.drawString("SNAKE", snakeX, 160);

            g.dispose();
        }
    }

    // =========================================================
    // 3D-STYLE MENU BUTTON
    // =========================================================

    private class NeonButton extends JButton {

        private String iconType;
        private Color accent;
        private boolean hovered;

        NeonButton(String text, String iconType, Color accent) {
            super(text);
            this.iconType = iconType;
            this.accent = accent;

            setFont(new Font("Segoe UI", Font.BOLD, 17));
            setForeground(WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.CENTER_ALIGNMENT);
            setPreferredSize(new Dimension(430, 58));
            setMaximumSize(new Dimension(430, 58));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setStyle(String text, String iconType, Color accent) {
            setText(text);
            this.iconType = iconType;
            this.accent = accent;
            repaint();
        }

        NeonButton(String text, String iconType, Color accent,
                   int width, int height) {
            this(text, iconType, accent);
            setPreferredSize(new Dimension(width, height));
            setMaximumSize(new Dimension(width, height));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            int w = getWidth();
            int h = getHeight();
            int lift = hovered ? 3 : 0;

            g.setColor(new Color(0, 0, 0, 130));
            g.fillRoundRect(5, 9, w - 10, h - 8, 17, 17);

            g.setColor(new Color(8, 28, 45));
            g.fillRoundRect(5, 3 - lift, w - 10, h - 10, 17, 17);

            g.setPaint(new GradientPaint(
                    0, 3 - lift,
                    hovered ? new Color(35, 75, 90) : new Color(20, 48, 65),
                    0, h,
                    new Color(7, 20, 37)
            ));
            g.fillRoundRect(5, 3 - lift, w - 10, h - 13, 17, 17);

            g.setColor(new Color(
                    accent.getRed(),
                    accent.getGreen(),
                    accent.getBlue(),
                    hovered ? 230 : 150
            ));
            g.setStroke(new BasicStroke(1.7f));
            g.drawRoundRect(5, 3 - lift, w - 10, h - 13, 17, 17);

            g.setColor(new Color(255, 255, 255, 35));
            g.drawLine(22, 8 - lift, w - 22, 8 - lift);

            g.setColor(new Color(
                    accent.getRed(),
                    accent.getGreen(),
                    accent.getBlue(),
                    35
            ));
            g.fillRoundRect(22, 12 - lift, 37, 30, 9, 9);

            drawButtonIcon(g, 30, 17 - lift, iconType, accent);

            g.setFont(getFont());
            g.setColor(getForeground());

            FontMetrics fm = g.getFontMetrics();
            int textX = 80;
            int textY = (h - 13 - fm.getHeight()) / 2
                    + fm.getAscent() + 3 - lift;

            g.drawString(getText(), textX, textY);

            g.setColor(accent);
            g.fillRoundRect(w - 32, 25 - lift, 9, 9, 4, 4);

            g.dispose();
        }

        private void drawSpeaker(Graphics2D g, int x, int y) {
            Polygon speaker = new Polygon();
            speaker.addPoint(x, y + 7);
            speaker.addPoint(x + 5, y + 7);
            speaker.addPoint(x + 11, y + 2);
            speaker.addPoint(x + 11, y + 18);
            speaker.addPoint(x + 5, y + 13);
            speaker.addPoint(x, y + 13);
            g.fillPolygon(speaker);
        }

        private void drawButtonIcon(
                Graphics2D g,
                int x,
                int y,
                String type,
                Color color
        ) {
            g.setColor(color);
            g.setStroke(new BasicStroke(
                    2.4f,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND
            ));

            switch (type) {
                case "play":
                    Polygon play = new Polygon();
                    play.addPoint(x, y);
                    play.addPoint(x + 17, y + 10);
                    play.addPoint(x, y + 20);
                    g.fillPolygon(play);
                    break;

                case "chart":
                    g.drawLine(x, y + 20, x + 21, y + 20);
                    g.drawLine(x, y + 20, x, y);
                    g.fillRoundRect(x + 3, y + 12, 4, 8, 2, 2);
                    g.fillRoundRect(x + 10, y + 7, 4, 13, 2, 2);
                    g.fillRoundRect(x + 17, y + 2, 4, 18, 2, 2);
                    break;

                case "book":
                    g.drawRoundRect(x, y + 1, 10, 19, 3, 3);
                    g.drawRoundRect(x + 11, y + 1, 10, 19, 3, 3);
                    g.drawLine(x + 10, y + 2, x + 10, y + 19);
                    break;

                case "gear":
                    g.drawOval(x + 3, y + 3, 15, 15);
                    g.drawOval(x + 8, y + 8, 5, 5);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * i / 4;
                        int x1 = x + 10 + (int) (9 * Math.cos(a));
                        int y1 = y + 10 + (int) (9 * Math.sin(a));
                        int x2 = x + 10 + (int) (12 * Math.cos(a));
                        int y2 = y + 10 + (int) (12 * Math.sin(a));
                        g.drawLine(x1, y1, x2, y2);
                    }
                    break;

                case "power":
                    g.drawArc(x + 2, y + 3, 18, 17, 45, 270);
                    g.drawLine(x + 11, y, x + 11, y + 11);
                    break;

                case "back":
                    g.drawLine(x + 18, y + 10, x + 2, y + 10);
                    g.drawLine(x + 2, y + 10, x + 9, y + 3);
                    g.drawLine(x + 2, y + 10, x + 9, y + 17);
                    break;

                case "pause":
                    g.fillRoundRect(x + 3, y + 2, 5, 18, 2, 2);
                    g.fillRoundRect(x + 13, y + 2, 5, 18, 2, 2);
                    break;

                case "sound":
                    drawSpeaker(g, x, y);
                    g.drawArc(x + 10, y + 5, 8, 10, -60, 120);
                    g.drawArc(x + 12, y + 2, 12, 16, -60, 120);
                    break;

                case "mute":
                    drawSpeaker(g, x, y);
                    g.drawLine(x + 14, y + 6, x + 22, y + 14);
                    g.drawLine(x + 22, y + 6, x + 14, y + 14);
                    break;

                case "home":
                    Polygon roof = new Polygon();
                    roof.addPoint(x, y + 9);
                    roof.addPoint(x + 11, y);
                    roof.addPoint(x + 22, y + 9);
                    g.drawPolygon(roof);
                    g.drawRect(x + 4, y + 9, 14, 11);
                    break;
            }
        }
    }

    // =========================================================
    // SETUP SCREEN
    // =========================================================

    private class SetupPanel extends JPanel {

        SetupPanel() {
            setOpaque(false);
            setLayout(new GridBagLayout());

            JPanel content = new JPanel();
            content.setOpaque(false);
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

            JLabel title = createLabel("GAME SETUP", 34, GREEN);
            JLabel subtitle = createLabel(
                    "Choose your learning challenge",
                    15,
                    CYAN
            );

            content.add(title);
            content.add(Box.createVerticalStrut(10));
            content.add(subtitle);
            content.add(Box.createVerticalStrut(35));

            categoryBox = new JComboBox<>();
            categoryBox.addItem("All Categories");

            TreeSet<String> categories = new TreeSet<>();
            for (DataManager.WordData word : allWords) {
                categories.add(word.category);
            }
            for (String category : categories) {
                categoryBox.addItem(category);
            }

            languageBox = new JComboBox<>(
                    new String[]{"All Languages", "English", "Filipino"}
            );

            difficultyBox = new JComboBox<>(
                    new String[]{"Easy", "Normal", "Hard"}
            );

            addSetupField(content, "CATEGORY", categoryBox);
            addSetupField(content, "LANGUAGE", languageBox);
            addSetupField(content, "DIFFICULTY", difficultyBox);

            JLabel hint = createLabel(
                    difficultyHint("Easy"), 13, new Color(130, 160, 185));
            difficultyBox.addActionListener(e -> hint.setText(
                    difficultyHint((String) difficultyBox.getSelectedItem())));
            content.add(hint);

            content.add(Box.createVerticalStrut(25));

            NeonButton start = new NeonButton(
                    "START GAME",
                    "play",
                    GREEN
            );
            start.addActionListener(e -> showGame());

            NeonButton back = new NeonButton(
                    "BACK TO MENU",
                    "back",
                    CYAN
            );
            back.addActionListener(e -> cardLayout.show(mainContainer, "MENU"));

            content.add(start);
            content.add(Box.createVerticalStrut(13));
            content.add(back);

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = 0;
            add(content, gbc);
        }

        private void addSetupField(
                JPanel panel,
                String labelText,
                JComboBox<String> combo
        ) {
            JLabel label = createLabel(labelText, 13, CYAN);

            combo.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            combo.setForeground(WHITE);
            combo.setBackground(new Color(15, 35, 55));
            combo.setPreferredSize(new Dimension(430, 42));

            // One row: label on top (left), dropdown below, centered as a block
            JPanel field = new JPanel(new BorderLayout(0, 7));
            field.setOpaque(false);
            field.setMaximumSize(new Dimension(430, 80));
            field.setAlignmentX(Component.CENTER_ALIGNMENT);
            field.add(label, BorderLayout.NORTH);
            field.add(combo, BorderLayout.CENTER);

            panel.add(field);
            panel.add(Box.createVerticalStrut(20));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            paintTechBackground((Graphics2D) graphics, getWidth(), getHeight());
        }
    }

    // =========================================================
    // SHARED SCREEN BASE + SETTINGS + HIGH SCORES
    // =========================================================

    private class TechScreen extends JPanel {

        TechScreen() {
            setOpaque(false);
            setLayout(new GridBagLayout());
        }

        JPanel newContent() {
            JPanel content = new JPanel();
            content.setOpaque(false);
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
            return content;
        }

        void showContent(JPanel content) {
            add(content, new GridBagConstraints());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            paintTechBackground((Graphics2D) graphics, getWidth(), getHeight());
        }
    }

    private class SettingsPanel extends TechScreen {

        SettingsPanel() {
            JPanel content = newContent();

            content.add(createLabel("SETTINGS", 34, new Color(170, 130, 255)));
            content.add(Box.createVerticalStrut(10));
            content.add(createLabel("Customize your experience", 15, CYAN));
            content.add(Box.createVerticalStrut(35));

            NeonButton sound = new NeonButton("", "sound", GREEN);
            updateSoundButton(sound);

            sound.addActionListener(e -> {
                soundEnabled = !soundEnabled;
                SoundManager.setSoundEnabled(soundEnabled);
                updateSoundButton(sound);

                if (soundEnabled) {
                    SoundManager.playCollect();
                }
            });

            NeonButton music = new NeonButton("", "sound", GREEN);
            updateMusicButton(music);

            music.addActionListener(e -> {
                musicEnabled = !musicEnabled;
                SoundManager.setMusicEnabled(musicEnabled);
                updateMusicButton(music);
            });

            NeonButton back = new NeonButton("BACK TO MENU", "back", CYAN);
            back.addActionListener(e -> cardLayout.show(mainContainer, "MENU"));

            content.add(sound);
            content.add(Box.createVerticalStrut(13));
            content.add(music);
            content.add(Box.createVerticalStrut(13));
            content.add(back);

            showContent(content);
        }

        private void updateSoundButton(NeonButton button) {
            if (soundEnabled) {
                button.setStyle("SOUND EFFECTS: ON", "sound", GREEN);
            } else {
                button.setStyle("SOUND EFFECTS: OFF", "mute", new Color(255, 100, 115));
            }
        }

        private void updateMusicButton(NeonButton button) {
            if (musicEnabled) {
                button.setStyle("MUSIC: ON", "sound", GREEN);
            } else {
                button.setStyle("MUSIC: OFF", "mute", new Color(255, 100, 115));
            }
        }
    }

    private class HighScoresPanel extends TechScreen {

        HighScoresPanel() {
            JPanel content = newContent();

            content.add(createLabel("HIGH SCORES", 34, CYAN));
            content.add(Box.createVerticalStrut(10));
            content.add(createLabel("Your top 5 scores", 15, GREEN));
            content.add(Box.createVerticalStrut(30));

            ArrayList<Integer> scores = readScores();

            if (scores.isEmpty()) {
                content.add(createLabel(
                        "No high scores recorded yet.", 17, WHITE));
            } else {
                int shown = Math.min(5, scores.size());

                for (int i = 0; i < shown; i++) {
                    content.add(createLabel(
                            "#" + (i + 1) + "      " + scores.get(i),
                            i == 0 ? 28 : 22,
                            i == 0 ? GREEN : WHITE
                    ));
                    content.add(Box.createVerticalStrut(10));
                }
            }

            content.add(Box.createVerticalStrut(25));

            NeonButton back = new NeonButton("BACK TO MENU", "back", CYAN);
            back.addActionListener(e -> cardLayout.show(mainContainer, "MENU"));
            content.add(back);

            showContent(content);
        }
    }

    private class HowToPlayPanel extends TechScreen {

        HowToPlayPanel() {
            JPanel content = newContent();

            content.add(createLabel("HOW TO PLAY", 34, CYAN));
            content.add(Box.createVerticalStrut(10));
            content.add(createLabel(
                    "Learn Anything. One Word at a Time.", 15, GREEN));
            content.add(Box.createVerticalStrut(22));

            InfoCard rules = new InfoCard(GREEN);
            rules.addTitle("THE GOAL");
            rules.addLine("1.  Read the clue and watch the blanks at the top.");
            rules.addLine("2.  Steer the snake with the arrow keys.");
            rules.addLine("3.  Collect the letters in the correct order.");
            rules.addLine("4.  Wrong letters flash red and are not collected.");
            rules.addLine("5.  Hitting a wall or yourself costs a life.");
            rules.addLine("6.  Collect letters quickly in a row to build a STREAK.");
            rules.addLine("     Streak 3 = x2 points  |  6 = x3  |  9 = x4");
            rules.addLine("7.  Complete the word for a +50 bonus.");
            rules.addLine("8.  Stuck? A second clue unlocks after 20 seconds.");

            InfoCard controls = new InfoCard(CYAN);
            controls.addTitle("CONTROLS");
            controls.addLine("ARROW KEYS  -  Move the snake");
            controls.addLine("H  -  Hint: second clue (-15) then next letter (-25)");
            controls.addLine("P  -  Pause or resume");
            controls.addLine("ENTER  -  Next word after a word is completed");
            controls.addLine("ESC  -  Back to the main menu");

            content.add(rules);
            content.add(Box.createVerticalStrut(14));
            content.add(controls);
            content.add(Box.createVerticalStrut(22));

            NeonButton back = new NeonButton("BACK TO MENU", "back", CYAN);
            back.addActionListener(e -> cardLayout.show(mainContainer, "MENU"));
            content.add(back);

            showContent(content);
        }
    }

    // Rounded neon text card used by the How to Play screen
    private class InfoCard extends JPanel {

        private final Color accent;

        InfoCard(Color accent) {
            this.accent = accent;
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(14, 28, 10, 28));
            setAlignmentX(Component.CENTER_ALIGNMENT);
        }

        void addTitle(String text) {
            JLabel label = createLabel(text, 14, accent);
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(label);
            add(Box.createVerticalStrut(8));
        }

        void addLine(String text) {
            JLabel label = createLabel(text, 15, WHITE);
            label.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(label);
            add(Box.createVerticalStrut(6));
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            size.width = Math.max(size.width, 540);
            return size;
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g.setColor(new Color(7, 18, 36, 215));
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);

            g.setColor(new Color(
                    accent.getRed(), accent.getGreen(), accent.getBlue(), 190));
            g.setStroke(new BasicStroke(1.7f));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);

            g.dispose();
        }
    }

    // =========================================================
    // FUTURISTIC BACKGROUND
    // =========================================================

    private void paintTechBackground(
            Graphics2D original,
            int width,
            int height
    ) {
        Graphics2D g = (Graphics2D) original.create();

        g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        g.setPaint(new GradientPaint(
                0, 0, new Color(4, 9, 27),
                width, height, new Color(8, 18, 43)
        ));
        g.fillRect(0, 0, width, height);

        g.setColor(new Color(0, 190, 255, 20));
        g.fillOval(width / 2 - 390, 60, 780, 450);

        g.setColor(new Color(20, 255, 115, 22));
        g.fillOval(width / 2 - 420, height - 280, 840, 330);

        g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(60, 150, 190, 22));

        int hexSize = 25;
        for (int y = 0; y < height - 130; y += 44) {
            for (int x = 0; x < width; x += 52) {
                int offset = ((y / 44) % 2) * 26;
                drawHexagon(g, x + offset, y, hexSize);
            }
        }

        int horizon = height - 150;

        g.setPaint(new GradientPaint(
                0, horizon - 35,
                new Color(0, 255, 130, 0),
                0, horizon + 35,
                new Color(0, 255, 130, 55)
        ));
        g.fillRect(0, horizon - 35, width, 70);

        g.setColor(new Color(60, 255, 135, 150));
        g.setStroke(new BasicStroke(2f));
        g.drawLine(0, horizon, width, horizon);

        g.setColor(new Color(40, 255, 125, 65));
        g.setStroke(new BasicStroke(1f));

        int center = width / 2;

        for (int i = -12; i <= 12; i++) {
            int bottomX = center + i * 100;
            g.drawLine(center, horizon, bottomX, height);
        }

        for (int i = 1; i <= 10; i++) {
            double progress = i / 10.0;
            int y = horizon + (int) (
                    (height - horizon) * progress * progress
            );
            g.drawLine(0, y, width, y);
        }

        g.setPaint(new GradientPaint(
                0, height - 100, new Color(3, 10, 20, 0),
                0, height, new Color(2, 7, 17, 190)
        ));
        g.fillRect(0, height - 100, width, 100);

        g.dispose();
    }

    private void drawHexagon(Graphics2D g, int x, int y, int size) {
        Polygon hex = new Polygon();

        for (int i = 0; i < 6; i++) {
            double angle = Math.PI / 3 * i;
            hex.addPoint(
                    x + (int) (size * Math.cos(angle)),
                    y + (int) (size * Math.sin(angle))
            );
        }

        g.drawPolygon(hex);
    }

    // =========================================================
    // GAME PANEL
    // =========================================================

    private class GamePanel extends JPanel {

        private final ArrayList<DataManager.WordData> words;
        private final String difficulty;
        private final Random random = new Random();

        private final int columns = 22;
        private final int rows = 15;
        private final int cellSize = 27;

        private final ArrayList<Point> snake = new ArrayList<>();
        private final ArrayList<LetterFood> foods = new ArrayList<>();

        private DataManager.WordData currentWord;
        private int letterIndex;
        private int score;
        private int lives = 3;
        private int completedWords;

        private int dx = 1;
        private int dy = 0;
        private int nextDx = 1;
        private int nextDy = 0;

        private boolean paused;
        private boolean gameOver;

        private javax.swing.Timer timer;
        private NeonButton pauseButton;

        private final int MODE_NONE = 0;
        private final int MODE_COMPLETE = 1;
        private final int MODE_GAMEOVER = 2;
        private int overlayMode = MODE_NONE;
        private ResultOverlay overlay;

        // Short flash that shows if a collected letter was right or wrong
        private int feedbackX;
        private int feedbackY;
        private boolean feedbackWrong;
        private long feedbackUntil;

        // Streak / combo: consecutive correct letters multiply the points.
        // The streak also runs out if you take too long between letters
        // (counted in game ticks, so pausing never costs you the streak).
        private final int COMBO_TICKS = 45;
        private int streak = 0;
        private int bestStreak = 0;
        private int ticksSinceLetter = 0;

        // Small floating "+20  x2" text where a letter was collected
        private String popupText = "";
        private int popupX;
        private int popupY;
        private long popupUntil;

        // Hints: a second clue (the definition with the answer hidden), then a
        // short highlight of the next needed letter. Both cost points.
        // The second clue also unlocks by itself after 20 seconds on a word.
        private final int HINT_CLUE_COST = 15;
        private final int HINT_LETTER_COST = 25;
        private final int MAX_LETTER_HINTS = 3;
        private int hintUnlockTicks;
        private int ticksOnWord = 0;
        private int hintLevel = 0;
        private int letterHintsUsed = 0;
        private long letterHintUntil = 0;

        // Short message shown at the top of the board
        private String toastText = "";
        private long toastUntil = 0;

        // Visual effects: sparks and screen shake. A fast timer keeps them
        // smooth even when the game itself is stopped (for example on the
        // word-completed panel).
        private final ArrayList<Particle> particles = new ArrayList<>();
        private long shakeUntil = 0;
        private javax.swing.Timer fxTimer;

        GamePanel(ArrayList<DataManager.WordData> selected, String difficulty) {
            this.words = new ArrayList<>(selected);
            this.difficulty = difficulty;
            this.lives = livesFor(difficulty);
            this.hintUnlockTicks = 20000 / delayFor(difficulty);

            Collections.shuffle(words);

            setBackground(BG);
            setFocusable(true);
            setLayout(new BorderLayout());

            overlay = new ResultOverlay();

            add(createHUD(), BorderLayout.NORTH);
            add(new Board(), BorderLayout.CENTER);
            add(createControls(), BorderLayout.SOUTH);

            startNewWord();

            int delay = delayFor(difficulty);

            timer = new javax.swing.Timer(delay, e -> moveSnake());
            timer.start();

            fxTimer = new javax.swing.Timer(30, e -> {
                if (!particles.isEmpty()
                        || System.currentTimeMillis() < shakeUntil) {
                    repaint();
                }
            });
            fxTimer.start();

            setupKeys();

            SwingUtilities.invokeLater(this::requestFocusInWindow);
        }

        void stop() {
            timer.stop();
            fxTimer.stop();
        }

        // Score that has not been saved yet (0 once the game is over,
        // because finishGame() already saved it)
        int unsavedScore() {
            return gameOver ? 0 : score;
        }

        private JPanel createHUD() {
            JPanel hud = new JPanel(new GridLayout(1, 3));
            hud.setBackground(new Color(8, 20, 38));
            hud.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

            JLabel scoreLabel = createLabel("SCORE: 0", 16, GREEN);
            JLabel livesLabel = createLabel("LIVES: " + lives, 16, CYAN);
            JLabel wordsLabel = createLabel("WORDS: 0", 16, WHITE);

            hud.add(scoreLabel);
            hud.add(livesLabel);
            hud.add(wordsLabel);

            hud.putClientProperty("scoreLabel", scoreLabel);
            hud.putClientProperty("livesLabel", livesLabel);
            hud.putClientProperty("wordsLabel", wordsLabel);

            return hud;
        }

        private JPanel createControls() {
            JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
            panel.setBackground(new Color(7, 17, 32));

            pauseButton = new NeonButton(
                    "PAUSE", "pause", new Color(170, 130, 255), 230, 50);
            NeonButton menuButton = new NeonButton(
                    "MAIN MENU", "home", CYAN, 230, 50);

            // Keep keyboard focus on the game, not on the buttons
            pauseButton.setFocusable(false);
            menuButton.setFocusable(false);

            pauseButton.addActionListener(e -> togglePause());
            menuButton.addActionListener(e -> goToMenu());

            panel.add(pauseButton);
            panel.add(menuButton);

            return panel;
        }

        private void togglePause() {
            if (overlayMode != MODE_NONE || gameOver) {
                return;
            }

            paused = !paused;

            if (paused) {
                SoundManager.stopMusic();
            } else {
                SoundManager.startMusic();
            }

            pauseButton.setText(paused ? "RESUME" : "PAUSE");
            pauseButton.repaint();
            requestFocusInWindow();
        }

        private void setupKeys() {
            InputMap input = getInputMap(WHEN_IN_FOCUSED_WINDOW);
            ActionMap actions = getActionMap();

            bindKey(input, actions, "UP", "up", 0, -1);
            bindKey(input, actions, "DOWN", "down", 0, 1);
            bindKey(input, actions, "LEFT", "left", -1, 0);
            bindKey(input, actions, "RIGHT", "right", 1, 0);

            input.put(KeyStroke.getKeyStroke("P"), "pause");
            actions.put("pause", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    togglePause();
                }
            });

            input.put(KeyStroke.getKeyStroke("H"), "hint");
            actions.put("hint", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    useHint();
                }
            });

            input.put(KeyStroke.getKeyStroke("ENTER"), "next");
            actions.put("next", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    continueAfterComplete();
                }
            });

            input.put(KeyStroke.getKeyStroke("ESCAPE"), "menu");
            actions.put("menu", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    goToMenu();
                }
            });
        }

        private void bindKey(
                InputMap input,
                ActionMap actions,
                String key,
                String name,
                int newDx,
                int newDy
        ) {
            input.put(KeyStroke.getKeyStroke(key), name);

            actions.put(name, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (overlayMode != MODE_NONE || gameOver) {
                        return;
                    }

                    // Compare with the direction the snake last MOVED in,
                    // so two quick key presses cannot cause a reversal.
                    if (newDx == -dx && newDy == -dy) {
                        return;
                    }
                    nextDx = newDx;
                    nextDy = newDy;
                }
            });
        }

        private void startNewWord() {
            if (words.isEmpty()) {
                finishGame(true);
                return;
            }

            currentWord = words.remove(0);
            letterIndex = 0;

            snake.clear();
            foods.clear();

            int startX = columns / 2;
            int startY = rows / 2;

            snake.add(new Point(startX, startY));
            snake.add(new Point(startX - 1, startY));
            snake.add(new Point(startX - 2, startY));

            dx = 1;
            dy = 0;
            nextDx = 1;
            nextDy = 0;
            ticksSinceLetter = 0;

            ticksOnWord = 0;
            hintLevel = 0;
            letterHintsUsed = 0;
            letterHintUntil = 0;

            for (int i = 0; i < currentWord.word.length(); i++) {
                char letter = currentWord.word.charAt(i);
                Point position = randomFreePosition();
                foods.add(new LetterFood(letter, position.x, position.y, i));
            }

            repaint();
        }

        private Point randomFreePosition() {
            Point p;

            do {
                p = new Point(
                        random.nextInt(columns),
                        random.nextInt(rows)
                );
            } while (isOccupied(p.x, p.y));

            return p;
        }

        private boolean isOccupied(int x, int y) {
            for (Point point : snake) {
                if (point.x == x && point.y == y) {
                    return true;
                }
            }

            for (LetterFood food : foods) {
                if (food.x == x && food.y == y) {
                    return true;
                }
            }

            return false;
        }

        private void moveSnake() {
            if (paused || gameOver) {
                return;
            }

            dx = nextDx;
            dy = nextDy;

            ticksSinceLetter++;
            if (streak > 0 && ticksSinceLetter > COMBO_TICKS) {
                streak = 0;
            }

            ticksOnWord++;
            if (hintLevel == 0 && ticksOnWord >= hintUnlockTicks) {
                hintLevel = 1;
                toast("SECOND CLUE UNLOCKED");
            }

            Point head = snake.get(0);
            Point next = new Point(head.x + dx, head.y + dy);

            if (next.x < 0 || next.y < 0
                    || next.x >= columns || next.y >= rows) {
                collision();
                return;
            }

            for (Point segment : snake) {
                if (segment.equals(next)) {
                    collision();
                    return;
                }
            }

            snake.add(0, next);

            LetterFood collected = null;

            for (LetterFood food : foods) {
                if (food.x == next.x && food.y == next.y) {
                    collected = food;
                    break;
                }
            }

            boolean grow = false;

            if (collected != null) {
                char needed = currentWord.word.charAt(letterIndex);

                // Any tile showing the needed letter is accepted
                // (important for words with repeated letters).
                if (collected.letter == needed) {
                    foods.remove(collected);
                    letterIndex++;

                    int oldMult = multiplier();

                    streak++;
                    if (streak > bestStreak) {
                        bestStreak = streak;
                    }
                    ticksSinceLetter = 0;

                    int mult = multiplier();
                    int points = 10 * mult;
                    score += points;
                    popup(next.x, next.y,
                            "+" + points + (mult > 1 ? "  x" + mult : ""));
                    grow = true;

                    // A higher multiplier gets its own sound and more sparks
                    boolean levelUp = mult > oldMult;

                    if (levelUp) {
                        SoundManager.playLevelUp();
                    } else {
                        SoundManager.playCollect();
                    }

                    burst(next.x, next.y,
                            levelUp ? new Color(255, 205, 70) : GREEN,
                            levelUp ? 24 : 12,
                            levelUp ? 190 : 130);
                    flash(next.x, next.y, false);

                    if (letterIndex >= currentWord.word.length()) {
                        updateHUD();
                        repaint();
                        completeWord();
                        return;
                    }
                } else {
                    SoundManager.playWrong();
                    flash(next.x, next.y, true);
                    burst(next.x, next.y, new Color(255, 70, 90), 8, 110);
                    streak = 0;
                }
            }

            if (!grow) {
                snake.remove(snake.size() - 1);
            }

            updateHUD();
            repaint();
        }

        private class Particle {
            final double x;
            final double y;
            final double vx;
            final double vy;
            final long born = System.currentTimeMillis();
            final int life;
            final Color color;
            final int size;

            Particle(double x, double y, double vx, double vy,
                     int life, Color color, int size) {
                this.x = x;
                this.y = y;
                this.vx = vx;
                this.vy = vy;
                this.life = life;
                this.color = color;
                this.size = size;
            }
        }

        // A burst of sparks from the middle of a board cell
        private void burst(int cellX, int cellY, Color color,
                           int count, double speed) {
            double centerX = cellX * cellSize + cellSize / 2.0;
            double centerY = cellY * cellSize + cellSize / 2.0;

            for (int i = 0; i < count; i++) {
                double angle = Math.random() * Math.PI * 2;
                double velocity = speed * (0.4 + Math.random() * 0.6);

                particles.add(new Particle(
                        centerX,
                        centerY,
                        Math.cos(angle) * velocity,
                        Math.sin(angle) * velocity,
                        450 + (int) (Math.random() * 350),
                        Math.random() < 0.3 ? Color.WHITE : color,
                        4 + (int) (Math.random() * 4)
                ));
            }

            // Keep the list small
            if (particles.size() > 300) {
                particles.subList(0, particles.size() - 300).clear();
            }
        }

        private void toast(String text) {
            toastText = text;
            toastUntil = System.currentTimeMillis() + 1800;
        }

        // H key: first the second clue, then the next letter (costs points)
        private void useHint() {
            if (overlayMode != MODE_NONE || gameOver || paused) {
                return;
            }

            if (hintLevel == 0) {
                if (score < HINT_CLUE_COST) {
                    toast("NEED " + HINT_CLUE_COST + " POINTS FOR A HINT");
                    return;
                }

                score -= HINT_CLUE_COST;
                hintLevel = 1;
                toast("SECOND CLUE  -" + HINT_CLUE_COST);
            } else {
                if (letterHintsUsed >= MAX_LETTER_HINTS) {
                    toast("NO MORE LETTER HINTS FOR THIS WORD");
                    return;
                }

                if (score < HINT_LETTER_COST) {
                    toast("NEED " + HINT_LETTER_COST + " POINTS FOR A LETTER HINT");
                    return;
                }

                score -= HINT_LETTER_COST;
                letterHintsUsed++;
                letterHintUntil = System.currentTimeMillis() + 3000;
                toast("NEXT LETTER SHOWN  -" + HINT_LETTER_COST);
            }

            updateHUD();
            repaint();
        }

        // Hides the answer (and words that start like it, such as
        // "senators" for SENATE) so the definition can be used as a clue
        private String maskAnswer(String definition, String word) {
            String stem = word.length() >= 5
                    ? word.substring(0, Math.min(5, word.length() - 1))
                    : word;

            String[] parts = definition.split(" ");

            for (int i = 0; i < parts.length; i++) {
                String core = parts[i].replaceAll("[^\\p{L}]", "").toUpperCase();

                if (!core.isEmpty() && core.startsWith(stem)) {
                    parts[i] = parts[i].replaceAll("\\p{L}+", "_____");
                }
            }

            return String.join(" ", parts);
        }

        // x1 for streak 0-2, x2 for 3-5, x3 for 6-8, x4 for 9 or more
        private int multiplier() {
            return Math.min(4, 1 + streak / 3);
        }

        private void popup(int x, int y, String text) {
            popupText = text;
            popupX = x;
            popupY = y;
            popupUntil = System.currentTimeMillis() + 700;
        }

        private void flash(int x, int y, boolean wrong) {
            feedbackX = x;
            feedbackY = y;
            feedbackWrong = wrong;
            feedbackUntil = System.currentTimeMillis() + 450;
        }

        private void placeStartingSnake() {
            snake.clear();

            int startX = columns / 2;
            int startY = rows / 2;

            snake.add(new Point(startX, startY));
            snake.add(new Point(startX - 1, startY));
            snake.add(new Point(startX - 2, startY));

            dx = 1;
            dy = 0;
            nextDx = 1;
            nextDy = 0;
        }

        private boolean snakeAt(int x, int y) {
            for (Point point : snake) {
                if (point.x == x && point.y == y) {
                    return true;
                }
            }
            return false;
        }

        private void collision() {
            lives--;
            streak = 0;
            SoundManager.playCollision();

            // Sparks at the head and a short screen shake
            Point crashHead = snake.get(0);
            burst(crashHead.x, crashHead.y, new Color(255, 100, 60), 28, 230);
            shakeUntil = System.currentTimeMillis() + 350;

            if (lives <= 0) {
                finishGame(false);
                return;
            }

            // Restart the snake only. The remaining letters stay where they are,
            // except any letter that would sit under the new snake.
            placeStartingSnake();

            for (LetterFood food : foods) {
                if (snakeAt(food.x, food.y)) {
                    Point p = randomFreePosition();
                    food.x = p.x;
                    food.y = p.y;
                }
            }

            updateHUD();
            repaint();
        }

        private void completeWord() {
            // Stop the game clock while the completion panel is open
            timer.stop();

            completedWords++;
            score += 50;
            updateHUD();

            // The completion jingle plays when the word reveal finishes
            Point finishHead = snake.get(0);
            burst(finishHead.x, finishHead.y, GREEN, 36, 240);

            overlay.showComplete(currentWord.word, currentWord.definition);
            repaint();
        }

        private void continueAfterComplete() {
            if (overlayMode != MODE_COMPLETE) {
                return;
            }

            hideOverlay();
            startNewWord();
            updateHUD();

            if (!gameOver) {
                timer.start();
            }

            requestFocusInWindow();
        }

        private void hideOverlay() {
            overlay.stopReveal();
            overlay.setVisible(false);
            overlayMode = MODE_NONE;
        }

        private void updateHUD() {
            JPanel hud = (JPanel) getComponent(0);

            ((JLabel) hud.getClientProperty("scoreLabel"))
                    .setText("SCORE: " + score);

            ((JLabel) hud.getClientProperty("livesLabel"))
                    .setText("LIVES: " + lives);

            ((JLabel) hud.getClientProperty("wordsLabel"))
                    .setText("WORDS: " + completedWords);
        }

        private void finishGame(boolean allWordsDone) {
            gameOver = true;
            timer.stop();
            SoundManager.stopMusic();
            updateHUD();

            if (!allWordsDone) {
                SoundManager.playGameOver();
            }

            ArrayList<Integer> previous = readScores();
            int previousBest = previous.isEmpty() ? 0 : previous.get(0);

            saveHighScore(score);

            overlay.showGameOver(allWordsDone, previousBest);
            repaint();
        }

        // Drawn only by the Board panel (the game panel itself no longer
        // paints the board, which used to cause a double drawing).
        private void drawBoard(Graphics graphics, int panelWidth) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            int boardWidth = columns * cellSize;
            int boardHeight = rows * cellSize;

            int startX = (panelWidth - boardWidth) / 2;
            int startY = 22;

            g.setColor(CYAN);
            g.setFont(new Font("Segoe UI", Font.BOLD, 19));
            g.drawString("TARGET WORD", startX, startY);

            StringBuilder progress = new StringBuilder();
            for (int i = 0; i < currentWord.word.length(); i++) {
                if (i < letterIndex) {
                    progress.append(currentWord.word.charAt(i)).append(" ");
                } else {
                    progress.append("_ ");
                }
            }

            g.setFont(new Font("Segoe UI", Font.BOLD, 25));
            g.setColor(GREEN);
            g.drawString(progress.toString(), startX + 165, startY);

            g.setColor(new Color(155, 185, 205));
            g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            g.drawString(
                    "CLUE: " + currentWord.clue,
                    startX,
                    startY + 27
            );

            if (hintLevel >= 1) {
                String hint = "HINT: " + maskAnswer(
                        currentWord.definition, currentWord.word);

                int size = 13;
                g.setFont(new Font("Segoe UI", Font.ITALIC, size));

                while (size > 10
                        && g.getFontMetrics().stringWidth(hint) > boardWidth) {
                    size--;
                    g.setFont(new Font("Segoe UI", Font.ITALIC, size));
                }

                while (hint.length() > 10
                        && g.getFontMetrics().stringWidth(hint) > boardWidth) {
                    hint = hint.substring(0, hint.length() - 4) + "...";
                }

                g.setColor(new Color(255, 215, 100));
                g.drawString(hint, startX, startY + 45);
            }

            int boardY = startY + 66;

            g.setColor(new Color(7, 18, 35));
            g.fillRoundRect(
                    startX - 8,
                    boardY - 8,
                    boardWidth + 16,
                    boardHeight + 16,
                    15,
                    15
            );

            boolean flashing = System.currentTimeMillis() < feedbackUntil;

            g.setColor(flashing && feedbackWrong
                    ? new Color(255, 80, 100)
                    : new Color(35, 75, 100));
            g.drawRoundRect(
                    startX - 8,
                    boardY - 8,
                    boardWidth + 16,
                    boardHeight + 16,
                    15,
                    15
            );

            g.setColor(new Color(60, 120, 150, 35));

            for (int x = 0; x <= columns; x++) {
                g.drawLine(
                        startX + x * cellSize,
                        boardY,
                        startX + x * cellSize,
                        boardY + boardHeight
                );
            }

            for (int y = 0; y <= rows; y++) {
                g.drawLine(
                        startX,
                        boardY + y * cellSize,
                        startX + boardWidth,
                        boardY + y * cellSize
                );
            }

            for (LetterFood food : foods) {
                int x = startX + food.x * cellSize;
                int y = boardY + food.y * cellSize;

                boolean wrongTile = flashing && feedbackWrong
                        && food.x == feedbackX && food.y == feedbackY;

                g.setColor(wrongTile
                        ? new Color(255, 70, 90, 90)
                        : new Color(50, 255, 130, 55));
                g.fillRoundRect(
                        x + 1, y + 1, cellSize - 2,
                        cellSize - 2, 8, 8
                );

                g.setColor(wrongTile ? new Color(95, 20, 35) : new Color(12, 75, 55));
                g.fillRoundRect(
                        x + 3, y + 3, cellSize - 6,
                        cellSize - 6, 7, 7
                );

                g.setColor(wrongTile ? new Color(255, 90, 110) : GREEN);
                g.setStroke(new BasicStroke(1.5f));
                g.drawRoundRect(
                        x + 3, y + 3, cellSize - 6,
                        cellSize - 6, 7, 7
                );

                g.setFont(new Font("Segoe UI", Font.BOLD, 16));
                g.setColor(WHITE);

                String letter = String.valueOf(food.letter);
                FontMetrics fm = g.getFontMetrics();

                g.drawString(
                        letter,
                        x + (cellSize - fm.stringWidth(letter)) / 2,
                        y + 19
                );
            }

            for (int i = snake.size() - 1; i >= 0; i--) {
                Point segment = snake.get(i);

                int x = startX + segment.x * cellSize;
                int y = boardY + segment.y * cellSize;

                if (i == 0) {
                    g.setColor(new Color(155, 255, 120));
                } else {
                    g.setColor(new Color(
                            25,
                            Math.max(100, 220 - i * 4),
                            100
                    ));
                }

                g.fillRoundRect(
                        x + 2,
                        y + 2,
                        cellSize - 4,
                        cellSize - 4,
                        9,
                        9
                );

                if (i == 0) {
                    g.setColor(Color.BLACK);
                    g.fillOval(x + 8, y + 7, 4, 4);
                    g.fillOval(x + 16, y + 7, 4, 4);
                }
            }

            if (streak > 0) {
                int mult = multiplier();
                Color meterColor = mult >= 3
                        ? new Color(255, 200, 60)
                        : mult == 2 ? CYAN : GREEN;

                String label = "STREAK " + streak
                        + (mult > 1 ? "   x" + mult : "");

                g.setFont(new Font("Segoe UI", Font.BOLD, 17));
                FontMetrics fm = g.getFontMetrics();
                int right = startX + boardWidth;

                g.setColor(meterColor);
                g.drawString(label, right - fm.stringWidth(label), startY);

                // Bar that shrinks as the streak is about to run out
                double fraction = 1.0 - ticksSinceLetter / (double) COMBO_TICKS;
                fraction = Math.max(0, Math.min(1, fraction));

                int barWidth = 150;
                int barX = right - barWidth;
                int barY = startY + 8;

                g.setColor(new Color(255, 255, 255, 30));
                g.fillRoundRect(barX, barY, barWidth, 6, 6, 6);
                g.setColor(meterColor);
                g.fillRoundRect(barX, barY, (int) (barWidth * fraction), 6, 6, 6);
            }

            long fxNow = System.currentTimeMillis();
            Iterator<Particle> sparks = particles.iterator();

            while (sparks.hasNext()) {
                Particle p = sparks.next();
                long age = fxNow - p.born;

                if (age >= p.life) {
                    sparks.remove();
                    continue;
                }

                double seconds = age / 1000.0;
                double px = p.x + p.vx * seconds;
                double py = p.y + p.vy * seconds + 60 * seconds * seconds;
                float fade = 1f - age / (float) p.life;
                int size = Math.max(1, (int) (p.size * (0.5 + 0.5 * fade)));

                g.setColor(new Color(
                        p.color.getRed(), p.color.getGreen(), p.color.getBlue(),
                        (int) (255 * fade)));
                g.fillRect((int) (startX + px) - size / 2,
                        (int) (boardY + py) - size / 2, size, size);
            }

            if (System.currentTimeMillis() < letterHintUntil
                    && letterIndex < currentWord.word.length()) {
                char hintLetter = currentWord.word.charAt(letterIndex);
                int pulse = (int) (195
                        + 60 * Math.sin(System.currentTimeMillis() / 110.0));

                g.setStroke(new BasicStroke(3f));
                g.setColor(new Color(255, 210, 70, pulse));

                for (LetterFood food : foods) {
                    if (food.letter == hintLetter) {
                        g.drawRoundRect(
                                startX + food.x * cellSize - 4,
                                boardY + food.y * cellSize - 4,
                                cellSize + 8,
                                cellSize + 8,
                                12,
                                12
                        );
                    }
                }
            }

            if (System.currentTimeMillis() < toastUntil) {
                g.setFont(new Font("Segoe UI", Font.BOLD, 15));
                FontMetrics tfm = g.getFontMetrics();
                int toastWidth = tfm.stringWidth(toastText) + 28;
                int toastX = startX + (boardWidth - toastWidth) / 2;

                g.setColor(new Color(5, 12, 26, 225));
                g.fillRoundRect(toastX, boardY + 8, toastWidth, 30, 16, 16);
                g.setColor(new Color(255, 215, 100));
                g.setStroke(new BasicStroke(1.5f));
                g.drawRoundRect(toastX, boardY + 8, toastWidth, 30, 16, 16);
                g.drawString(toastText, toastX + 14, boardY + 28);
            }

            long popupLeft = popupUntil - System.currentTimeMillis();

            if (popupLeft > 0) {
                int rise = (int) ((700 - popupLeft) / 700.0 * 24);
                int alpha = (int) (255 * Math.min(1.0, popupLeft / 350.0));

                g.setFont(new Font("Segoe UI", Font.BOLD, 16));
                FontMetrics pfm = g.getFontMetrics();

                int tx = startX + popupX * cellSize + cellSize / 2
                        - pfm.stringWidth(popupText) / 2;
                int ty = Math.max(boardY + 16,
                        boardY + popupY * cellSize - 6 - rise);

                g.setColor(new Color(0, 0, 0, alpha / 2));
                g.drawString(popupText, tx + 1, ty + 1);
                g.setColor(new Color(255, 235, 120, alpha));
                g.drawString(popupText, tx, ty);
            }

            long left = feedbackUntil - System.currentTimeMillis();

            if (left > 0) {
                int alpha = (int) (220 * left / 450.0);
                int grow = (int) ((450 - left) / 450.0 * 8);
                Color c = feedbackWrong
                        ? new Color(255, 70, 90)
                        : new Color(80, 255, 120);

                g.setColor(new Color(
                        c.getRed(), c.getGreen(), c.getBlue(),
                        Math.max(0, Math.min(255, alpha))
                ));
                g.setStroke(new BasicStroke(3f));
                g.drawRoundRect(
                        startX + feedbackX * cellSize - grow,
                        boardY + feedbackY * cellSize - grow,
                        cellSize + 2 * grow,
                        cellSize + 2 * grow,
                        10,
                        10
                );
            }

            if (paused) {
                g.setColor(new Color(0, 0, 0, 170));
                g.fillRect(
                        startX,
                        boardY,
                        boardWidth,
                        boardHeight
                );

                g.setFont(new Font("Segoe UI", Font.BOLD, 35));
                g.setColor(WHITE);

                String text = "PAUSED";
                int textWidth = g.getFontMetrics().stringWidth(text);

                g.drawString(
                        text,
                        startX + (boardWidth - textWidth) / 2,
                        boardY + boardHeight / 2
                );
            }

            g.dispose();
        }

        // Word-completed / game-over panel drawn on top of the board
        private class ResultOverlay extends JPanel {

            private final CardPanel card = new CardPanel();
            private final JLabel titleLabel = createLabel("", 32, GREEN);
            private final JLabel wordLabel = createLabel("", 42, WHITE);
            private final JLabel bodyLabel =
                    createLabel("", 15, new Color(190, 215, 230));
            private final JLabel statsLabel = createLabel("", 16, CYAN);

            private final NeonButton nextButton =
                    new NeonButton("NEXT WORD", "play", GREEN, 230, 50);
            private final NeonButton againButton =
                    new NeonButton("PLAY AGAIN", "play", GREEN, 230, 50);
            private final NeonButton menuButton =
                    new NeonButton("MAIN MENU", "home", CYAN, 230, 50);

            ResultOverlay() {
                setOpaque(false);
                setLayout(new GridBagLayout());
                setVisible(false);

                bodyLabel.setFont(new Font("Segoe UI", Font.PLAIN, 15));

                nextButton.setFocusable(false);
                againButton.setFocusable(false);
                menuButton.setFocusable(false);

                nextButton.addActionListener(e -> continueAfterComplete());
                againButton.addActionListener(e -> showGame());
                menuButton.addActionListener(e -> goToMenu());

                JPanel buttons = new JPanel(
                        new FlowLayout(FlowLayout.CENTER, 15, 0));
                buttons.setOpaque(false);
                buttons.setAlignmentX(Component.CENTER_ALIGNMENT);
                buttons.setMaximumSize(new Dimension(520, 50));
                buttons.add(nextButton);
                buttons.add(againButton);
                buttons.add(menuButton);

                card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
                card.setPreferredSize(new Dimension(560, 320));
                card.setBorder(BorderFactory.createEmptyBorder(24, 20, 20, 20));

                card.add(titleLabel);
                card.add(Box.createVerticalStrut(8));
                card.add(wordLabel);
                card.add(Box.createVerticalStrut(12));
                card.add(bodyLabel);
                card.add(Box.createVerticalStrut(14));
                card.add(statsLabel);
                card.add(Box.createVerticalGlue());
                card.add(buttons);

                add(card);
            }

            void showComplete(String word, String definition) {
                card.accent = GREEN;
                titleLabel.setText("WORD COMPLETED!");
                titleLabel.setForeground(GREEN);
                startReveal(word);
                bodyLabel.setText(html(definition));
                statsLabel.setText("WORD BONUS +50     SCORE: " + score);

                nextButton.setVisible(true);
                againButton.setVisible(false);
                menuButton.setVisible(false);

                overlayMode = MODE_COMPLETE;
                setVisible(true);
                revalidate();
                repaint();
            }

            private javax.swing.Timer revealTimer;

            // Shows the finished word one letter at a time
            private void startReveal(String word) {
                stopReveal();
                wordLabel.setText(" ");

                final int[] shown = {0};

                revealTimer = new javax.swing.Timer(90, e -> {
                    shown[0]++;
                    wordLabel.setText(word.substring(0, shown[0]));
                    SoundManager.playReveal(shown[0]);

                    if (shown[0] >= word.length()) {
                        stopReveal();
                        SoundManager.playComplete();
                    }
                });
                revealTimer.setInitialDelay(300);
                revealTimer.start();
            }

            void stopReveal() {
                if (revealTimer != null) {
                    revealTimer.stop();
                    revealTimer = null;
                }
            }

            void showGameOver(boolean allWordsDone, int previousBest) {
                stopReveal();
                Color color = allWordsDone ? GREEN : new Color(255, 100, 115);

                card.accent = color;
                titleLabel.setText(allWordsDone ? "ALL WORDS COMPLETE!" : "GAME OVER");
                titleLabel.setForeground(color);
                wordLabel.setText("SCORE: " + score);
                bodyLabel.setText(html("Words completed: " + completedWords
                        + "   |   Best streak: " + bestStreak));
                statsLabel.setText(score > previousBest
                        ? "NEW BEST SCORE!"
                        : "BEST SCORE: " + previousBest);

                nextButton.setVisible(false);
                againButton.setVisible(true);
                menuButton.setVisible(true);

                overlayMode = MODE_GAMEOVER;
                setVisible(true);
                revalidate();
                repaint();
            }

            private String html(String text) {
                String safe = text.replace("&", "&amp;")
                        .replace("<", "&lt;")
                        .replace(">", "&gt;");

                return "<html><div style='width:430px;text-align:center'>"
                        + safe + "</div></html>";
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                graphics.setColor(new Color(0, 0, 0, 170));
                graphics.fillRect(0, 0, getWidth(), getHeight());
            }

            private class CardPanel extends JPanel {

                Color accent = GREEN;

                CardPanel() {
                    setOpaque(false);
                }

                @Override
                protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(
                            RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON
                    );

                    int w = getWidth();
                    int h = getHeight();

                    g.setColor(new Color(
                            accent.getRed(), accent.getGreen(),
                            accent.getBlue(), 40));
                    g.fillRoundRect(2, 2, w - 4, h - 4, 26, 26);

                    g.setColor(new Color(7, 18, 36, 245));
                    g.fillRoundRect(8, 8, w - 16, h - 16, 22, 22);

                    g.setColor(accent);
                    g.setStroke(new BasicStroke(2f));
                    g.drawRoundRect(8, 8, w - 16, h - 16, 22, 22);

                    g.dispose();
                }
            }
        }

        private class Board extends JPanel {
            Board() {
                setOpaque(false);
                setLayout(new BorderLayout());
                add(overlay, BorderLayout.CENTER);
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);

                Graphics2D shaken = (Graphics2D) graphics.create();
                long left = shakeUntil - System.currentTimeMillis();

                if (left > 0) {
                    double strength = 8 * (left / 350.0);
                    shaken.translate(
                            (Math.random() * 2 - 1) * strength,
                            (Math.random() * 2 - 1) * strength);
                }

                GamePanel.this.drawBoard(shaken, getWidth());
                shaken.dispose();
            }
        }
    }

    private static class LetterFood {
        char letter;
        int x;
        int y;
        int order;

        LetterFood(char letter, int x, int y, int order) {
            this.letter = letter;
            this.x = x;
            this.y = y;
            this.order = order;
        }
    }

    // =========================================================
    // START APPLICATION
    // =========================================================

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::new);
    }
}