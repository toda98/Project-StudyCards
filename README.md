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
Zum Starten des Spiels wird Maven verwendet. Vorgehen:

1. IntelliJ installieren
2. Repository klonen <br>
   1. GitLab (Stand 16.10.2025): <br>
      https://gitlab.gwdg.de/tommy.dang/project-studycards.git 
   2. GitHub (aktueller Stand): <br>
      https://github.com/toda98/Project-StudyCards.git
3. Project SDK setzen: File → Project Structure → Project
4. Unter SDK Oracle OpenJDK 25 auswählen, danach Apply und OK
5. Die Datei studycards.db im Projekt-Root suchen → Rechtsklick → Copy Path/Reference… → Absolute Path kopieren
6. In den Klassen de.uniol.studycards.app.ClientApp und de.uniol.studycards.app.MainApp den Wert dbFilePath auf den absoluten Pfad setzen
7. Run Configuration öffnen: In der Toolbar auf das Dropdown (z. B. Current File) klicken → Edit Configurations…
8. Neue Konfiguration anlegen: + → Maven
9. Name vergeben, z. B. Run ClientApp (Maven)
10. Im Feld Run eintragen: clean javafx:run
11. Apply und OK
12. Zum Ausführen immer die Konfiguration Run ClientApp (Maven) (bzw. den gewählten Namen) nutzen.
    Beim ersten Start kann es länger dauern, da Abhängigkeiten heruntergeladen werden.

> Hinweis: Die Spieldaten werden read-only aus einer SQLite-Datei gelesen. <br>
> Die DB ist bereits enthalten und heißt studycards.db.

---

## Datenbank

Zum Anschauen der Datenbank SQLiteStudio installieren und dort studycards.db öffnen.

---

## Build-Details
- Java-Release: 17 (über maven-compiler-plugin 3.11.0)
- JavaFX: 24.0.2 (javafx-controls, javafx-fxml)
- SQLite JDBC: 3.46.0.0

