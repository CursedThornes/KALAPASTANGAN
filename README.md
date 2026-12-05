<div align="center">

<img src="assets/Images/Characters/MARK/Portraits/Mark_blood1.png" alt="Mark" width="220">

<img src="assets/Images/Branding/GameTitle/TRUETITLE.png" alt="KALAPASTANGAN" width="900">

<img src="assets/Images/Branding/GameTitle/SubText.png" alt="" width="620">

**A Java and libGDX narrative horror game**

</div>

> [!WARNING]
> The game includes horror imagery, tense scenes, violence, and boss encounters.

## The story

KALAPASTANGAN follows Mark as he searches for Maria through memories, nightmares,
and the people tied to his past. Every exploration scene brings him closer to the
truth, while every choice can change how a story route ends.

<div align="center">

| Mark | Maria | Austine |
| :---: | :---: | :---: |
| <img src="assets/Images/Characters/MARK/Portraits/Mark_serious.png" alt="Mark" width="220"> | <img src="assets/Images/Characters/MARIA/Sprites/Maria_talking.png" alt="Maria" width="220"> | <img src="assets/Images/Characters/AUSTINE/Sprites/Austine_Angry.png" alt="Austine" width="220"> |

| Luna | Luna's Doll | Basilyo |
| :---: | :---: | :---: |
| <img src="assets/Images/Characters/LUNA/Sprites/Luna_expressionless1.png" alt="Luna" width="220"> | <img src="assets/Images/Characters/LUNA'S DOLL/LunasDoll.png" alt="Luna's Doll" width="220"> | <img src="assets/Images/Characters/BASILYO/Sprites/talking_basilyo.png" alt="Basilyo" width="220"> |

</div>

## Project status

The current playable story reaches the school map and Basilyo's encounter, then
ends with a **To Be Continued** screen and credits. The larger story is unfinished.

## Story route

The current route is:

1. Opening cutscene and wake-up sequence.
2. Bedroom and kitchen exploration.
3. Hallway and Austine's multi-phase encounter.
4. Snowpath and Luna's dialogue and battle.
5. A school map leading to Basilyo's dialogue.
6. To Be Continued screen and credits.

Luna's battle choices affect the good or bad ending dialogue. Both routes continue
Mark's search for Maria.

## Features

- Script-driven dialogue with text effects, timed choices, branching flags, and a
  dialogue log.
- Exploration scenes with keyboard movement and animated character sprites.
- Boss encounters with attack, defend, and character-specific action choices.
- Music-synchronized battle patterns and visual effects.
- Three save slots and persistent audio, text-speed, and input preferences.
- A debug point menu for testing scenes and battle phases.

## Dialogue scripts

Dialogue data lives in `assets/Dialogue/`. The parser reads one instruction per
line; blank lines separate choice groups, and lines beginning with `#` are
comments.

```text
[start]
!chapter FOOL | The Hallway
MARK: I have to find Maria.
: The hallway falls silent.
* Ask what happened. -> ask
* Keep walking. -> leave
```

Labels use `[label]`. Use `SPEAKER: text` for spoken dialogue and `: text` for
narration. Choices use `* text -> label`, and `-> label` jumps directly to a label.
Each script must define a `[start]` label.

Supported script commands include:

- `!chapter CARD | Chapter title` to show a chapter card.
- `!expr expression`, `!shake`, and `!flash` to stage characters and screen effects.
- `!set flag` and `!if flag -> label` for branching flags.
- `!trust character +1`, `!mind character +1`, `!iftrust`, and `!ifmind` for
  character state and comparisons.
- `!timed seconds -> label` followed by a choice group to add a timeout route.
- `!battle pattern` to start a supported battle pattern, and `!end` to finish a
  script.

Dialogue text supports `{shake}`, `{wave}`, `{slow}`, `{red}`, `{gray}`, their
closing tags, and `{wait=0.5}` pauses. See the existing chapter scripts for
complete examples. `:core:test` validates script labels, commands, and chapter
content.

## Code map

- `Main` creates the desktop game and coordinates screen transitions.
- `GameScreen`, `HallwayScreen`, `SnowpathScreen`, and `SchoolMapScreen` implement
  exploration.
- `BossBattleScreen`, `BattleArena`, `BattleChart`, and `LunaLayer` implement
  dialogue presentations and boss encounters.
