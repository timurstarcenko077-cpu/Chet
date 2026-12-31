Wrench: Fabric client mod for Minecraft Java 1.21.11

BUILD (needs JDK 21 and Gradle 9, https://adoptium.net and https://gradle.org/install)
  1. Open a terminal in this folder.
  2. Run:  gradle build
  3. The mod is build/libs/wrench-1.0.0.jar
  (A ready-made build is also produced by GitHub Actions: Actions tab, artifact "wrench-jar".)

INSTALL
  Put wrench-1.0.0.jar and Fabric API for 1.21.11 (modrinth.com/mod/fabric-api) into .minecraft/mods
  Launch the Fabric 1.21.11 profile. In a world press Right Shift for the menu.

KEYS (default)  R KillAura, V ESP, H TargetHUD, G Fly.  Middle click a module in the menu to rebind.
FRIENDS         chat: .friend add <name> / remove <name> / list / clear
FILES           settings and profiles are saved in .minecraft/config/wrench/

Layout: all Java files are in this folder (flat); build.gradle is set up for that.
Versions in gradle.properties come from a web search and are not verified by a build here.
If the build fails, send the error text to the author.
