# Mobile_project

Dépôt mono-repo contenant deux projets Kotlin indépendants développés dans le cadre du cours de développement mobile.

---

## Projets

### 1. Academix — Application Console
`/application_console`

Application JVM en ligne de commande pour la gestion académique (étudiants, classes, matières, notes, classements). Fonctionne avec une base de données SQLite locale et exporte les résultats en Excel.

Voir la [documentation complète](application_console/README.md).

**Stack :** Kotlin · Gradle · SQLite · Exposed ORM · Apache POI · Jansi

---

### 2. Secure Selfie Vault — Application Mobile Android
`/application_mobile` *(à venir)*

Coffre-fort privé pour photos et selfies, verrouillé par empreinte digitale. L'accès à la galerie ou la prise de photo nécessite une validation biométrique. Les photos sont stockées dans un dossier chiffré et l'application se verrouille automatiquement après une période d'inactivité configurable.

**Fonctionnalités :**
- Galerie cachée protégée par empreinte digitale
- Prise de photo sécurisée via CameraX (Preview + ImageCapture)
- Stockage chiffré avec `EncryptedFile` (androidx.security)
- Verrouillage automatique après inactivité (ex: 30 secondes)

**Capteurs utilisés :** Capteur d'empreinte digitale · Caméra frontale

**Stack :** Kotlin · Android · BiometricPrompt · CameraX · EncryptedFile (androidx.security)

---

## Structure du dépôt

```
Mobile_project/
├── application_console/   # Projet 1 — Academix (CLI Kotlin/JVM)
├── application_mobile/    # Projet 2 — Secure Selfie Vault (Android)
└── README.md
```
