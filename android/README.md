# Ramlou – projet Android

1. Android Studio → File → Open → dossier `android`.
2. Attendre la synchronisation Gradle.
3. Build → Generate Signed Bundle / APK → APK → créer (ou choisir) un keystore → release.

Pour mettre à jour : remplacer `app/src/main/assets/index.html`, augmenter `versionCode` / `versionName` dans `app/build.gradle`, et **garder le même keystore**.
