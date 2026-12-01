CIUDAD OLVIDO SENIOR HIGH SCHOOL - assets (everything is in this one flat folder, no sub-folders)

tile_*                 seamless 160x180 hallway segment. Repeat every 160px. Order: tile_back -> your character -> tile_front -> lamp glow -> snow.
                       *_TINTED = with the night-blue tint baked in. preview_* = 3 tiles in a row.
lamps_lamp_flicker_*   4 lantern brightness frames (0 dim .. 3 bright). lamps_lamp_glow_* = glow overlays.
figure_right_* / figure_left_*   black figure, SIDE view: idle_0-1, walk_0-3 (32x40, transparent). figure_sheet_* = sprite sheets.
figure_front_*         black figure facing the screen, 2 idle frames.
snow_frame_00..59      transparent snow loop, 480x180, 15 fps. snow_loop.gif, snow_sheet_10x6.png.
ciudad-olvido-park.html  playable map | game.js  game logic (DIALOGUE=false) | hallway-repeatable.js  drawing code | snow-scene.html  snow layer with a slot for your character.
Scale pixel art with nearest-neighbour.
