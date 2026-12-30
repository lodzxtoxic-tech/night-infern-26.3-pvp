# NIGHT INFERNO PvP Client (Minecraft Java 26.3, Fabric, client-side)

**Status: source only. It has NOT been compiled or run in Minecraft yet.**

## Build the JAR
GitHub (no local setup): create a repository, upload everything in this folder including the hidden
`.github` folder (Ctrl+H shows it on Linux), open Actions > build (Run workflow if it did not start),
then download the `nightinferno-jar` artifact.

Local: install JDK 25, then `./gradlew build` (Windows: `gradlew.bat build`). JAR is in `build/libs/`
(use the one without `-sources`).

If the build fails, copy the lines containing `error:` from the log and send them back.

## Install
Install Fabric Loader for 26.3, put the JAR and Fabric API (0.170.0+26.3 or newer for 26.3) in `mods/`.
Sodium is recommended for real FPS gains.

## Keys (rebind in Options > Controls; vanilla marks conflicts in red)
| Key | Action |
|---|---|
| Right Shift | Menu |
| F6 | Cycle FPS profile |
| F7 | Target HUD |
| F8 | PvP HUD |
| F9 | Keystrokes |
| F10 | Minimal HUD (FPS and target only) |

Config: `config/nightinferno.json` (any hex colour, including health colours, can be set here as a decimal number).
Each PvP mode keeps its own layout, crosshair, hit settings, toggles and FPS profile.
Every mode starts with the same defaults; you tune each one.

## Compatibility report
| Item | Source |
|---|---|
| Minecraft 26.3, Java 25, Loader 0.20.1, Loom 1.20-SNAPSHOT, Fabric API 0.170.0+26.3 | Fabric example mod, branch 26.3 |
| HUD, key mapping, tick, attack and disconnect APIs | Fabric API source, branch 26.3 |
| Some Minecraft method names (options, player, items, effects) | From prior knowledge: the compile is the check |

No mixins. Loom is a SNAPSHOT version, so later builds may differ.

## Testing report
| Test | Result |
|---|---|
| World-to-screen maths (ahead, side, above, behind, rotated) | Passed |
| JSON metadata parses | Passed |
| Java parse check | No syntax errors reported; types NOT checked (no Minecraft jar) |
| Compile, single-player, multiplayer, low-end PC, resize, respawn, reconnect, saving | NOT TESTED |
| FPS | No measurements |

## Limits
- FPS profiles change vanilla video settings only (render/simulation/entity distance, shadows, particles,
  clouds). OFF (default) restores what you had. The renderer is not patched and animations are not reduced.
- Particle settings come with the FPS profile; there is no separate per-mode particle switch.
- Health shows only for players you can see (no invisible players, nothing through walls), first person only.
  Labels may sit slightly off while sprinting (FOV change). Some servers hide or fake health.
- Hit/combo/crit are estimates: another player's hit just after your swing can count as yours.
- Menu colours are preset cycles. The only animation is the menu title fade.

## Server rules
It sends no packets and does not change combat. Some servers still ban health indicators, armour or
distance readouts. Read the server's rules, or turn those off.
