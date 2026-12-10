package game;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

public class Images {
    private static final Map<String, BufferedImage> cache = new HashMap<>();

    public static synchronized BufferedImage load(String name) {
        BufferedImage image = cache.get(name);
        if (image != null) return image;

        URL url = Images.class.getResource("/" + name + ".png");
        if (url == null) {
            throw new IllegalStateException("Image not found: resources/" + name + ".png");
        }
        try {
            image = ImageIO.read(url);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load image: " + name, e);
        }
        cache.put(name, image);
        return image;
    }
}
