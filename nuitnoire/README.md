# Nuit Noire — mod d'horreur pour Minecraft Forge 1.20.1

## Compiler
1. JDK 17 installé.
2. Copier `gradlew`, `gradlew.bat` et le dossier `gradle/` depuis le MDK officiel Forge 1.20.1 (ou lancer `gradle wrapper`).
3. `./gradlew build` → le jar est dans `build/libs/`. Test direct : `./gradlew runClient`.

## Contenu
- **Stalker** : modèle custom long et maigre, yeux rouges lumineux. Observe, suit, puis chasse (variante grottes plus agressive).
- **Sanité** : baisse dans le noir, heartbeat, hallucinations sonores, obscurcissement.
- **Soif et froid** : eau (bouteille d'eau, lait, pastèque...), chaleur près d'un feu/feu de camp/four allumé, armure en cuir = moins de froid. Jamais létal.
- **Maisons abandonnées** : générées dans forêts, taïgas et marais (rares). Lit, lanterne allumée, traînées rouges, coffre avec journaux et fournitures (bandages, lampe torche).
- **Lampe torche** (clic droit), **bandage**, saignement.

## Tester
- `/give @s nuitnoire:flashlight`, `/nuitnoire sanity|thirst|warmth <0-100>`
- `/summon nuitnoire:stalker` ou l'oeuf d'apparition
- `/locate structure nuitnoire:abandoned_house`

## Ambiance visuelle
Les graphismes ultra-réalistes passent par des shaders (Complementary, BSL, Photon...) via Oculus/Embeddium et un pack de textures réalistes.
