package View;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.EnumMap;
import java.util.Locale;

import javax.imageio.ImageIO;

/** Draws cosmetic scenery without changing the game state. */
public final class EnvironmentBackground {

    private static final EnumMap<GameEnvironment, BufferedImage> IMAGES =
            new EnumMap<>(GameEnvironment.class);

    private EnvironmentBackground() {
    }

    public static void draw(Graphics2D graphics,
                            GameEnvironment environment,
                            int width, int height) {

        if (environment == GameEnvironment.CLASSIC
                || width <= 0 || height <= 0) {
            return;
        }

        BufferedImage image = load(environment);

        if (image == null) {
            return;
        }

        // Fill the window while preserving image proportions.
        double scale = Math.max(
                width / (double) image.getWidth(),
                height / (double) image.getHeight());

        int drawWidth = (int) Math.ceil(image.getWidth() * scale);
        int drawHeight = (int) Math.ceil(image.getHeight() * scale);

        int x = (width - drawWidth) / 2;
        int y = (height - drawHeight) / 2;

        graphics.drawImage(
                image, x, y, drawWidth, drawHeight, null);
    }

    private static synchronized BufferedImage load(
            GameEnvironment environment) {

        if (IMAGES.containsKey(environment)) {
            return IMAGES.get(environment);
        }

        String path = "/View/Images/Environments/"
                + environment.name().toLowerCase(Locale.ROOT)
                + ".png";

        URL resource = EnvironmentBackground.class.getResource(path);
        BufferedImage image = null;

        if (resource != null) {
            try {
                image = ImageIO.read(resource);
            } catch (IOException exception) {
                // Keep the color background if loading fails.
            }
        }

        if (image == null) {
            System.err.println(
                    "Could not load environment background: " + path);
        }

        IMAGES.put(environment, image);
        return image;
    }
}
