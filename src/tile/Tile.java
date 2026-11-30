package src.tile;

import java.awt.image.BufferedImage;

public class Tile {
    public BufferedImage image;
    public boolean collision = false;
    public boolean overlay = false; // draw base grass beneath
    public boolean sprite = false;  // non-16px art, drawn at native size scaled
    public int tileCounter = 0;
    public int tileNumber = 1;
}
