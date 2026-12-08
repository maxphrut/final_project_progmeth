package sharedobject;

import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.media.AudioClip;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;

/**
 * Loads pictures from /sprites and sounds from /sounds inside the jar (classpath),
 * never from a file path, so the jar still works when copied into a new folder.
 * Sprites can be animated GIFs (they play by themselves) or PNGs.
 * A missing file gives no image / no sound, so the game runs before the art is added.
 */
public final class ResourceLoader {

    private static final Map<String, Optional<Image>> IMAGES = new HashMap<>();
    private static final Map<String, Optional<AudioClip>> SOUNDS = new HashMap<>();
    private static final Map<String, Rectangle2D> BOUNDS = new HashMap<>();

    private ResourceLoader() {
    }

    /** /sprites/key.gif, else /sprites/key.png, else null. */
    public static Image getImage(String key) {
        return IMAGES.computeIfAbsent(key, k -> {
            URL url = ResourceLoader.class.getResource("/sprites/" + k + ".gif");
            if (url == null) {
                url = ResourceLoader.class.getResource("/sprites/" + k + ".png");
            }
            return url == null ? Optional.empty() : Optional.of(new Image(url.toExternalForm()));
        }).orElse(null);
    }

    /**
     * Where the Pokemon actually is inside its sprite file (the files have empty margins of
     * different sizes, so the canvas size says little about how big the Pokemon looks).
     * Measured once from the first frame with ImageIO, because JavaFX cannot read the pixels of
     * an animated GIF. Falls back to the whole image, or null if there is no sprite.
     */
    public static Rectangle2D getContentBounds(String key) {
        return BOUNDS.computeIfAbsent(key, ResourceLoader::measure);
    }

    private static Rectangle2D measure(String key) {
        Image img = getImage(key);
        if (img == null) {
            return null;
        }
        Rectangle2D whole = new Rectangle2D(0, 0, img.getWidth(), img.getHeight());
        URL url = ResourceLoader.class.getResource("/sprites/" + key + ".gif");
        if (url == null) {
            url = ResourceLoader.class.getResource("/sprites/" + key + ".png");
        }
        try (ImageInputStream in = ImageIO.createImageInputStream(url.openStream())) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                return whole;
            }
            ImageReader reader = readers.next();
            reader.setInput(in);
            BufferedImage first = reader.read(0);
            // A GIF frame can be a smaller patch placed somewhere on the canvas.
            int offX = 0;
            int offY = 0;
            IIOMetadata meta = reader.getImageMetadata(0);
            if (meta != null && "javax_imageio_gif_image_1.0".equals(meta.getNativeMetadataFormatName())) {
                Node root = meta.getAsTree("javax_imageio_gif_image_1.0");
                for (Node n = root.getFirstChild(); n != null; n = n.getNextSibling()) {
                    if ("ImageDescriptor".equals(n.getNodeName())) {
                        NamedNodeMap a = n.getAttributes();
                        offX = Integer.parseInt(a.getNamedItem("imageLeftPosition").getNodeValue());
                        offY = Integer.parseInt(a.getNamedItem("imageTopPosition").getNodeValue());
                    }
                }
            }
            reader.dispose();
            int minX = Integer.MAX_VALUE;
            int minY = Integer.MAX_VALUE;
            int maxX = -1;
            int maxY = -1;
            for (int y = 0; y < first.getHeight(); y++) {
                for (int x = 0; x < first.getWidth(); x++) {
                    if ((first.getRGB(x, y) >>> 24) > 40) {
                        minX = Math.min(minX, x);
                        maxX = Math.max(maxX, x);
                        minY = Math.min(minY, y);
                        maxY = Math.max(maxY, y);
                    }
                }
            }
            return maxX < 0 ? whole
                    : new Rectangle2D(offX + minX, offY + minY, maxX - minX + 1, maxY - minY + 1);
        } catch (IOException e) {
            return whole;
        }
    }

    /** Plays /sounds/key.wav if it exists (at full volume; the game uses SoundManager). */
    public static void playSound(String key) {
        AudioClip clip = getClip(key);
        if (clip != null) {
            clip.play();
        }
    }

    /** The short sound /sounds/key.wav, or null if there is none. */
    public static AudioClip getClip(String key) {
        return SOUNDS.computeIfAbsent(key, k -> {
            URL url = ResourceLoader.class.getResource("/sounds/" + k + ".wav");
            return url == null ? Optional.empty() : Optional.of(new AudioClip(url.toExternalForm()));
        }).orElse(null);
    }

    /** A music file: /sounds/key.mp3 if someone put one there, else /sounds/key.wav, else null. */
    public static URL getMusicUrl(String key) {
        URL url = ResourceLoader.class.getResource("/sounds/" + key + ".mp3");
        return url != null ? url : ResourceLoader.class.getResource("/sounds/" + key + ".wav");
    }
}
