# Underworld 0.3.0-alpha.1 (source)

**Status: never compiled against Minecraft and never run in game.** The logic without Minecraft code is compiled and tested;
the rest was only checked against the 1.20.1 name mappings. Expect to fix some errors on the first build or launch.

## Build
- On your PC (JDK 17 installed): in this folder run `gradlew.bat build` (Linux/macOS: `bash gradlew build`).
- Or push this folder to a GitHub repository; the included Action builds it. Download the `underworld-jar` artifact.
- The JAR is `build/libs/underworld-0.3.0-alpha.1.jar`. Do not use the `-sources` JAR.

If the build fails, send the whole error text.

## Play
1. Use a copy of the Midtown map with the earlier start pack applied (the mod checks for its lectern and smoker).
2. Mods folder: Fabric API for 1.20.1 and this JAR. Remove the 0.1.2 JAR.
3. Right-click residents to talk. B (or the lectern/barrel) opens the business screen, the smoker cooks, H hides the HUD.

## Test checklist
Spawn and HUD; a resident turns, gestures and the dialogue opens; Close/History work; skins differ and stay after reload;
customers sit at 10:00–22:00; cook an order and watch cash change; save and reload.

## Included
Gesture controller (greet, talk, explain, nod, shake, happy, angry, nervous, confused, eat), dialogue screen with live
portrait and history, 16 generated skins, HUD, business screen, hire/raise in dialogue, Vic's deliveries, street network
and seating from the real map.

## Partial or missing
- Daily life uses the 0.1.2 schedules. Sitting/eating only for customers; chats are gesture-only; police walk random points.
- No crime system beyond delivery suspicion; no NPC reaction to player actions beyond greetings and rudeness.
- No smartphone, city map, journal or inventory screens. No kitchen mini-game, ingredient items or equipment upgrades.
- Police station, park, warehouse, homes and hideout are assigned street points, not identified buildings.

## Changed from 0.1.2
- `/uw` commands and the flat-city builder are removed. The resident list and `/uw citizen` details have no screen yet.
- New save name (`underworld_manhattan`); 0.1.2 flat-world saves are not carried over.
- `core` was recovered by decompiling your JAR (not your original source: comments and formatting are lost).
  Before changes to the city layout it produced byte-identical saves to 0.1.2 over 20 runs of 14 days.

## Core test
`javac -d out src/main/java/com/underworld/mod/core/*.java test/CoreTest.java && java -cp out CoreTest`
