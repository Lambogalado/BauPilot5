# BauPilot 0.1

Android-MVP für Projekt- und Mängelverwaltung.

## Enthalten
- Projekte anlegen
- Mängel erfassen, filtern und löschen
- Status und Priorität
- schematische Planansicht mit Pins
- Foto aus der Galerie verknüpfen
- lokale Speicherung
- automatischer APK-Build mit GitHub Actions

## APK über GitHub bauen
1. Projektdateien in die Wurzel eines GitHub-Repositories übertragen.
2. Reiter **Actions** öffnen.
3. Workflow **Build BauPilot APK** auswählen.
4. **Run workflow** starten.
5. Nach erfolgreichem Build den Eintrag öffnen und unter **Artifacts** `BauPilot-debug-apk` herunterladen.
6. ZIP entpacken und `app-debug.apk` installieren.
