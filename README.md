<div align="center">

# Tawkit Java

### Application d’affichage des horaires de prière pour mosquée

**Java 17 · Swing · Architecture modulaire pilotée par événements · Fonctionne hors ligne (hors météo)**

</div>

---

## Présentation

**Tawkit Java** est une application de bureau conçue pour l’écran d’une mosquée (TV ou mini-PC). Elle orchestre tout le cycle d’une prière, de l’adhan à l’iqama puis aux adhkar, et se configure entièrement depuis une interface d’administration protégée. Le projet s’inspire de [Tawkit](https://offline.tawkit.net/).

## Fonctionnalités

### Horaires et cycle de prière

- Deux modes : saisie manuelle ou calcul automatique par coordonnées et méthode de calcul.
- Ajustement en minutes ou horaire forcé pour chaque prière, et horaire propre au vendredi.
- Compte à rebours, rappel avant la prière, écran d’adhan, iqama puis écran noir.

### Contenus religieux

- Ayat, duas, ahadith et adhkar, choisis selon le moment de la prière.
- Éditeur intégré avec import et export, sans redémarrage de l’application.
- Texte arabe de droite à gauche, taille de police ajustée à la longueur.
- Slides en images et annonces défilantes.

### Affichage et administration

- Thèmes, fond d’écran et plein écran TV.
- Interface en arabe, français et anglais, avec changement à chaud.
- Dates grégorienne et hégirienne, météo sur 7 jours (Open-Meteo).
- Sons d’adhan et d’alerte (WAV ou MP3), import et export des réglages.

## Points techniques

| Sujet | Mise en œuvre |
|---|---|
| **Planification** | Boucle de 500 ms fondée sur l’heure réelle, sur un thread séparé de Swing, avec suivi des événements déjà publiés |
| **Découplage** | Les modules communiquent par `EventBus` ; un abonné en erreur n’interrompt pas la planification |
| **Robustesse des contenus** | Écriture atomique de `contents.json`, sauvegarde et restauration automatique d’un fichier corrompu |
| **Hors ligne** | Cache local de la météo, mise à jour sur un thread dédié |
| **Audio** | Un seul son à la fois ; un fichier absent est signalé sans bloquer l’application |
| **Lisibilité** | Taille du texte calculée par recherche dichotomique |
| **Rotation** | Aucun contenu répété deux fois de suite lorsqu’il y a plusieurs candidats |

**Pile technique :** Java 17, Swing, Maven, adhan-java, Gson, mp3spi/JLayer, JUnit 5, ProGuard, GitHub Actions.

## Démarrage rapide

**Prérequis :** JDK 17 ou plus, et Maven.

```bash
git clone https://github.com/YOUSSEF-SAMRI/PrayerReminder.git
cd PrayerReminder
mvn clean package
java -jar target/tawkit.jar
```

> Les horaires présents au premier lancement sont **provisoires**. Réglez-les avant toute utilisation réelle.

## Administration

Ouvrez l’espace admin avec **F10** ou un **double-clic sur le nom de la mosquée**. Au premier lancement, vous devez définir un mot de passe d’au moins 8 caractères.

Les données sont enregistrées dans le dossier `.tawkit` du répertoire utilisateur.

## Sécurité

- Mot de passe haché avec **PBKDF2-HMAC-SHA256** (120 000 itérations, sel aléatoire).
- Verrouillage de 5 minutes après 5 échecs, déconnexion après 5 minutes d’inactivité.
- Journal des modifications (`audit.log`).
- Obfuscation **ProGuard** et signature **jarsigner** pour la version livrée.

Ces protections compliquent la modification du `.jar`, sans la rendre impossible.

## Architecture

Les modules partagent deux services : `ConfigService` (réglages) et `EventBus` (événements).

```text
Module A (horaires, iqama)  --événements-->  EventBus  -->  Module B (contenus)
                                                       -->  Module C (audio, météo)
ConfigService : réglages partagés par les trois modules
```

```text
src/main/java/com/tawkit
├── Main.java     # assemblage et lancement
├── core/         # socle, sécurité, audio, apparence, météo
├── a/            # horaires, planificateur, adhan, iqama
└── b/            # contenus, rotation, adhkar, slides
```

## Tests

Le projet contient plus de 500 tests JUnit 5, exécutés par GitHub Actions.

```bash
mvn test
```

## Créer la version livrable

Sous Windows, après `mvn clean package` :

```powershell
powershell -ExecutionPolicy Bypass -File scripts\release.ps1 -ProGuardJar <chemin> -Keystore <chemin> -MappingDir <dossier>
```

Le script obfusque, signe et vérifie le fichier `dist/tawkit.jar`.

## L’équipe

| Membre | Module |
|---|---|
| **Youssef Samri** | A · Horaires et iqama |
| **Meriem Jamili** | B · Contenus religieux |
| **Marwa El Faiz** | C · Apparence, audio, compte et livraison |

## Contribuer

1. Créez une branche `feature/<module>-<sujet>` à partir de `dev`.
2. Vérifiez que `mvn test` passe.
3. Ouvrez une pull request vers `dev` et demandez une relecture.

---

<div align="center">

Réalisé avec soin à l’**ENSA Al Hoceima**

</div>
