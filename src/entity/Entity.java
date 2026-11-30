package src.entity;

import java.awt.Rectangle;

public class Entity {
    public int worldX, worldY;
    public int speed;

    // collision hitbox, relative to (worldX, worldY)
    public Rectangle solidArea = new Rectangle();

    public String direction;

    public int spriteCounter = 0;
    public int spriteNumber = 0; // current walk frame
}
