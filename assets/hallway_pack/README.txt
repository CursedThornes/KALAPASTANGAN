SCHOOL HALLWAY PACK  (top-down, vertical, monochrome pixel art)
================================================================

WHAT'S IN HERE
  assets/hallway/   <- copy this whole folder into your LibGDX "assets" folder
     hallway.png, hallway_flicker1.png, hallway_flicker2.png   180x320 repeating tile (3 light states)
     end_cap.png, end_cap_flicker1.png, end_cap_flicker2.png   180x320 last tile (dead-end wall at the top)
     figure.png      20x29  the black figure (separate sprite, transparent background)
     player.png      20x29  light-grey PLACEHOLDER player (replace with your own)
     shadow.png      14x5   soft shadow to draw under characters
  code/HallwayGame.java   complete working example (camera follow, 9 tiles + end tile, flicker, approach trigger)
  preview/                reference renders + walkthrough_demo.html (open in a browser, arrow keys / WASD)
  source/                 Python generator scripts (optional, only if you want to regenerate the art)

HOW IT FITS TOGETHER
  - One tile = 180 x 320 px. Its bottom edge connects to its own top edge (seamless).
  - The hallway is NORMAL_TILES (9) normal tiles + 1 end tile = 10 sections, stacked upward (y goes up in LibGDX).
  - The end tile is the same hallway with a brick dead-end wall across the top 30 px.
  - The figure is NOT baked into any tile. It stands in the middle of the end tile:
        sprite left x = 80 (centre x = 90), sprite top = 145 px below the top of the end tile.
  - Walkable floor is x = 34..145 inside the tile (walls/lockers/doors are outside that).
    Keep the player's CENTRE x between 42 and 138.
  - Doors, windows and lockers are decoration only (top-down plan view). Nothing opens.

SETUP (LibGDX)
  1. Copy assets/hallway/ into your project's assets folder.
  2. Copy code/HallwayGame.java into core/src/... and set it as your ApplicationAdapter (fix the package name).
  3. Run. Arrow keys / WASD, or touch to walk. Walk up; at the end the player stops in front of the figure and
     onEncounter() fires once.

IMPORTANT (avoids the glitch band you saw)
  - Use Nearest filtering and ClampToEdge wrap. Do NOT use Repeat: the tile is 180x320 (not power-of-two) and
    Repeat on non-power-of-two textures draws garbage on many GPUs / WebGL / Android.
  - Draw whole tiles as normal quads (batch.draw(tex, 0, i*320)). Do not scroll UVs.
  - Snap the camera to whole pixels (MathUtils.round) and use integer scaling (see resize() in the example).
  - Clear the screen every frame.

CHANGING THINGS
  - Hallway length: change NORMAL_TILES.
  - Figure position: change FIGURE_X / FIGURE_FROM_TOP.
  - Flicker: frames 1 and 2 are dimmer light states; swap all tiles at once on a random timer.
  - Scale: the art is native 180x320. Let the viewport scale it up with integer factors (x2, x3, x4).
  - Your own player sprite: replace player.png and adjust PLAYER_W/PLAYER_H.

REGENERATING THE ART (optional)
  source/gen3.py   draws the hallway tiles
  source/fig.py    draws the figure sprite (needs source/ref.txt)
  source/endcap.py draws the end tile, player placeholder and the browser demo
  Needs Python 3 + Pillow + numpy. The scripts write to /mnt/user-data/outputs/ - change the path at the top.
