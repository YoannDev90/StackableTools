# StackableTools

[![Fabric API](https://img.shields.io/badge/Loader-Fabric-orange.svg?style=for-the-badge)](https://fabricmc.net/)
[![Licence](https://img.shields.io/badge/License-CC0_1.0-green.svg?style=for-the-badge)](https://github.com/yoanndev90/StackableTools/blob/master/LICENSE)
[![Release GitHub](https://img.shields.io/github/v/release/YoannDev90/StackableTools?style=for-the-badge)](https://github.com/YoannDev90/StackableTools/releases)
[![Téléchargements Modrinth](https://img.shields.io/modrinth/dt/KrqAq3Cj?logo=modrinth&style=for-the-badge)](https://modrinth.com/mod/stackabletools)
[![Téléchargements CurseForge](https://img.shields.io/curseforge/dt/1356234?logo=curseforge&style=for-the-badge)](https://www.curseforge.com/minecraft/mc-mods/stackabletools)



---

- 🇬🇧 English : [README.md](README.md)
- 🇫🇷 Français : ce fichier

**StackableTools** est un puissant mod Minecraft pour Fabric, réécrit en Kotlin, qui rend les outils empilables, révolutionnant la gestion de votre inventaire sans casser l'équilibre du jeu.

## Liens de téléchargement
| Plateforme     | Lien                                                                                      |
| :------------- | :---------------------------------------------------------------------------------------- |
| **CurseForge** | [Télécharger sur CurseForge](https://www.curseforge.com/minecraft/mc-mods/stackabletools) |
| **Modrinth**   | [Télécharger sur Modrinth](https://modrinth.com/mod/stackabletools)                       |

## Support des versions
| Version | Supporté | Supporté + Testé complètement |
| :------ | :------------------ | :--------------------------- |
| 1.20 – 1.20.6 | ✅ | ❌ |
| 1.21.0 – 1.21.3 | ✅ | ❌ |
| 1.21.4 | ✅ | ✅ |
| 1.21.5 – 1.21.11 | ✅ | ❌ |
| 26.1 – 26.3 | ✅ | ❌ |

Les gametests serveur automatisés tournent en CI pour 1.20–1.21.11 (voir `.github/workflows/gametest.yml`) ; les versions 26.x sont validées par build uniquement.

## Fonctionnalités principales
- **Outils empilables** : Épées, pioches, pelles, haches et plus sont désormais empilables !
- **Support des potions** : Empilez vos potions (jusqu'à 16 par défaut).
- **Isolation de la durabilité** : Seul l'objet utilisé subit des dégâts. Le reste de la pile reste intact !
- **Entièrement configurable** : Ajustez la taille des piles pour chaque catégorie (Outils, Potions, Enchantements).
- **Compatible Mending** : Fonctionne parfaitement avec Mending (Raccommodage) et Unbreaking (Solidité).
- **Insertion intelligente** : Les objets ramassés fusionnent automatiquement avec les piles existantes.

## Installation (Utilisateur)
1.  Téléchargez le dernier `.jar` depuis la page des [Releases](https://github.com/yoanndev90/StackableTools/releases).
2.  Installez **Fabric Loader** et **Fabric API**.
3.  Placez le `.jar` dans votre dossier `mods/`.

## Licence
CC0 1.0 Universal. Voir [LICENSE](LICENSE) pour plus de détails.
