import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.File;
import java.util.*;
import javax.imageio.*;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;

public class MakeGifs {
    static final Color BG = new Color(10, 12, 16), BLUE = new Color(61, 184, 245);
    static final int FRAMES = 75, N = 80;

    public static void main(String[] args) throws Exception {
        makePortrait();
        makeInitials();
        System.out.println("Done! portrait.gif and initials.gif are ready.");
    }

    // ---------- GIF 1: the flying dot face ----------
    static void makePortrait() throws Exception {
        BufferedImage photo = ImageIO.read(new File("photo.jpg"));
        int side = Math.min(photo.getWidth(), photo.getHeight());
        int left = (photo.getWidth() - side) / 2;

        // a tiny copy of the photo
        BufferedImage small = new BufferedImage(N, N, BufferedImage.TYPE_INT_RGB);
        Graphics2D s = small.createGraphics();
        s.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        s.drawImage(photo, 0, 0, N, N, left, 0, left + side, side, null);
        s.dispose();

        Color a = new Color(small.getRGB(2, 2)), b = new Color(small.getRGB(N - 3, 2));
        Random random = new Random(1);
        java.util.List<double[]> dots = new ArrayList<>();

        for (int y = 1; y < N - 1; y++) {
            for (int x = 1; x < N - 1; x++) {
                Color c = new Color(small.getRGB(x, y));
                double fromBackground = Math.sqrt(
                        Math.pow(c.getRed() - (a.getRed() + b.getRed()) / 2.0, 2)
                      + Math.pow(c.getGreen() - (a.getGreen() + b.getGreen()) / 2.0, 2)
                      + Math.pow(c.getBlue() - (a.getBlue() + b.getBlue()) / 2.0, 2));
                double edge = Math.abs(light(small, x + 1, y) - light(small, x - 1, y))
                            + Math.abs(light(small, x, y + 1) - light(small, x, y - 1));
                double power = 0;
                if (edge > 34) power = Math.min(1, edge / 110 + 0.25);
                else if (fromBackground > 60 && light(small, x, y) < 70 && (x + y) % 2 == 0) power = 0.45;
                else if (fromBackground > 60 && x % 2 == 0 && y % 2 == 0) power = 0.22;

                if (power > 0) {
                    // final x, final y, power, start x, start y
                    dots.add(new double[]{x * 6.5 + 3, y * 6.5 + 3, power,
                            random.nextDouble() * 520, random.nextDouble() * 520});
                }
            }
        }

        java.util.List<BufferedImage> frames = new ArrayList<>();
        for (int i = 0; i < FRAMES; i++) {
            double t = i * 0.08;                       // time in seconds
            double move = t < 4.5 ? 1 : t < 5.1 ? 1 - (t - 4.5) / 0.6 : Math.min(1, (t - 5.1) / 0.9);
            move = 1 - Math.pow(1 - Math.max(0, move), 3);

            BufferedImage image = blank();
            Graphics2D g = pen(image);
            for (double[] d : dots) {
                double x = d[3] + (d[0] - d[3]) * move;
                double y = d[4] + (d[1] - d[4]) * move;
                double shine = Math.max(0, 1 - Math.abs(d[1] - (t - 1) * 350) / 60);
                double strength = Math.min(1, (0.3 + 0.7 * d[2]) * (0.25 + 0.75 * move) + shine * 0.5);
                g.setColor(mix(BG, shine > 0.5 ? new Color(181, 236, 255) : BLUE, strength));
                circle(g, x, y, (0.5 + d[2] * 0.9) * 2 + shine);
            }
            g.dispose();
            frames.add(image);
        }
        saveGif(frames, "portrait.gif");
    }

