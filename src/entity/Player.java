package src.entity;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

import src.main.GamePanel;
import src.main.KeyHandler;

public class Player extends Entity {
    GamePanel gp;
    KeyHandler keyH;

    public final int screenX;
    public final int screenY;

    public Player(GamePanel gp,  KeyHandler keyH) {
            this.gp = gp;
            this.keyH = keyH;
            screenX = gp.screenWidth/2 - gp.tileSize/2;
            screenY = gp.screenHeight/2 - gp.tileSize/2;

            // hitbox: the lower half of the sprite (the feet), narrower than a tile
            // so the player can walk through 1-tile gaps and overlap walls slightly from below
            int t = gp.tileSize;
            solidArea = new java.awt.Rectangle(t / 4, t / 2, t / 2, t / 2);

            setDefaultValues();
            getPlayerImage();
    }
    
    public void setDefaultValues() { // default player spawn position
        worldX = gp.tileSize * 23;
        worldY = gp.tileSize * 30;
        speed = 4;
        direction = "down";
    }

    // Knight walk sheet: 4 columns = directions (down, up, left, right), 4 rows = walk frames
    static final String[] DIRECTIONS = {"down", "up", "left", "right"};
    static final int WALK_FRAMES = 4;
    private BufferedImage[][] walk = new BufferedImage[DIRECTIONS.length][WALK_FRAMES]; // [direction][frame]

    public void getPlayerImage() {
        try (InputStream is = getClass().getResourceAsStream("/src/res/player/knight/SeparateAnim/Walk.png")) {
            BufferedImage sheet = ImageIO.read(is);
            for (int d = 0; d < DIRECTIONS.length; d++) {
                for (int f = 0; f < WALK_FRAMES; f++) {
                    walk[d][f] = sheet.getSubimage(d * 16, f * 16, 16, 16);
                }
            }
        } catch (IOException | NullPointerException e) {
            e.printStackTrace();
        }
    }

    public void update() { // called 60 times per second
        if (keyH.upPressed == true || keyH.downPressed == true 
        || keyH.rightPressed == true || keyH.leftPressed == true) {

            // only one direction at a time: prefer the most recently pressed key that is still held
            String move = keyH.lastDirection;
            boolean held = (move.equals("up") && keyH.upPressed) || (move.equals("down") && keyH.downPressed)
                    || (move.equals("left") && keyH.leftPressed) || (move.equals("right") && keyH.rightPressed);
            if (!held) {
                move = keyH.upPressed ? "up" : keyH.downPressed ? "down" : keyH.leftPressed ? "left" : "right";
            }
            direction = move;
            int dx = 0, dy = 0;
            switch (move) {
                case "up": dy = -1; break;
                case "down": dy = 1; break;
                case "left": dx = -1; break;
                case "right": dx = 1; break;
            }
            // step one pixel at a time so the player stops flush against a wall
            for (int i = 0; i < speed; i++) {
                if (!canMoveTo(worldX + dx, worldY + dy)) {
                    break;
                }
                worldX += dx;
                worldY += dy;
            }

            // Used to create walking animation
            spriteCounter++;
            if (spriteCounter > 7) { // Change this to make walking faster or slower
                spriteNumber = (spriteNumber + 1) % WALK_FRAMES;
                spriteCounter = 0;
            }
        }
        
    }

    private boolean hitsSolid(int x, int y) {
        return gp.tile.isAreaSolid(x + solidArea.x, y + solidArea.y, solidArea.width, solidArea.height);
    }

    // blocked if the hitbox would overlap a solid tile; if already stuck inside one
    // (e.g. spawned on water), allow moving so the player can walk out
    private boolean canMoveTo(int x, int y) {
        return !hitsSolid(x, y) || hitsSolid(worldX, worldY);
    }

    public void draw(Graphics g2) {
        int d = java.util.Arrays.asList(DIRECTIONS).indexOf(direction);
        BufferedImage image = walk[d < 0 ? 0 : d][spriteNumber % WALK_FRAMES];

        // Draw the image at the player's position
        g2.drawImage(image, screenX, screenY, gp.tileSize, gp.tileSize, gp);
    }
}
