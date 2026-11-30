# Shardfall

Shardfall is a pixel art game purely coded in Java.

In this game you have to explore the forest and find all the missing shards of the music disk before the time runs out.

![Shardfall title screen](docs/title-screen.png)

![Gameplay: the knight exploring the swamp near the altar](docs/gameplay-altar.png)

## Credits

- Author: EliA437
- Music: EliA437
- Tile art: [Dark Swamp Pack](https://hypnobius.itch.io/dark-swamp-pack) by [Hypnobius](https://hypnobius.itch.io)
- Player character (Knight): by Pixel-boy
- Font: [Press Start 2P](https://fonts.google.com/specimen/Press+Start+2P) by CodeMan38 (SIL Open Font License)

## Setup

Requires JDK 17 or newer.

```bash
git clone https://github.com/EliA437/shardfall
cd shardfall
./run.sh
```

If you get a permission error, run `chmod +x run.sh` or use `bash run.sh`.

To compile and run manually:

```bash
javac -d out $(find src -name "*.java")
java -cp "out:." src.main.Main
```

## Directory Map

```
shardfall/
├── run.sh              # compiles and launches the game
├── out/                # compiled .class files
└── src/
    ├── main/           # entry point, game panel, menus, key input, sound
    ├── entity/         # player and base entity
    ├── tile/           # tile and map handling
    ├── buttons/        # menu buttons
    ├── extras/         # helper tools
    └── res/            # assets
        ├── player/     # knight sprites
        ├── tiles/      # tile images
        ├── ui/         # menu backgrounds
        ├── sound/      # music
        └── maps/       # map files
```
