# Ramlou – projet Android

1. Android Studio → File → Open → dossier `android`.
2. Attendre la synchronisation Gradle.
3. Copier `keystore.properties.example` en `keystore.properties` et y mettre le chemin et les mots de passe de **votre** keystore (celui qui a signé les versions déjà distribuées).
4. Build → Generate App Bundles or APKs → Generate APKs (variante `release`).
   L'APK signé se trouve dans `app/build/outputs/apk/release/app-release.apk`.
   (Build → Generate Signed Bundle / APK fonctionne aussi, avec le même keystore.)

## Mettre à jour l'application

- Remplacer `app/src/main/assets/index.html`.
- Augmenter **versionCode** (184 → 185 → …) et `versionName` dans `app/build.gradle`.
  Un versionCode identique ou plus petit que celui installé fait échouer l'installation.
- **Toujours signer avec le même keystore.** Une clé différente donne
  « Application non installée » sur tous les téléphones qui ont déjà Ramlou.
  Sauvegardez le fichier `.jks` et ses mots de passe : sans eux, plus de mise à jour possible.

## « Application non installée » sur un téléphone

- Une ancienne Ramlou signée avec une autre clé (version de test, autre outil, ancien keystore) est installée :
  la désinstaller, puis installer le nouvel APK.
- Le téléphone a une version plus récente (versionCode plus grand) : désinstaller d'abord.
- Le fichier est incomplet (téléchargement Telegram/WhatsApp interrompu) : le retélécharger.
- Play Protect bloque l'APK : choisir « Installer quand même ».

Les versions de test (bouton Run) s'installent sous `com.ramlou.geo.debug`, à côté de la vraie appli, sans conflit.
