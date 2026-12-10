# Notepro — développement

## Compiler

Prérequis : Android SDK (compileSdk 37) et JDK 17.

```bash
./gradlew :app:assembleRelease
```

L'APK signé sort dans `app/build/outputs/apk/release/app-release.apk`.

La signature utilise `keystore/notepro-release.jks` et `keystore/keystore.properties`.
Ce dossier **n'est pas dans le dépôt** : garde-le en lieu sûr.
Sans la même clé, une nouvelle version ne peut pas s'installer par-dessus l'ancienne.

## Publier une nouvelle version

1. Augmenter `versionCode` et `versionName` dans `app/build.gradle.kts`, puis compiler.
2. Remplacer `telechargement/Notepro.apk` (à la main ou avec Pages CMS) et remplir « Nouveautés » dans `contenu/depot.yml`.
3. Pousser : le workflow « Mise à jour du dépôt » lit la version dans l'APK, crée la release `vX.Y.Z` et régénère le README.

## Page du dépôt

`README.md` est **généré** par `.github/scripts/generer_readme.py` à partir de `contenu/depot.yml`.
Ne pas le modifier à la main : passer par [Pages CMS](https://app.pagescms.org/) (configuration dans `.pages.yml`).

## Conserver les données entre les versions

- La base Room est versionnée et son schéma exporté dans `app/schemas/`.
- Chaque changement de tables passe par une **migration** (`AutoMigration` dans `data/Database.kt`), jamais par une réinitialisation.
- Une nouvelle colonne a toujours une valeur par défaut (`@ColumnInfo(defaultValue = …)`).

## Structure

| Dossier | Contenu |
|---|---|
| `app/src/main/java/fr/notepro/app/data` | Base de données (Room), modèles, données d'exemple, export / import |
| `app/src/main/java/fr/notepro/app/ui/screens` | Écrans élève (accueil, emploi du temps, notes…) |
| `app/src/main/java/fr/notepro/app/ui/admin` | Écrans de personnalisation |
| `app/src/main/java/fr/notepro/app/widget` | Widgets de l'écran d'accueil |
| `app/src/main/java/fr/notepro/app/ui/theme` | Couleurs sombre / clair, police Montserrat |
| `app/schemas` | Historique du schéma de la base, pour les migrations |
