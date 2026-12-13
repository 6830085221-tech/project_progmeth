package game;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Utility cache for loading PNG sprite images from {@code src/main/resources/}.
 */
public final class Images {
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    private Images() {
    }

    /**
     * Loads and caches a PNG image from the classpath root.
     *
     * @param name image base name without the {@code .png} extension
     * @return loaded {@link BufferedImage}
     * @throws IllegalStateException if the resource is missing or unreadable
     */
    public static synchronized BufferedImage load(String name) {
        BufferedImage image = CACHE.get(name);
        if (image != null) {
            return image;
        }

        URL url = Images.class.getResource("/" + name + ".png");
        if (url == null) {
            throw new IllegalStateException("Image not found: resources/" + name + ".png");
        }
        try {
            image = ImageIO.read(url);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load image: " + name, ex);
        }
        CACHE.put(name, image);
        return image;
    }
}
