package game;

import enemy.BaseEnemy;
import protector.*;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class GamePanel extends JPanel {
    private static final int WIDTH = 960, MAP_HEIGHT = 560, BAR_HEIGHT = 110;
    private static final String[] NAMES = {"Bolt", "Duo", "Beam", "Boom"};
    private static final int[] PRICES = {SingleTank.PRICE, DoubleTank.PRICE, LaserTank.PRICE, BombTank.PRICE};
    private static final int[] RANGES = {SingleTank.RANGE, DoubleTank.RANGE, LaserTank.RANGE, BombTank.RANGE};

    private final GameWorld world;
    private final Rectangle[] buttons = new Rectangle[4];
    private final Rectangle restartButton = new Rectangle(790, MAP_HEIGHT + 30, 150, 50);
    private int selected = -1;
    private Point mouse;

    public GamePanel(GameWorld world) {
        this.world = world;
        setPreferredSize(new Dimension(WIDTH, MAP_HEIGHT + BAR_HEIGHT));
        for (int i = 0; i < buttons.length; i++) {
            buttons[i] = new Rectangle(160 + i * 150, MAP_HEIGHT + 10, 140, 90);
        }

        MouseAdapter listener = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { click(e); }
            @Override public void mouseMoved(MouseEvent e) { mouse = e.getPoint(); }
            @Override public void mouseExited(MouseEvent e) { mouse = null; }
        };
        addMouseListener(listener);
        addMouseMotionListener(listener);

        new Timer(16, e -> {
            world.update();
            repaint();
        }).start();
    }

    private void click(MouseEvent e) {
        if (SwingUtilities.isRightMouseButton(e)) {
            selected = -1;
            return;
        }
        Point p = e.getPoint();
        if (restartButton.contains(p)) {
            world.reset();
            selected = -1;
            return;
        }
        if (!world.isPlaying()) return;
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i].contains(p)) {
                selected = world.getMoney() >= PRICES[i] ? i : -1;
                return;
            }
        }
        if (selected >= 0 && p.y < MAP_HEIGHT) {
            if (world.placeTank(createTank(selected, p.x, p.y))) {
                selected = -1;
            }
        }
    }

    private BaseTank createTank(int type, int x, int y) {
        switch (type) {
            case 0:  return new SingleTank(x, y, world);
            case 1:  return new DoubleTank(x, y, world);
            case 2:  return new LaserTank(x, y, world);
            default: return new BombTank(x, y, world);
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        g.drawImage(Images.load("background"), 0, 0, null);
        g.drawImage(Images.load("hq"), 90 - 64, 260 - 64, null);
        for (BaseTank t : world.tanks) t.draw(g);
        for (BaseEnemy e : world.enemies) e.draw(g);
        for (BaseTank t : world.tanks) t.drawEffect(g);

        drawPreview(g);
        drawStatus(g);
        drawResult(g);
        drawBar(g);
        g.dispose();
    }

    private void drawPreview(Graphics2D g) {
        if (selected < 0 || mouse == null || mouse.y >= MAP_HEIGHT) return;
        int r = RANGES[selected];
        boolean ok = world.canPlace(mouse.x, mouse.y);
        g.setColor(ok ? new Color(255, 255, 255, 45) : new Color(255, 40, 40, 70));
        g.fillOval(mouse.x - r, mouse.y - r, r * 2, r * 2);
        g.setColor(ok ? Color.WHITE : Color.RED);
        g.drawOval(mouse.x - r, mouse.y - r, r * 2, r * 2);
        drawIcon(g, selected, mouse.x, mouse.y);
    }

    private void drawIcon(Graphics2D g, int type, int cx, int cy) {
        BufferedImage body = Images.load("tank" + (type + 1) + "_body");
        BufferedImage turret = Images.load("tank" + (type + 1) + "_turret");
        g.drawImage(body, cx - body.getWidth() / 2, cy - body.getHeight() / 2, null);
        g.drawImage(turret, cx - turret.getWidth() / 2, cy - turret.getHeight() / 2, null);
    }

    private void drawStatus(Graphics2D g) {
        drawProgressBar(g, 20, 12, 430, 20, world.getProgress(), new Color(230, 190, 60), timeText());
        double hpRatio = (double) world.getHqHp() / GameWorld.HQ_MAX_HP;
        Color hpColor = hpRatio < 0.3 ? new Color(230, 80, 70) : new Color(100, 220, 80);
        drawProgressBar(g, 490, 12, 430, 20, hpRatio, hpColor, "HQ " + world.getHqHp() + "/" + GameWorld.HQ_MAX_HP);
    }

    private String timeText() {
        if (world.getTimeLeft() <= 0) return "Time's up! Clear the remaining enemies.";
        int seconds = (int) Math.ceil(world.getTimeLeft());
        return String.format("Time to Survive %d:%02d", seconds / 60, seconds % 60);
    }

    private void drawProgressBar(Graphics2D g, int x, int y, int w, int h, double ratio, Color color, String text) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRoundRect(x, y, w, h, 10, 10);
        g.setColor(color);
        g.fillRoundRect(x, y, (int) (w * Math.max(0, Math.min(1, ratio))), h, 10, 10);
        g.setColor(Color.WHITE);
        g.drawRoundRect(x, y, w, h, 10, 10);
        g.setFont(new Font(Font.DIALOG, Font.BOLD, 13));
        g.setColor(Color.BLACK);
        g.drawString(text, x + 11, y + 16);
        g.setColor(Color.WHITE);
        g.drawString(text, x + 10, y + 15);
    }

    private void drawResult(Graphics2D g) {
        GameWorld.State state = world.getState();
        if (state == GameWorld.State.PLAYING) return;
        boolean won = state == GameWorld.State.WON;

        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(0, 0, WIDTH, MAP_HEIGHT);
        g.setColor(won ? new Color(255, 215, 80) : new Color(230, 80, 70));
        g.setFont(new Font(Font.DIALOG, Font.BOLD, 56));
        drawCentered(g, won ? "Congratulations!" : "Game Over", MAP_HEIGHT / 2 - 10);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.DIALOG, Font.BOLD, 34));
        drawCentered(g, won ? "You Win!" : "You Lose!", MAP_HEIGHT / 2 + 40);
        g.setFont(new Font(Font.DIALOG, Font.PLAIN, 18));
        drawCentered(g, "New Game?", MAP_HEIGHT / 2 + 85);
    }

    private void drawCentered(Graphics2D g, String text, int y) {
        g.drawString(text, (WIDTH - g.getFontMetrics().stringWidth(text)) / 2, y);
    }

    private void drawBar(Graphics2D g) {
        g.setColor(new Color(38, 42, 30));
        g.fillRect(0, MAP_HEIGHT, WIDTH, BAR_HEIGHT);
        g.setColor(new Color(150, 130, 80));
        g.fillRect(0, MAP_HEIGHT, WIDTH, 3);

        g.setFont(new Font(Font.DIALOG, Font.BOLD, 16));
        g.setColor(Color.WHITE);
        g.drawString("Balance", 24, MAP_HEIGHT + 42);
        g.setColor(new Color(255, 215, 80));
        g.setFont(new Font(Font.DIALOG, Font.BOLD, 30));
        g.drawString("$" + world.getMoney(), 24, MAP_HEIGHT + 78);

        for (int i = 0; i < buttons.length; i++) {
            Rectangle b = buttons[i];
            boolean enough = world.getMoney() >= PRICES[i];
            g.setColor(new Color(74, 80, 56));
            g.fillRoundRect(b.x, b.y, b.width, b.height, 12, 12);
            drawIcon(g, i, b.x + 66, b.y + 33);
            g.setFont(new Font(Font.DIALOG, Font.BOLD, 13));
            g.setColor(enough ? Color.WHITE : Color.GRAY);
            g.drawString(NAMES[i], b.x + 10, b.y + 80);
            g.setColor(enough ? new Color(255, 215, 80) : new Color(220, 90, 80));
            g.drawString("$" + PRICES[i], b.x + 96, b.y + 80);
            if (i == selected) {
                g.setColor(new Color(255, 215, 80));
                g.setStroke(new BasicStroke(3));
                g.drawRoundRect(b.x, b.y, b.width, b.height, 12, 12);
                g.setStroke(new BasicStroke(1));
            }
        }

        g.setColor(new Color(130, 60, 45));
        g.fillRoundRect(restartButton.x, restartButton.y, restartButton.width, restartButton.height, 12, 12);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.DIALOG, Font.BOLD, 14));
        g.drawString("New Game", restartButton.x + 40, restartButton.y + 30);
    }
}
