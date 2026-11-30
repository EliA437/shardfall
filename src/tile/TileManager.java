package src.tile;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import src.main.GamePanel;

/**
 * Loads a Tiled .tmx map (CSV-encoded layers, external .tsx tilesets) and draws it.
 * Workflow: paint in Tiled -> Cmd+S -> run the game. No export step.
 */
public class TileManager {
    static final String MAP_PATH = "/src/res/maps/shardfall-map.tmx";

    static final long FLIP_H = 0x80000000L, FLIP_V = 0x40000000L, FLIP_D = 0x20000000L;
    static final long GID_MASK = 0x0FFFFFFFL;

    // Water sheet: 3 animation frames side by side, each 6 cols wide (18 cols total).
    static final String WATER_SHEET = "WaterAnimation.png";
    static final int WATER_FRAME_COLS = 6;
    static final int[] WATER_CYCLE = {0, 1, 2, 1};
    static final int WATER_FRAME_MS = 200;

    static final int ALTAR_COUNT = 4;

    static class Tileset {
        int firstGid, columns, tileCount;
        boolean animatedWater;
        BufferedImage[] tiles;
    }

    GamePanel gp;
    List<Tileset> tilesets = new ArrayList<>();
    List<long[][]> layers = new ArrayList<>(); // [col][row] raw cell values (gid + flip flags), drawn in order
    BufferedImage[] altar = new BufferedImage[ALTAR_COUNT];
    int animCounter = 0;
    int altarFrame = 0;

    public TileManager(GamePanel gp) {
        this.gp = gp;
        loadMap(MAP_PATH);
        for (int i = 0; i < ALTAR_COUNT; i++) {
            altar[i] = loadImage("/src/res/tiles/altar/Altar" + i + ".png");
        }
    }

