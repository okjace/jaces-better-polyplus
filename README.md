# Jace's Better PolyPlus

A Fabric mod for [OneClient](https://polyfrost.org) that brings the PolyPlus lobby to every menu. This is a fan-made add-on. It isn't made or endorsed by Polyfrost or Mojang.

## Download

| Minecraft | Download |
| --- | --- |
| 26.4.1 | [jaces-better-polyplus-1.0.0+26.4.jar](https://github.com/okjace/jaces-better-polyplus/releases/download/v1.0.0/jaces-better-polyplus-1.0.0%2B26.4.jar) |
| 26.3 | [jaces-better-polyplus-1.0.0+26.3.jar](https://github.com/okjace/jaces-better-polyplus/releases/download/v1.0.0/jaces-better-polyplus-1.0.0%2B26.3.jar) |
| 26.2 | [jaces-better-polyplus-1.0.0+26.2.jar](https://github.com/okjace/jaces-better-polyplus/releases/download/v1.0.0/jaces-better-polyplus-1.0.0%2B26.2.jar) |
| 26.1.2 | [jaces-better-polyplus-1.0.0+26.1.jar](https://github.com/okjace/jaces-better-polyplus/releases/download/v1.0.0/jaces-better-polyplus-1.0.0%2B26.1.jar) |
| 1.21.11 | [jaces-better-polyplus-1.0.0+1.21.11.jar](https://github.com/okjace/jaces-better-polyplus/releases/download/v1.0.0/jaces-better-polyplus-1.0.0%2B1.21.11.jar) |
| 1.21.1 | [jaces-better-polyplus-1.0.0+1.21.1.jar](https://github.com/okjace/jaces-better-polyplus/releases/download/v1.0.0/jaces-better-polyplus-1.0.0%2B1.21.1.jar) |
| 1.8.9 | [jaces-better-polyplus-1.0.0+1.8.9.jar](https://github.com/okjace/jaces-better-polyplus/releases/download/v1.0.0/jaces-better-polyplus-1.0.0%2B1.8.9.jar) |

## Install

1. Download the file for your Minecraft version. Use only that one.
2. Close Minecraft.
3. Put the file in that version's `mods` folder in OneClient.
4. Start the game from OneClient. Settings are in OneConfig, under Jace's Better PolyPlus.

You need [OneClient](https://polyfrost.org) with PolyPlus 2.8.1 (2.8.0 on Minecraft 1.8.9). OneClient includes the other mods it needs.

## What it does

- **Lobby everywhere:** the lobby's background, music and top bar show in every menu.
- **Pick your buttons:** turn Discord, Mod Menu, notifications, tabs and the other lobby buttons on or off.
- **Dark Polyfrost look:** buttons, hotbar, HUDs, inventories, chat, scoreboard and tooltips match, with a cleaner font.
- **Calls:** call a friend or a group chat from the Social tab, without making a party first.
- **Hosted worlds:** a PolyPlus address to join by, a switch for Bedrock players on your network, and control over who can use WorldEdit.

Every part can be turned off in OneConfig.

## Good to know

- A real call between two accounts, a friend joining a hosted world and a real Bedrock device haven't been tested yet.
- Calls need PolyPlus's servers, and the other person needs this mod too. Without it they get a chat message and a normal party invite.
- Minecraft 1.8.9 has no Bedrock or WorldEdit controls, because Geyser, Floodgate and Fabric WorldEdit don't exist for it.

## Build it yourself

You need Java 25.

```
./gradlew build -Pmc=26.4                       # or 26.3, 26.2, 26.1
cd ports/1.21 && ./gradlew build -Pmc=1.21.11   # or 1.21.1
cd ports/1.8.9 && ./gradlew build
```

The finished files are in each folder's `build/libs`.

## License

[GPL-3.0](LICENSE). The Poppins font is under the [SIL Open Font License](src/main/resources/META-INF/licenses/Poppins-OFL.txt).