    // ---------- GIF 2: the initials with a spinning ring ----------
    static void makeInitials() throws Exception {
        java.util.List<BufferedImage> frames = new ArrayList<>();
        Font font = new Font("SansSerif", Font.BOLD, 210);

        for (int i = 0; i < FRAMES; i++) {
            BufferedImage image = blank();
            Graphics2D g = pen(image);

            double head = (i * 2.0 / FRAMES) % 1;
            for (int k = 0; k < 90; k++) {
                double q = k / 90.0;
                double tail = (head - q + 1) % 1;
                double strength = Math.max(0.15, 1 - tail * 2);
                g.setColor(mix(BG, BLUE, strength));
                circle(g, 260 + 228 * Math.cos(q * 2 * Math.PI),
                          260 + 228 * Math.sin(q * 2 * Math.PI), 3 + 2 * strength);
            }

            // the shape of the letters KP
            var letters = font.createGlyphVector(g.getFontRenderContext(), "KP");
            Rectangle2D box = letters.getVisualBounds();
            Shape shape = letters.getOutline((float) (260 - box.getCenterX()),
                                             (float) (260 - box.getCenterY()));
            g.setClip(shape);                          // draw only inside KP
            double band = ((i * 2.0 / FRAMES) % 1) * 900 - 120;
            for (int y = 0; y < 520; y += 10) {
                for (int x = 0; x < 520; x += 10) {
                    double shine = Math.max(0, 1 - Math.abs(x + y * 0.3 - band) / 60);
                    g.setColor(mix(BLUE, Color.WHITE, shine));
                    circle(g, x + 5, y + 5, 4.5);
                }
            }
            g.dispose();
            frames.add(image);
        }
        saveGif(frames, "initials.gif");
    }

    // ---------- small helper methods ----------
    static double light(BufferedImage image, int x, int y) {
        Color c = new Color(image.getRGB(x, y));
        return 0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue();
    }

    static BufferedImage blank() {
        BufferedImage image = new BufferedImage(520, 520, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(BG);
        g.fillRect(0, 0, 520, 520);
        g.dispose();
        return image;
    }

    static Graphics2D pen(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return g;
    }

    static void circle(Graphics2D g, double x, double y, double r) {
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
    }

    static Color mix(Color a, Color b, double t) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                         (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                         (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    // Join the pictures into one moving GIF
    static void saveGif(java.util.List<BufferedImage> frames, String name) throws Exception {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("gif").next();
        new File(name).delete();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(new File(name))) {
            writer.setOutput(out);
            writer.prepareWriteSequence(null);
            for (BufferedImage big : frames) {
                BufferedImage frame = new BufferedImage(260, 260, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = frame.createGraphics();
                g.drawImage(big.getScaledInstance(260, 260, Image.SCALE_SMOOTH), 0, 0, null);
                g.dispose();

                var type = new ImageTypeSpecifier(frame);
                var meta = writer.getDefaultImageMetadata(type, null);
                String format = meta.getNativeMetadataFormatName();
                IIOMetadataNode root = (IIOMetadataNode) meta.getAsTree(format);

                IIOMetadataNode timing = new IIOMetadataNode("GraphicControlExtension");
                timing.setAttribute("disposalMethod", "none");
                timing.setAttribute("userInputFlag", "FALSE");
                timing.setAttribute("transparentColorFlag", "FALSE");
                timing.setAttribute("transparentColorIndex", "0");
                timing.setAttribute("delayTime", "8");
                root.appendChild(timing);

                IIOMetadataNode list = new IIOMetadataNode("ApplicationExtensions");
                IIOMetadataNode loop = new IIOMetadataNode("ApplicationExtension");
                loop.setAttribute("applicationID", "NETSCAPE");
                loop.setAttribute("authenticationCode", "2.0");
                loop.setUserObject(new byte[]{1, 0, 0});   // repeat forever
                list.appendChild(loop);
                root.appendChild(list);

                meta.setFromTree(format, root);
                writer.writeToSequence(new IIOImage(frame, null, meta), null);
            }
            writer.endWriteSequence();
        }
    }
}