    private BufferedImage loadImage(String path) {
        try (InputStream is = getClass().getResourceAsStream(path)) {
            if (is == null) {
                System.err.println("Missing image: " + path);
                return null;
            }
            return ImageIO.read(is);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private Document loadXml(String path) throws Exception {
        try (InputStream is = getClass().getResourceAsStream(path)) {
            if (is == null) {
                throw new IOException("Missing file: " + path);
            }
            return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(is);
        }
    }

    /** Resolves a path relative to the directory of baseFile ("a/b/c.tmx" + "../x.png" -> "a/x.png"). */
    private static String resolve(String baseFile, String relative) {
        List<String> parts = new ArrayList<>();
        String dir = baseFile.substring(0, baseFile.lastIndexOf('/'));
        for (String p : (dir + "/" + relative).split("/")) {
            if (p.isEmpty() || p.equals(".")) {
                continue;
            }
            if (p.equals("..")) {
                if (!parts.isEmpty()) parts.remove(parts.size() - 1);
            } else {
                parts.add(p);
            }
        }
        return "/" + String.join("/", parts);
    }

    public void loadMap(String tmxPath) {
        tilesets.clear();
        layers.clear();
        try {
            Element map = loadXml(tmxPath).getDocumentElement();

            NodeList tsNodes = map.getElementsByTagName("tileset");
            for (int i = 0; i < tsNodes.getLength(); i++) {
                Element ref = (Element) tsNodes.item(i);
                String tsxPath = resolve(tmxPath, ref.getAttribute("source"));
                Element tsx = loadXml(tsxPath).getDocumentElement();
                Element img = (Element) tsx.getElementsByTagName("image").item(0);

                Tileset ts = new Tileset();
                ts.firstGid = Integer.parseInt(ref.getAttribute("firstgid"));
                ts.columns = Integer.parseInt(tsx.getAttribute("columns"));
                ts.tileCount = Integer.parseInt(tsx.getAttribute("tilecount"));
                int tw = Integer.parseInt(tsx.getAttribute("tilewidth"));
                int th = Integer.parseInt(tsx.getAttribute("tileheight"));
                String source = img.getAttribute("source");
                ts.animatedWater = source.endsWith(WATER_SHEET);

                ts.tiles = new BufferedImage[ts.tileCount];
                BufferedImage sheet = loadImage(resolve(tsxPath, source));
                if (sheet != null) {
                    for (int t = 0; t < ts.tileCount; t++) {
                        ts.tiles[t] = sheet.getSubimage((t % ts.columns) * tw, (t / ts.columns) * th, tw, th);
                    }
                }
                tilesets.add(ts);
            }
            tilesets.sort((a, b) -> a.firstGid - b.firstGid);

            NodeList layerNodes = map.getElementsByTagName("layer");
            for (int i = 0; i < layerNodes.getLength(); i++) {
                Element layer = (Element) layerNodes.item(i);
                if ("0".equals(layer.getAttribute("visible"))) {
                    continue; // hidden in Tiled -> hidden in game
                }
                int w = Integer.parseInt(layer.getAttribute("width"));
                Element data = (Element) layer.getElementsByTagName("data").item(0);
                if (!"csv".equals(data.getAttribute("encoding"))) {
                    System.err.println("Layer '" + layer.getAttribute("name") + "' is not CSV-encoded; skipping");
                    continue;
                }
                long[][] cells = new long[gp.maxWorldCol][gp.maxWorldRow];
                String[] values = data.getTextContent().trim().split("\\s*,\\s*");
                for (int k = 0; k < values.length; k++) {
                    int col = k % w, row = k / w;
                    if (col < gp.maxWorldCol && row < gp.maxWorldRow && !values[k].isEmpty()) {
                        cells[col][row] = Long.parseLong(values[k].trim());
                    }
                }
                layers.add(cells);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // advance altar animation; call once per game update (water is time-based)
    public void update() {
        animCounter++;
        if (animCounter > 20) { // lower = faster
            animCounter = 0;
            altarFrame = (altarFrame + 1) % ALTAR_COUNT;
        }
    }

    private Tileset tilesetFor(int gid) {
        Tileset found = null;
        for (Tileset ts : tilesets) {
            if (ts.firstGid <= gid) found = ts; // sorted: keep the largest firstgid <= gid
        }
        return found;
    }

    BufferedImage imageFor(int gid, int waterFrame) {
        Tileset ts = tilesetFor(gid);
        if (ts == null) {
            return null;
        }
        int local = gid - ts.firstGid;
        if (ts.animatedWater) {
            int row = local / ts.columns;
            int base = (local % ts.columns) % WATER_FRAME_COLS;
            local = row * ts.columns + base + waterFrame * WATER_FRAME_COLS;
        }
        return local >= 0 && local < ts.tiles.length ? ts.tiles[local] : null;
    }

    // iterates through every layer and draws the visible tiles

    public void draw(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        int size = gp.tileSize;
        int waterFrame = WATER_CYCLE[(int) ((System.currentTimeMillis() / WATER_FRAME_MS) % WATER_CYCLE.length)];

        for (long[][] cells : layers) {
            for (int worldRow = 0; worldRow < gp.maxWorldRow; worldRow++) {
                for (int worldCol = 0; worldCol < gp.maxWorldCol; worldCol++) {
                    long raw = cells[worldCol][worldRow];
                    if (raw == 0) {
                        continue; // empty
                    }
                    int screenX = worldCol * size - gp.player.worldX + gp.player.screenX;
                    int screenY = worldRow * size - gp.player.worldY + gp.player.screenY;
                    if (screenX + size <= 0 || screenX >= gp.screenWidth
                            || screenY + size <= 0 || screenY >= gp.screenHeight) {
                        continue;
                    }
                    BufferedImage img = imageFor((int) (raw & GID_MASK), waterFrame);
                    if (img == null) {
                        continue;
                    }
                    boolean h = (raw & FLIP_H) != 0, v = (raw & FLIP_V) != 0, d = (raw & FLIP_D) != 0;
                    if (!h && !v && !d) {
                        g2.drawImage(img, screenX, screenY, size, size, null);
                        continue;
                    }
                    AffineTransform saved = g2.getTransform();
                    g2.translate(screenX + size / 2.0, screenY + size / 2.0);
                    if (v) g2.scale(1, -1);
                    if (h) g2.scale(-1, 1);
                    if (d) g2.transform(new AffineTransform(0, 1, 1, 0, 0, 0));
                    g2.drawImage(img, -size / 2, -size / 2, size, size, null);
                    g2.setTransform(saved);
                }
            }
        }

        drawAltar(g2);
    }

    // altar sits at the center of the map, bottom edge on the center tile's bottom, horizontally centered
    private void drawAltar(Graphics g2) {
        BufferedImage img = altar[altarFrame];
        if (img == null) {
            return;
        }
        int w = img.getWidth() * gp.tileSize / 16;
        int h = img.getHeight() * gp.tileSize / 16;
        int worldX = (gp.maxWorldCol / 2) * gp.tileSize + gp.tileSize / 2 - w / 2;
        int worldY = (gp.maxWorldRow / 2 + 1) * gp.tileSize - h;
        int screenX = worldX - gp.player.worldX + gp.player.screenX;
        int screenY = worldY - gp.player.worldY + gp.player.screenY;
        if (screenX + w > 0 && screenX < gp.screenWidth && screenY + h > 0 && screenY < gp.screenHeight) {
            g2.drawImage(img, screenX, screenY, w, h, null);
        }
    }
}
