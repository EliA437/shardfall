package src.tile;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import javax.imageio.ImageIO;

import src.main.GamePanel;

public class TileManager {
    GamePanel gp;
    Tile[] tile;
    int mapTileNum[][];

    public TileManager(GamePanel gp) {
        this.gp = gp;
                mapTileNum = new int[gp.maxWorldCol][gp.maxWorldRow];
        getTileImage();
        loadMap("/src/res/maps/tilemap.txt"); // normal map
        //loadMap("/random_map.txt"); // random map
    }

    // load images here

    // Tile ID layout (the number used in the map files):
    //   0-53    grass          (res/tiles/grass/<id>.png)
    //   54-107  overlay        (res/tiles/overlay/<id>.png, drawn on top of plain grass)
    //   108-157 water          (res/tiles/water/<id>.png, animated via water_anim/<id>_frame0-2.png)
    //   158-166 props          (res/tiles/props/prop_00-08.png, drawn on grass, bottom-left anchored)
    //   167-170 altar          (res/tiles/altar/Altar0-3.png, drawn on grass, bottom-left anchored)
    public static final int GRASS_START = 0, GRASS_COUNT = 54;
    public static final int OVERLAY_START = 54, OVERLAY_COUNT = 54;
    public static final int WATER_START = 108, WATER_COUNT = 50;
    public static final int PROP_START = 158, PROP_COUNT = 9;
    public static final int ALTAR_START = 167, ALTAR_COUNT = 4;
    public static final int TOTAL_TILES = ALTAR_START + ALTAR_COUNT;
    static final int WATER_FRAMES = 3;

    BufferedImage[][] waterFrames = new BufferedImage[TOTAL_TILES][];
    int animCounter = 0;
    int animFrame = 0;
    int altarFrame = 0;

    private BufferedImage load(String path) {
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

    private static boolean hasTransparency(BufferedImage img) {
        if (img == null) {
            return false;
        }
        for (int x = 0; x < img.getWidth(); x++) {
            for (int y = 0; y < img.getHeight(); y++) {
                if ((img.getRGB(x, y) >>> 24) != 255) {
                    return true;
                }
            }
        }
        return false;
    }

    public void getTileImage() {
        tile = new Tile[TOTAL_TILES];
        for (int i = 0; i < TOTAL_TILES; i++) {
            tile[i] = new Tile();
        }

        for (int i = GRASS_START; i < GRASS_START + GRASS_COUNT; i++) {
            tile[i].image = load("/src/res/tiles/grass/" + i + ".png");
            tile[i].overlay = hasTransparency(tile[i].image); // partial tiles get base grass underneath
        }
        for (int i = OVERLAY_START; i < OVERLAY_START + OVERLAY_COUNT; i++) {
            tile[i].image = load("/src/res/tiles/overlay/" + i + ".png");
            tile[i].overlay = true;
        }
        for (int i = WATER_START; i < WATER_START + WATER_COUNT; i++) {
            tile[i].image = load("/src/res/tiles/water/" + i + ".png");
            waterFrames[i] = new BufferedImage[WATER_FRAMES];
            for (int f = 0; f < WATER_FRAMES; f++) {
                waterFrames[i][f] = load("/src/res/tiles/water_anim/" + i + "_frame" + f + ".png");
            }
        }
        for (int i = 0; i < PROP_COUNT; i++) {
            Tile t = tile[PROP_START + i];
            t.image = load("/src/res/tiles/props/prop_0" + i + ".png");
            t.overlay = true;
            t.sprite = true;
        }
        for (int i = 0; i < ALTAR_COUNT; i++) {
            Tile t = tile[ALTAR_START + i];
            t.image = load("/src/res/tiles/altar/Altar" + i + ".png");
            t.overlay = true;
            t.sprite = true;
        }
    }

    // advance water animation; call once per game update
    public void update() {
        animCounter++;
        if (animCounter > 20) { // lower = faster
            animCounter = 0;
            animFrame = (animFrame + 1) % WATER_FRAMES;
            altarFrame = (altarFrame + 1) % ALTAR_COUNT;
        }
    }

    // loads the text file for map into a 2D array

    public void loadMap(String filePath) {

        try {
            InputStream is = getClass().getResourceAsStream(filePath);
            if (is == null) { // Check if the file was found
                throw new FileNotFoundException("Error: tilemap.txt not found!");
            }

            BufferedReader br = new BufferedReader(new InputStreamReader(is));
            int col = 0;
            int row = 0;

            while (col < gp.maxWorldCol && row < gp.maxWorldRow) {
                String line = br.readLine();
                while (col < gp.maxWorldCol) {
                    String[] numbers = line.split(" "); // split by spaces

                    if (numbers.length < gp.maxWorldCol) {
                        throw new IllegalArgumentException(
                                "Error: Insufficient numbers in line. Expected: " + gp.maxWorldCol + ", Found: "
                                        + numbers.length);
                    }

                    int num = Integer.parseInt(numbers[col]); // converts string into an integer
                    mapTileNum[col][row] = num; // store in map array
                    col++;
                }
                col = 0;
                row++;
            }
            br.close();
        } catch (FileNotFoundException e) {
            System.err.println(e.getMessage()); // Print specific error message for missing file
        } catch (Exception e) {
            e.printStackTrace(); // Print stack trace for other errors
        }
    }

    // iterates through 2D array and draws it

    public void draw(Graphics g2) {

        for (int worldRow = 0; worldRow < gp.maxWorldRow; worldRow++) {
            for (int worldCol = 0; worldCol < gp.maxWorldCol; worldCol++) {
                int tileNum = mapTileNum[worldCol][worldRow];

                int worldX = worldCol * gp.tileSize;
                int worldY = worldRow * gp.tileSize;
                int screenX = worldX - gp.player.worldX + gp.player.screenX;
                int screenY = worldY - gp.player.worldY + gp.player.screenY;

                if (screenX + gp.tileSize > 0 && screenX < gp.screenWidth &&
                        screenY + gp.tileSize > 0 && screenY < gp.screenHeight) {
                    if (tileNum < 0 || tileNum >= tile.length) {
                        tileNum = 0;
                    }
                    Tile t = tile[tileNum];
                    if (t.overlay && tile[0].image != null) { // base grass underneath
                        g2.drawImage(tile[0].image, screenX, screenY, gp.tileSize, gp.tileSize, null);
                    }
                    BufferedImage img = t.image;
                    if (waterFrames[tileNum] != null && waterFrames[tileNum][animFrame] != null) {
                        img = waterFrames[tileNum][animFrame];
                    }
                    if (img == null) {
                        continue;
                    }
                    if (t.sprite) { // non-16px art: scale by same factor, anchor bottom-left of the tile
                        int w = img.getWidth() * gp.tileSize / 16;
                        int h = img.getHeight() * gp.tileSize / 16;
                        g2.drawImage(img, screenX, screenY + gp.tileSize - h, w, h, null);
                    } else {
                        g2.drawImage(img, screenX, screenY, gp.tileSize, gp.tileSize, null);
                    }
                }
            }
        }

        drawAltar(g2);
    }

    // altar sits at the center of the map, bottom edge on the center tile's bottom, horizontally centered
    private void drawAltar(Graphics g2) {
        BufferedImage img = tile[ALTAR_START + altarFrame].image;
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
