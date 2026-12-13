package game;

import java.awt.Graphics2D;

/**
 * Represents any game entity that can be rendered onto a 2D graphics context.
 */
public interface Renderable {

    /**
     * Renders this object using the supplied graphics context.
     *
     * @param graphics the 2D graphics context to draw on
     */
    void draw(Graphics2D graphics);
}
