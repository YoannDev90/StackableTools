# StackableTools

[![Fabric API](https://img.shields.io/badge/Loader-Fabric-orange.svg?style=for-the-badge)](https://fabricmc.net/)
[![License](https://img.shields.io/badge/License-CC0_1.0-green.svg?style=for-the-badge)](https://github.com/yoanndev90/StackableTools/blob/master/LICENSE)
[![GitHub Release](https://img.shields.io/github/v/release/YoannDev90/StackableTools?style=for-the-badge)](https://github.com/yoanndev90/StackableTools/releases)
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/KrqAq3Cj?logo=modrinth&style=for-the-badge)](https://modrinth.com/mod/stackabletools)
[![CurseForge Downloads](https://img.shields.io/curseforge/dt/1356234?logo=curseforge&style=for-the-badge)](https://www.curseforge.com/minecraft/mc-mods/stackabletools)
[![Used in 0 modpacks on Modpack Index](https://www.modpackindex.com/badge/mod/87191/stackabletools/modpacks.svg?style=large)](https://www.modpackindex.com/modpacks?mods[]=87191)
[![Supports Minecraft 1.20 – 26.3](https://www.modpackindex.com/badge/mod/87191/stackabletools/version.svg?style=large)](https://www.modpackindex.com/modpacks?mods[]=87191)
[![Updated 4mo ago](https://www.modpackindex.com/badge/mod/87191/stackabletools/updated.svg?style=large)](https://www.modpackindex.com/modpacks?mods[]=87191)


---

- 🇫🇷 Français : [README_FR.md](README_FR.md)
- 🇬🇧 English : this file

**StackableTools** is a powerful Minecraft Fabric mod rewritten in Kotlin that makes tools stackable, revolutionizing your inventory management without breaking the game's balance.

## Download Links
| Platform       | Link                                                                                  |
| :------------- | :------------------------------------------------------------------------------------ |
| **CurseForge** | [Download on CurseForge](https://www.curseforge.com/minecraft/mc-mods/stackabletools) |
| **Modrinth**   | [Download on Modrinth](https://modrinth.com/mod/stackabletools)                       |

## Version Support
| Version | Supported | Supported + Fully Tested |
| :------ | :---------------------- | :----------------------- |
| 1.20 – 1.20.6 | ✅ | ❌ |
| 1.21.0 – 1.21.3 | ✅ | ❌ |
| 1.21.4 | ✅ | ✅ |
| 1.21.5 – 1.21.11 | ✅ | ❌ |
| 26.1 – 26.3 | ✅ | ❌ |

Automated server game tests run in CI for 1.20–1.21.11 (see `.github/workflows/gametest.yml`); 26.x is build-only.

## Main Features
- **Stackable Tools**: Swords, pickaxes, shovels, axes, and more are now stackable!
- **Potions Support**: Stack your potions (up to 16 by default).
- **Durability Isolation**: Only the item you are using takes damage. The rest of the stack stays pristine!
- **Fully Configurable**: Fine-tune stack sizes for each category (Tools, Potions, Enchants).
- **Mending Compatible**: Works perfectly with Mending and Unbreaking.
- **Smart Insertion**: Picked-up items will automatically merge into existing stacks.

## Installation (User)
1.  Download the latest `.jar` from the [Releases](https://github.com/yoanndev90/StackableTools/releases) page.
2.  Install **Fabric Loader** and **Fabric API**.
3.  Place the `.jar` in your `mods/` folder.

## License
CC0 1.0 Universal. See [LICENSE](LICENSE) for details.
