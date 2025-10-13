# StudyCards – ein digitales Spiel zur Erleichterung der Studieneingangsphase

StudyCards macht den Studienstart zum Spiel: Du wählst dein Fach, 
belegst Module und bestehst sie in einem rundenbasierten Kartenspiel – 
bis zum erfolgreichen Studienabschluss.

Als Serious Game lehnt sich StudyCards eng an die Strukturen und 
Abläufe der Carl von Ossietzky Universität Oldenburg an (Semesterphasen, 
Modulbelegung, Prüfungen) und bildet sie realitätsnah ab. So lernst du den 
Studienalltag kennen und bereitest dich spielerisch auf den Einstieg vor.

Das Projekt entstand im Rahmen einer Bachelorarbeit. Es enthält eine schlanke 
JavaFX-GUI und eine prototypische Spielengine; der aktuelle Stand ist teilweise 
spielbar. Derzeit wird das Studienfach Informatik unterstützt.

---

[[_TOC_]]

---

## Features (Kurz)
- JavaFX-GUI, kartenbasierte Spielmechaniken
- Studienfach-/Modul-Logik mit Skill-Belohnungen
- SQLite-Datenbasis (read-only)
- Maven-Build & Tests

---

## Voraussetzungen
- **JDK 17+ (OpenJDK 17+)**
- **Maven 3.9+**
- **Git**
- (optional) IntelliJ IDEA

> JavaFX (Version **24.0.2**) wird über Maven eingebunden; keine separate JavaFX-Installation nötig.

---

## Projektstruktur
Project_StudyCards
1. pom.xml # Parent POM <br>
2. README.md <br>
3. src/main/java/de.uniol.studycards/
   1. app/  # MainApp/ClientApp <br>
   2. datastorage/ # SQLite read-only Zugriff <br>
   3. gamelogic/ # Domain & Services <br>
   4. gui/ # JavaFX (Views, Presenter, DTOs) <br>

---

## Start in IntelliJ (Run Configuration)
Um das Spiel starten zu können, wird Maven genutzt. Gehe so vor:

1. Run → Edit Configurations… → Maven → neue Configuration hinzufügen
2. Name vergeben (z. B. StudyCards (run))
3. Working directory: Projekt-Root (Ordner mit deinem top-level pom.xml)
4. Command line: clean javafx:run
5. Java options: den Haken bei “inherit from settings” entfernen
6. JRE: openjdk-24 auswählen
7. Apply → OK → Run

---

## Start in IntelliJ (Run Configuration)

Es werden Spieldaten aus einer SQLite-Datei gelesen (read-only).

- DB ist hier zu finden: [PLACEHOLDER]

<br>

### A) In der Anwendung (Code-Pfad konfigurieren)
Der Pfad zur DB wird aktuell im Code gesetzt. Trage den Dateipfad in folgenden Klassen ein: <br>

- de.uniol.studycards.app.ClientApp
- de.uniol.studycards.app.MainApp

Dort die Variable dbFilePath auf den korrekten Pfad der SQLite-Datei setzen, z. B.:
- private static final String dbFilePath = "data/studycards.db"; 

<br>

### B) (Optional) In IntelliJ Datenquelle hinzufügen

Damit du die DB bequem inspizieren kannst:

1. View → Tool Windows → Database → Data Source → SQLite
2. File: Pfad zur DB-Datei wählen → OK

---

## Build-Details
- Java-Release: 17 (über maven-compiler-plugin 3.11.0)
- JavaFX: 24.0.2 (javafx-controls, javafx-fxml)
- SQLite JDBC: 3.46.0.0

