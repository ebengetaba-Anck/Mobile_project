# Secure Selfie Vault — Documentation Technique

> Application Android de coffre-fort privé pour photos et fichiers sensibles.
> Authentification biométrique forte, chiffrement AES-256-GCM, verrouillage automatique.

---

## Table des matières

1. [Vue d'ensemble](#1-vue-densemble)
2. [Architecture](#2-architecture)
3. [Stack technique](#3-stack-technique)
4. [Structure du projet](#4-structure-du-projet)
5. [Sécurité](#5-sécurité)
6. [Couche Data](#6-couche-data)
7. [Couche Domain](#7-couche-domain)
8. [Couche UI](#8-couche-ui)
9. [Navigation](#9-navigation)
10. [Flux d'authentification](#10-flux-dauthentification)
11. [Chiffrement](#11-chiffrement)
12. [Verrouillage automatique](#12-verrouillage-automatique)
13. [Dépendances](#13-dépendances)
14. [Configuration de build](#14-configuration-de-build)
15. [Bonnes pratiques appliquées](#15-bonnes-pratiques-appliquées)
16. [Améliorations futures recommandées](#16-améliorations-futures-recommandées)

---

## 1. Vue d'ensemble

Secure Selfie Vault est une application Android qui permet de stocker des photos et fichiers privés dans un espace chiffré, accessible uniquement après authentification biométrique (empreinte digitale / reconnaissance faciale) ou via un PIN applicatif indépendant du PIN système.

### Fonctionnalités principales

| Fonctionnalité | Description |
|---|---|
| Authentification biométrique | `BIOMETRIC_STRONG` uniquement — empreinte ou visage selon le matériel |
| PIN applicatif | 6 chiffres, haché SHA-256, stocké dans `EncryptedSharedPreferences` |
| Chiffrement des fichiers | AES-256-GCM via Android Keystore (hardware-backed) |
| Galerie sécurisée | Photos prises via CameraX, stockées chiffrées |
| Coffre-fort de fichiers | Import de tout type de fichier depuis le système |
| Verrouillage automatique | Inactivité configurable (15s → 5min) + verrouillage immédiat à la mise en arrière-plan |
| Détection de root | Avertissement si l'appareil est rooté |
| Protection screenshot | `FLAG_SECURE` activé sur la fenêtre principale |
| Auto-wipe | Effacement du coffre après 5 tentatives PIN incorrectes |

---

## 2. Architecture

L'application suit une architecture **Clean Architecture** à 3 couches, adaptée au contexte Android avec Jetpack Compose.

```
┌─────────────────────────────────────────┐
│                  UI Layer               │
│  Compose Screens + ViewModels           │
│  (gallery, camera, files, lock,         │
│   settings, setup)                      │
├─────────────────────────────────────────┤
│               Domain Layer              │
│  Use Cases (SavePhoto, GetPhotos,       │
│  DeletePhoto)                           │
├─────────────────────────────────────────┤
│                Data Layer               │
│  VaultRepository, SettingsRepository    │
│  EncryptionManager, PinManager          │
│  BiometricAuthManager, AppLockState     │
└─────────────────────────────────────────┘
```

### Principes respectés

- **Single Responsibility** : chaque classe a une responsabilité unique
- **Dependency Inversion** : les ViewModels dépendent des use cases, pas des repositories directement
- **Separation of Concerns** : la logique de sécurité est isolée dans le package `security/`
- **Unidirectional Data Flow** : état géré via `StateFlow` / `collectAsState()`

---

## 3. Stack technique

| Composant | Technologie | Version |
|---|---|---|
| Langage | Kotlin | 2.0.21 |
| UI | Jetpack Compose + Material 3 | BOM 2024.09.00 |
| Navigation | Navigation Compose | 2.9.0 |
| Caméra | CameraX | 1.4.2 |
| Biométrie | AndroidX Biometric | 1.2.0-alpha05 |
| Chiffrement | AndroidX Security Crypto | 1.1.0-alpha06 |
| Préférences | DataStore Preferences | 1.1.4 |
| Chargement d'images | Coil | 2.7.0 |
| Coroutines | kotlinx-coroutines-android | 1.9.0 |
| Build | AGP | 9.0.1 |
| minSdk | Android 7.1 (API 25) | — |
| targetSdk / compileSdk | Android 16 (API 36) | — |

---

## 4. Structure du projet

```
Secure Selfie Vault/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── java/com/example/secureselfievault/
│           ├── MainActivity.kt              # Point d'entrée, orchestration
│           ├── core/
│           │   ├── Constants.kt             # Constantes globales
│           │   └── ThumbnailCache.kt        # Cache LRU en mémoire
│           ├── data/
│           │   ├── VaultPhoto.kt            # Modèle photo
│           │   ├── VaultFile.kt             # Modèle fichier générique
│           │   ├── VaultRepository.kt       # Accès aux fichiers chiffrés
│           │   └── SettingsRepository.kt    # Préférences via DataStore
│           ├── domain/usecase/
│           │   ├── SavePhotoUseCase.kt
│           │   ├── GetPhotosUseCase.kt
│           │   └── DeletePhotoUseCase.kt
│           ├── security/
│           │   ├── AppLockState.kt          # StateFlow global de verrouillage
│           │   ├── AutoLockManager.kt       # Timer d'inactivité
│           │   ├── BiometricAuthManager.kt  # Authentification biométrique
│           │   ├── EncryptionManager.kt     # Chiffrement AES-256-GCM
│           │   ├── PinManager.kt            # PIN applicatif chiffré
│           │   └── RootDetector.kt          # Détection de root
│           └── ui/
│               ├── camera/                  # CameraScreen + ViewModel
│               ├── components/              # GlassCard (composant réutilisable)
│               ├── files/                   # FilesScreen + ViewModel
│               ├── gallery/                 # GalleryScreen + ViewModel
│               ├── lock/                    # LockScreen, SetupPin, SetupBiometric, PinNumpad
│               ├── navigation/              # Routes, BottomNavItem
│               ├── settings/                # SettingsScreen + ViewModel
│               └── theme/                   # Color, Theme, Type
├── gradle/
│   └── libs.versions.toml                   # Version catalog
└── DOCUMENTATION.md                         # Ce fichier
```

---

## 5. Sécurité

### 5.1 AppLockState

```kotlin
object AppLockState {
    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked
    fun lock()   { _locked.value = true  }
    fun unlock() { _locked.value = false }
    fun isLocked() = _locked.value
}
```

Singleton observable via `StateFlow`. Toute partie de l'application peut déclencher un verrouillage sans référence au `NavController`. Compose observe ce flow via `collectAsState()` et navigue automatiquement vers `LOCK`.

**Déclencheurs de verrouillage :**
- `onStop()` dans `MainActivity` — bouton home, task switcher, appel entrant
- Timer d'inactivité (`AutoLockManager`)
- 5 tentatives PIN incorrectes (+ wipe du coffre)

### 5.2 BiometricAuthManager

Utilise exclusivement `BIOMETRIC_STRONG` — le niveau le plus élevé de l'API Android Biometric. Cela exclut :
- La reconnaissance faciale 2D (caméra frontale seule) — classée `BIOMETRIC_WEAK`
- Le PIN/mot de passe système — `DEVICE_CREDENTIAL` n'est jamais utilisé

```kotlin
val promptInfo = BiometricPrompt.PromptInfo.Builder()
    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
    .setNegativeButtonText("Use PIN")  // fallback vers PIN applicatif
    .build()
```

`onAuthenticationSucceeded` n'est appelé que si le hardware confirme une correspondance biométrique réelle — non spoofable par injection logicielle.

**États biométriques (`BiometricStatus`) :**

| État | Signification |
|---|---|
| `AVAILABLE` | Biométrie forte disponible et enrollée |
| `NOT_ENROLLED` | Matériel présent mais aucune empreinte/visage enregistré |
| `NOT_SUPPORTED` | Pas de capteur biométrique fort sur l'appareil |
| `UNAVAILABLE` | Temporairement indisponible |

### 5.3 PinManager

Le PIN applicatif est **indépendant** du PIN système. Il est :
1. Haché avec SHA-256 avant stockage
2. Stocké dans `EncryptedSharedPreferences` (AES-256-SIV pour les clés, AES-256-GCM pour les valeurs)
3. Jamais stocké en clair, jamais transmis

```kotlin
private fun hash(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    return digest.digest(input.toByteArray()).joinToString("") { "%02x".format(it) }
}
```

La clé maître (`VaultPinKey`) est protégée par Android Keystore avec le schéma `AES256_GCM`.

### 5.4 RootDetector

Détection multi-vecteurs sans dépendance externe :

| Vecteur | Méthode |
|---|---|
| Binaires `su` | Vérification de 10 chemins système connus |
| Build tags | Détection de `test-keys` dans `Build.TAGS` |
| Partitions RW | Analyse de la sortie de `mount` pour `/system` en lecture-écriture |

Non infaillible (Magisk peut masquer ces indicateurs), mais couvre la majorité des cas.

### 5.5 Protection screenshot

```kotlin
window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
```

Activé dans `onCreate` avant tout rendu. Empêche les captures d'écran, l'enregistrement d'écran, et l'affichage dans le task switcher.

### 5.6 Auto-wipe

Après 5 tentatives PIN incorrectes consécutives :
```kotlin
VaultRepository(applicationContext).wipeAll()
```
Supprime tous les fichiers dans `vault_photos/` et `vault_files/`. Irréversible.

---

## 6. Couche Data

### 6.1 VaultRepository

Gère deux répertoires dans le stockage interne privé de l'app (`context.filesDir`) :

| Répertoire | Contenu |
|---|---|
| `vault_photos/` | Photos chiffrées (`.enc`) |
| `vault_files/` | Fichiers génériques chiffrés (`.enc`) |

**Format du payload pour les fichiers génériques :**
```
[4 bytes: longueur du header][header: "nomOriginal|mimeType"][bytes du fichier]
```

Ce format permet de retrouver le nom et le type MIME après déchiffrement, sans métadonnées en clair sur le disque.

**Méthodes principales :**

```kotlin
fun getAllPhotos(): List<VaultPhoto>
fun savePhoto(imageBytes: ByteArray): VaultPhoto
fun loadPhotoBytes(photo: VaultPhoto): ByteArray
fun deletePhoto(photo: VaultPhoto): Boolean

fun getAllFiles(): List<VaultFile>
fun importFile(bytes: ByteArray, originalName: String, mimeType: String?): VaultFile
fun loadFileBytes(vaultFile: VaultFile): ByteArray
fun deleteFile(vaultFile: VaultFile): Boolean

fun wipeAll()  // supprime tout le contenu du coffre
```

### 6.2 SettingsRepository

Utilise **DataStore Preferences** (remplacement moderne de `SharedPreferences`) pour persister les paramètres utilisateur.

```kotlin
val lockTimeoutSeconds: Flow<Long>  // observable, valeur par défaut : 30s
suspend fun setLockTimeout(seconds: Long)
```

Options disponibles : 15s, 30s, 1min, 2min, 5min.

### 6.3 Modèles de données

**VaultPhoto**
```kotlin
data class VaultPhoto(
    val file: File,
    val name: String = file.name,
    val createdAt: Long = file.lastModified()
)
```

**VaultFile**
```kotlin
data class VaultFile(
    val file: File,
    val originalName: String,
    val type: VaultFileType,       // IMAGE, PDF, DOCUMENT, VIDEO, AUDIO, OTHER
    val sizeBytes: Long,
    val createdAt: Long
)
```

**VaultFileType** est déterminé par le MIME type via `mimeToVaultType()`.

---

## 7. Couche Domain

Use cases simples suivant le pattern **Command** :

```kotlin
class SavePhotoUseCase(private val repo: VaultRepository) {
    operator fun invoke(imageBytes: ByteArray): VaultPhoto = repo.savePhoto(imageBytes)
}

class GetPhotosUseCase(private val repo: VaultRepository) {
    operator fun invoke(): List<VaultPhoto> = repo.getAllPhotos()
}

class DeletePhotoUseCase(private val repo: VaultRepository) {
    operator fun invoke(photo: VaultPhoto): Boolean = repo.deletePhoto(photo)
}
```

L'opérateur `invoke` permet un appel idiomatique : `savePhotoUseCase(bytes)`.

---

## 8. Couche UI

### 8.1 Thème

Palette dark premium définie dans `Theme.kt` :

| Token | Valeur | Usage |
|---|---|---|
| `VaultPrimary` | `#8B7CF8` | Violet — actions principales, accents |
| `VaultSecondary` | `#06D6A0` | Teal — statuts positifs, badges |
| `VaultBackground` | `#080810` | Fond principal near-black |
| `VaultSurface` | `#0F0F1A` | Surfaces de premier niveau |
| `VaultSurface2` | `#161628` | Surfaces de second niveau |
| `VaultSurface3` | `#1E1E35` | Surfaces de troisième niveau |
| `VaultOnBg` | `#EAEAF4` | Texte principal |
| `VaultSubtext` | `#7070A0` | Texte secondaire |
| `VaultError` | `#FF6B6B` | Erreurs, alertes |
| `VaultGlass` | `#1AFFFFFF` | Overlay glassmorphism |

### 8.2 Composants réutilisables

**GlassCard** — carte avec effet glassmorphism (fond semi-transparent + bordure lumineuse). Utilisée dans LockScreen, SettingsScreen, SetupBiometricScreen.

**PinNumpad** — pavé numérique 3×4 réutilisable. Utilisé dans LockScreen (fallback PIN) et SetupPinScreen.

### 8.3 Écrans

| Écran | Route | Description |
|---|---|---|
| `SetupPinScreen` | `setup_pin` | Création du PIN 6 chiffres (2 étapes : saisie + confirmation) |
| `SetupBiometricScreen` | `setup_biometric` | Configuration biométrique au premier lancement |
| `LockScreen` | `lock` | Écran de déverrouillage — biométrie auto + fallback PIN |
| `GalleryScreen` | `gallery` | Galerie des photos chiffrées avec multi-sélection |
| `FilesScreen` | `files` | Coffre-fort de fichiers génériques |
| `CameraScreen` | `camera` | Prise de photo sécurisée via CameraX |
| `SettingsScreen` | `settings` | Paramètres : timeout, biométrie, chiffrement |

### 8.4 Animations

Transitions de navigation configurées dans `NavHost` :
```kotlin
enterTransition  = { fadeIn(tween(220))  + slideInHorizontally  { it / 4 } }
exitTransition   = { fadeOut(tween(180)) + slideOutHorizontally { -it / 4 } }
popEnterTransition  = { fadeIn(tween(220))  + slideInHorizontally  { -it / 4 } }
popExitTransition   = { fadeOut(tween(180)) + slideOutHorizontally {  it / 4 } }
```

La bottom navigation bar apparaît/disparaît avec `slideInVertically` / `slideOutVertically`.

### 8.5 ThumbnailCache

Cache LRU en mémoire pour les thumbnails déchiffrés :
```kotlin
object ThumbnailCache {
    private val cacheSize = (Runtime.getRuntime().maxMemory() / 1024).toInt() / 8
    // Utilise 1/8 du heap disponible
}
```

Évite de re-déchiffrer les images à chaque scroll dans la galerie.

---

## 9. Navigation

### Graphe de navigation

```
[Premier lancement]
    SETUP_PIN → SETUP_BIOMETRIC → LOCK

[Lancements suivants]
    LOCK → GALLERY (après auth réussie)
         ↕
    GALLERY ←→ FILES ←→ SETTINGS  (bottom nav)
         ↓
       CAMERA
```

### Routes

```kotlin
object Routes {
    const val SETUP_PIN       = "setup_pin"
    const val SETUP_BIOMETRIC = "setup_biometric"
    const val LOCK            = "lock"
    const val GALLERY         = "gallery"
    const val FILES           = "files"
    const val SETTINGS        = "settings"
    const val CAMERA          = "camera"
}
```

### Logique de destination initiale

```kotlin
val startDest = when {
    !pinManager.isPinSet()             -> Routes.SETUP_PIN       // premier lancement
    !pinManager.isBiometricSetupDone() -> Routes.SETUP_BIOMETRIC // setup bio non fait
    else                               -> Routes.LOCK            // lancement normal
}
```

---

## 10. Flux d'authentification

### Premier lancement

```
App ouverte
    └─ PIN non configuré → SetupPinScreen
           └─ PIN créé → SetupBiometricScreen
                  ├─ Biométrie disponible → "Continue" → LockScreen
                  ├─ Non enrollée → Redirige vers paramètres système → retour → re-check
                  └─ Non supportée → "Continue with PIN" → LockScreen
```

### Lancement normal

```
App ouverte → LockScreen
    ├─ BiometricPrompt auto-déclenché (LaunchedEffect)
    │      ├─ Succès → Gallery
    │      ├─ Erreur → message + vibration
    │      └─ "Use PIN" → affiche PinNumpad inline
    └─ PinNumpad
           ├─ 6 chiffres corrects → Gallery
           ├─ Incorrect → message + vibration + compteur
           └─ 5 échecs → wipeAll() + message
```

### Verrouillage

```
Déclencheurs → AppLockState.lock()
    ├─ onStop() (app en arrière-plan)
    ├─ AutoLockManager (inactivité)
    └─ 5 tentatives PIN échouées

AppLockState.locked (StateFlow) → LaunchedEffect dans Compose
    └─ navigate(Routes.LOCK) { popUpTo(0) { inclusive = true } }
```

---

## 11. Chiffrement

### Algorithme

**AES-256-GCM** via `EncryptedFile` (AndroidX Security Crypto) :
- Schéma : `AES256_GCM_HKDF_4KB`
- Clé stockée dans **Android Keystore** (hardware-backed sur les appareils compatibles)
- Alias de clé : `SecureSelfieVaultKey`

### Flux de chiffrement d'une photo

```
ByteArray (JPEG)
    └─ EncryptionManager.encryptToFile()
           └─ EncryptedFile.openFileOutput().write(bytes)
                  └─ Fichier .enc dans filesDir/vault_photos/
```

### Flux de déchiffrement

```
Fichier .enc
    └─ EncryptionManager.decryptFromFile()
           └─ EncryptedFile.openFileInput().readBytes()
                  └─ ByteArray (JPEG original)
```

### Chiffrement des fichiers génériques

Format du payload avant chiffrement :
```
Offset 0-3   : longueur du header (int 32 bits big-endian)
Offset 4-N   : header UTF-8 "nomOriginal|mimeType"
Offset N+1-∞ : bytes bruts du fichier
```

Ce format encode les métadonnées dans le payload chiffré — aucune information en clair sur le disque.

### Stockage du PIN

```
PIN (String) → SHA-256 → hex string → EncryptedSharedPreferences
```

Clé maître : `VaultPinKey` (AES256_GCM, Android Keystore)
Schéma prefs : clés AES256_SIV, valeurs AES256_GCM

---

## 12. Verrouillage automatique

### AutoLockManager

```kotlin
class AutoLockManager(private val onLock: () -> Unit) {
    fun resetTimer()  // annule et relance le timer
    fun stopTimer()   // annule le timer
    fun lockApp()     // verrouille immédiatement
}
```

Le timer tourne sur `Dispatchers.Main` via une coroutine. `resetTimer()` est appelé à chaque interaction utilisateur (`onUserInteraction` passé aux screens).

### Cycle de vie

| Événement | Action |
|---|---|
| `onStop()` | `AppLockState.lock()` immédiat |
| `onDestroy()` | `autoLockManager.stopTimer()` |
| Interaction utilisateur | `autoLockManager.resetTimer()` |
| Timer expiré | `AppLockState.lock()` |
| Auth réussie | `AppLockState.unlock()` + `resetTimer()` |

---

## 13. Dépendances

### Dépendances de production

| Dépendance | Rôle |
|---|---|
| `androidx.core:core-ktx` | Extensions Kotlin pour Android |
| `androidx.lifecycle:lifecycle-runtime-ktx` | Lifecycle-aware coroutines |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | ViewModel dans Compose |
| `androidx.activity:activity-compose` | `setContent`, `rememberLauncherForActivityResult` |
| `androidx.compose:compose-bom` | BOM pour versions Compose cohérentes |
| `androidx.compose.material3:material3` | Composants Material Design 3 |
| `androidx.compose.material:material-icons-extended` | Icônes Material étendues |
| `androidx.navigation:navigation-compose` | Navigation entre écrans Compose |
| `androidx.camera:camera-core/camera2/lifecycle/view` | Capture photo via CameraX |
| `androidx.biometric:biometric` | Authentification biométrique unifiée |
| `androidx.security:security-crypto` | `EncryptedFile`, `EncryptedSharedPreferences` |
| `androidx.datastore:datastore-preferences` | Stockage des préférences utilisateur |
| `io.coil-kt:coil-compose` | Chargement d'images dans Compose |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | Coroutines + `StateFlow` |
| `androidx.appcompat:appcompat` | Compatibilité thème |

### Dépendances de test

| Dépendance | Rôle |
|---|---|
| `junit:junit` | Tests unitaires JVM |
| `androidx.test.ext:junit` | Tests instrumentés Android |
| `androidx.test.espresso:espresso-core` | Tests UI instrumentés |
| `androidx.compose.ui:ui-test-junit4` | Tests Compose |

---

## 14. Configuration de build

```kotlin
android {
    namespace    = "com.example.secureselfievault"
    compileSdk   = 36
    minSdk       = 25   // Android 7.1 — couvre ~98% des appareils actifs
    targetSdk    = 36

    buildTypes {
        release {
            isMinifyEnabled = true   // R8 activé
            proguardFiles(...)       // obfuscation + shrinking
        }
    }
}
```

### Permissions déclarées

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.USE_BIOMETRIC" />
<uses-permission android:name="android.permission.USE_FINGERPRINT" />
<uses-permission android:name="android.permission.VIBRATE" />
```

### Sécurité du manifest

```xml
android:allowBackup="false"  <!-- Désactive la sauvegarde ADB/cloud -->
```

Les règles `backup_rules.xml` et `data_extraction_rules.xml` excluent les données sensibles des sauvegardes système.

---

## 15. Bonnes pratiques appliquées

### Sécurité

- Aucune donnée sensible en clair sur le disque
- Clés cryptographiques dans Android Keystore (hardware-backed)
- `FLAG_SECURE` empêche screenshots et enregistrement d'écran
- `allowBackup="false"` empêche l'extraction via ADB
- PIN haché SHA-256, jamais stocké en clair
- Authentification biométrique `BIOMETRIC_STRONG` uniquement — pas de fallback `DEVICE_CREDENTIAL`
- Verrouillage immédiat à `onStop()` — pas seulement à `onPause()`
- Auto-wipe après 5 tentatives échouées

### Architecture

- Clean Architecture : Data / Domain / UI séparés
- Use cases avec opérateur `invoke` pour un code idiomatique Kotlin
- `StateFlow` pour l'état observable (pas de `LiveData`)
- `AppLockState` singleton évite le couplage entre `Activity` et `NavController`
- ViewModels isolent la logique métier des composables

### Performance

- `ThumbnailCache` LRU évite le re-déchiffrement à chaque scroll
- `DataStore` asynchrone — pas de blocage du thread principal
- `EncryptedFile` avec schéma `AES256_GCM_HKDF_4KB` optimisé pour les gros fichiers

### UI/UX

- Thème dark cohérent avec tokens de couleur centralisés
- Animations de navigation fluides (fade + slide)
- Retour haptique sur erreur d'authentification
- Bottom navigation avec état sauvegardé (`saveState = true`)
- `BiometricPrompt` auto-déclenché à l'ouverture du LockScreen

---

## 16. Améliorations futures recommandées

### Sécurité

| Amélioration | Priorité | Description |
|---|---|---|
| PBKDF2 pour le PIN | Haute | Remplacer SHA-256 par PBKDF2WithHmacSHA256 avec sel aléatoire — résistant aux attaques par dictionnaire |
| Secure deletion | Haute | Écraser les fichiers avec des zéros avant suppression (`file.writeBytes(ByteArray(file.length().toInt()))`) |
| Certificate pinning | Moyenne | Si des appels réseau sont ajoutés |
| Integrity check | Moyenne | Vérifier l'intégrité de l'APK au démarrage |
| Magisk detection | Basse | Intégrer SafetyNet/Play Integrity API pour détecter Magisk |

### Fonctionnalités

| Amélioration | Description |
|---|---|
| Export chiffré | Exporter le coffre sous forme d'archive chiffrée (backup manuel) |
| Albums | Organiser les photos en albums dans le coffre |
| Partage sécurisé | Partager un fichier déchiffré temporairement via `FileProvider` |
| Duress PIN | PIN de détresse qui efface le coffre silencieusement |
| Timeout biométrique | Re-demander l'auth biométrique après X minutes même sans mise en arrière-plan |

### Architecture

| Amélioration | Description |
|---|---|
| Hilt / Koin | Injection de dépendances pour remplacer les instanciations manuelles |
| Repository interface | Abstraire `VaultRepository` derrière une interface pour faciliter les tests |
| Tests unitaires | Couvrir `PinManager`, `EncryptionManager`, `AutoLockManager` |
| Tests UI | Compose UI tests pour les flux d'authentification |

---

---

## 17. Capteurs utilisés

L'application exploite deux capteurs physiques de l'appareil Android. Voici leur description technique complète.

---

### 17.1 Capteur biométrique (empreinte digitale / reconnaissance faciale)

#### Description matérielle

| Propriété | Détail |
|---|---|
| Type | Capteur d'empreinte digitale (capacitif, optique, ou ultrasonique selon l'appareil) et/ou capteur facial 3D |
| Niveau requis | `BIOMETRIC_STRONG` — classification Android la plus stricte |
| Exemples compatibles | Lecteur d'empreinte sous écran (Redmi), capteur latéral (Xiaomi), Face ID 3D (Pixel) |
| Exemples incompatibles | Reconnaissance faciale 2D (caméra frontale seule) — classée `BIOMETRIC_WEAK`, refusée |

#### Comment l'app l'utilise

L'accès au capteur passe exclusivement par l'API `androidx.biometric.BiometricPrompt`. L'application ne lit jamais directement les données biométriques — elle délègue entièrement au système Android qui gère le capteur dans un environnement sécurisé (TEE — Trusted Execution Environment).

```kotlin
// Dans BiometricAuthManager.kt
val promptInfo = BiometricPrompt.PromptInfo.Builder()
    .setTitle("Secure Selfie Vault")
    .setSubtitle("Place your finger on the sensor")
    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
    .setNegativeButtonText("Use PIN")  // jamais DEVICE_CREDENTIAL
    .build()

BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
```

#### Flux de données

```
Doigt / visage de l'utilisateur
    └─ Capteur hardware (hors portée de l'app)
           └─ TEE (Trusted Execution Environment)
                  └─ Android Biometric API
                         └─ onAuthenticationSucceeded() → AuthResult.Success
                                └─ AppLockState.unlock() → navigation vers Gallery
```

L'app ne reçoit jamais les données brutes du capteur. Elle reçoit uniquement un signal booléen : succès ou échec.

#### Gestion des états

```kotlin
enum class BiometricStatus {
    AVAILABLE,      // capteur présent + biométrie enrollée → auth possible
    NOT_ENROLLED,   // capteur présent mais aucune empreinte/visage enregistré
    NOT_SUPPORTED,  // pas de capteur BIOMETRIC_STRONG sur l'appareil
    UNAVAILABLE     // capteur temporairement indisponible (trop de tentatives, etc.)
}
```

L'état est vérifié à chaque ouverture de `LockScreen` et dans `SettingsScreen` (avec rafraîchissement au retour des paramètres système).

#### Enrollment (enregistrement)

L'app ne peut pas enregistrer les empreintes/visages elle-même — c'est une restriction Android de sécurité. Elle redirige l'utilisateur vers les paramètres système via une cascade d'intents adaptée à chaque fabricant :

| Fabricant | Intent utilisé |
|---|---|
| Xiaomi / Redmi | `miui.intent.action.FACE_ENROLL`, `miui.intent.action.FINGERPRINT_ENROLL` |
| Samsung | `com.samsung.android.settings.face.FaceSettingsActivity` |
| Android 11+ (tous) | `Settings.ACTION_BIOMETRIC_ENROLL` avec `EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED` |
| Fallback universel | `Settings.ACTION_SECURITY_SETTINGS` → `Settings.ACTION_SETTINGS` |

---

### 17.2 Capteur caméra

#### Description matérielle

| Propriété | Détail |
|---|---|
| Type | Caméra frontale (par défaut) et caméra arrière (switchable) |
| API utilisée | CameraX — couche d'abstraction Google sur Camera2 |
| Fonctionnalité | Preview temps réel + capture d'image JPEG |
| Résolution | Déterminée automatiquement par CameraX selon les capacités du capteur |
| Orientation | Correction automatique de la rotation via `ImageProxy.imageInfo.rotationDegrees` |

#### Comment l'app l'utilise

```kotlin
// Dans CameraScreen.kt — configuration du pipeline CameraX
val preview = Preview.Builder().build().also {
    it.surfaceProvider = previewView.surfaceProvider
}
val imageCapture = ImageCapture.Builder()
    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
    .build()

val cameraSelector = CameraSelector.Builder()
    .requireLensFacing(
        if (isFrontCamera) CameraSelector.LENS_FACING_FRONT
        else CameraSelector.LENS_FACING_BACK
    ).build()

cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture)
```

#### Flux de capture

```
Capteur caméra (hardware)
    └─ CameraX Preview → PreviewView (affichage temps réel)
    └─ CameraX ImageCapture.takePicture()
           └─ ImageProxy (YUV / JPEG selon appareil)
                  └─ imageProxyToByteArray()
                         ├─ Extraction du buffer du plan 0
                         └─ Correction de rotation (Matrix.postRotate)
                                └─ Compression JPEG qualité 90%
                                       └─ ByteArray
                                              └─ VaultRepository.savePhoto()
                                                     └─ EncryptionManager.encryptToFile()
                                                            └─ Fichier .enc sur disque
```

#### Fonctionnalités du capteur caméra

| Fonctionnalité | Implémentation |
|---|---|
| Switch caméra avant/arrière | `isFrontCamera` state → `rebuildCamera()` avec nouveau `CameraSelector` |
| Minuterie de déclenchement | Countdown coroutine (3s ou 5s) avant `takePicture()` |
| Flash visuel à la capture | Overlay blanc `AnimatedVisibility` pendant 200ms |
| Correction de rotation | `Matrix.postRotate(rotationDegrees)` sur le Bitmap |
| Lifecycle-aware | `bindToLifecycle()` — la caméra se libère automatiquement avec le lifecycle |

#### Permission requise

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera.front" android:required="false" />
```

La permission est demandée à l'exécution via `ActivityResultContracts.RequestPermission()`. `android:required="false"` permet l'installation sur des appareils sans caméra frontale.

#### Sécurité de la caméra

- Les photos ne sont **jamais** écrites dans la galerie système (`MediaStore`) — elles vont directement dans `filesDir/vault_photos/` (stockage privé de l'app, inaccessible sans root)
- Chaque photo est chiffrée immédiatement après capture, avant toute écriture sur disque
- Le `ByteArray` en mémoire n'est pas persisté — seul le fichier `.enc` existe sur le disque

---

### 17.3 Capteur de vibration (actionneur haptique)

#### Description matérielle

| Propriété | Détail |
|---|---|
| Type | Moteur vibrant (ERM ou LRA selon l'appareil) |
| Rôle dans l'app | Retour haptique sur erreur d'authentification |

#### Utilisation

```kotlin
// Dans MainActivity.kt
fun vibrate() {
    runOnUiThread {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+ : VibratorManager
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(
                VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Android 8-11 : VibrationEffect
            val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            v?.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            // Android < 8 : API legacy
            val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            v?.vibrate(200)
        }
    }
}
```

#### Déclencheurs

| Événement | Vibration |
|---|---|
| PIN incorrect | 200ms, amplitude par défaut |
| Erreur biométrique (`AuthResult.Error`) | 200ms, amplitude par défaut |
| Test au démarrage (debug) | 500ms après `onCreate` |

---

*Documentation générée le 17 mars 2026 — v1.0.0*