- `DialogueScript`, `DialogueRunner`, and `RichText` parse and present scripted
  dialogue.
- UI screens in `core/src/main/java/com/java/KALAPASTANGAN/ui/` implement menus,
  settings, chapter cards, cutscenes, warnings, and credits.

## Requirements

- Java Development Kit (JDK) 17 or newer to run the Gradle 9.8 wrapper.
- Git and Git LFS to clone the repository and retrieve large video assets.
- Windows PowerShell for the commands below. On macOS or Linux, use `./gradlew`
  instead of `.\gradlew.bat`.

The game modules target Java 8 bytecode. The available desktop launcher uses
libGDX's LWJGL3 backend.

## Clone and run

Install Git LFS before cloning so the cutscene assets are checked out correctly:

```powershell
git lfs install
git clone https://github.com/CursedThornes/KALAPASTANGAN.git
Set-Location KALAPASTANGAN
git lfs pull
.\gradlew.bat :lwjgl3:run
```

Gradle downloads the wrapper distribution and project dependencies on the first
build. The game starts in a resizable desktop window; **F11** toggles between
windowed and maximized mode.

### Build and test

Run the core unit tests:

```powershell
.\gradlew.bat :core:test
```

Build the desktop JAR:

```powershell
.\gradlew.bat :lwjgl3:jar
```

The JAR is written to
`lwjgl3/build/libs/KALAPASTANGAN-1.0.0.jar`.

## Controls

| Context | Controls |
| --- | --- |
| Menus and choices | Arrow keys or **A/D** to navigate; **Enter**, **Space**, or click to select |
| Dialogue | **Space**, **Enter**, or click to advance; hold **Ctrl** to skip |
| Exploration | **WASD** or arrow keys to move; **Esc** returns to the menu |
| Battle actions | **A/D** or left/right to change selection; number keys select an action; **Enter** or **Space** confirms |
| Window | **F11** toggles windowed/maximized mode |

During Austine's battle, actions are attack, defend, and mercy. Luna's battle uses
attack, defend, and reason.

## Debug tools

Debug controls are enabled by default for development builds:

- Press **U** to open the debug point menu.
- Choose **Basilyo - School map** to start directly at the school map; **B** is a
  shortcut while the debug menu is open.
- **F5-F8** start the available battle phases during a battle.

To disable debug controls, set the game JVM property
`-Dkalapastangan.debug=false`.

## Repository layout

```text
core/       Shared game screens, dialogue, battle systems, and unit tests
lwjgl3/     Desktop launcher, native backend, and packaging tasks
assets/     Runtime images, audio, fonts, maps, dialogue scripts, and videos
gradle/     Gradle wrapper files
```

Gradle generates `assets/assets.txt` from the asset directory when processing
resources. The school map scene loads `assets/school_map_project/output/` directly;
keep both `map_native_noplayer.png` and `meta.json` at that path.

## Saves and settings

The game stores three save slots and user preferences through libGDX's local
Preferences API. Save data and settings are kept on the player's machine and are
not stored in the repository. Audio settings include music, sound effects, and
dialogue voice volume; text speed and battle input mode are also configurable.

The **voice** slider controls dialogue blips, not recorded voice performances.

## Large video assets

`assets/CutScene/FULLCUTSCENE.mp4` is tracked with Git LFS. Install Git LFS before
cloning and use `git lfs pull` if the checkout contains an LFS pointer instead of
the video. The desktop cutscene player uses the project's VP8/WebM video and
separate Ogg audio assets for decoder compatibility. The Windows distributable
omits the unused MP4 to reduce its download size.

## Known limitations and improvement opportunities

- No recorded character voice performances are currently included. The voice
  slider adjusts dialogue blips; the voice asset folders are placeholders.
- The Gradle project currently includes only the shared `core` module and the
  LWJGL3 desktop module. Mobile platform launchers are not configured.
- The story is intentionally incomplete after Basilyo's encounter. Additional
  chapters and the continuation of Mark's search for Maria remain future work.

## Credits

- **Coding:** Andrei
- **Story and documentation:** Irish
- **Art:** Bezalel and X3LVIRAA
- **Music:** FORSAKEN (Austine battle soundtrack)
- **Inspired by:** UNDERTALE and Z.A.T.O.
- **Thanks:** Sir Glenn for guiding the project

Bezalel and X3LVIRAA are separate contributors.
