Wrench: Fabric client mod for Minecraft Java 1.21.11

BUILD (JDK 21 and Gradle 9: https://adoptium.net, https://gradle.org/install)
  gradle build      ->  build/libs/wrench-1.0.0.jar
  (GitHub Actions builds it too: Actions tab, artifact "wrench-jar".)

INSTALL
  Put wrench-1.0.0.jar and Fabric API for 1.21.11 (modrinth.com/mod/fabric-api) into .minecraft/mods.
  Fabric 1.21.11 profile. In a world press Right Shift for the menu.

KEYS (default)  R KillAura, V ESP, H TargetHUD, G Fly. Middle click a module in the menu to rebind.
FRIENDS         chat: .friend add <name> / remove <name> / list / clear
ALT MANAGER     button on the main menu under Options/Quit and in the server list (offline nicknames only)
FILES           .minecraft/config/wrench/ (profiles per server, friends.txt, alts.txt)

All Java files are in this folder (flat); build.gradle is set up for that.
Versions in gradle.properties come from a web search and were not verified by a build here.

HUD EDITOR (chat)
  .hud edit       -> show a preview and drag it with the left mouse button
  .hud done       -> finish editing; X/Y offsets are stored in the active profile
  .hud scale 1.0 -> set HUD scale (0.5..1.5)
  .hud distance on/off; .hud items on/off
  .hud anchor crosshair/left/bottom
  .hud range 3.2 -> KillAura attack reach in blocks/metres
  .hud aimrange 4.5 -> rotation acquisition reach
  .hud help       -> command list
Rotation modes: Off, Instant, Linear, Smooth, Humanized, Cubic, Ease, Snap.
