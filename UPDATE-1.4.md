# Update von NothingBox 1.3.0 auf 1.4.0

## Bestehende Installation aktualisieren

1. Exportiere im Menü eine vollständige ZIP-Sicherung und speichere sie außerhalb der App. Eine CSV-Datei allein reicht für die Wiederherstellung nicht aus.
2. Lass die bisherige Installation auf dem Gerät. Verwende für die neue APK dieselbe Application-ID (`de.jfd.straingauge`) und denselben Signierschlüssel wie bisher. Bei einem Signaturfehler zuerst den verwendeten Schlüssel prüfen. Eine Deinstallation löscht lokale App-Daten.
3. Installiere die signierte APK als Update. Beim Eigenbau mit Android Studio öffnest du den Projektordner mit `settings.gradle.kts` und verwendest SDK 35 sowie Gradle-JVM 17 oder 21. Nutze **Run → app** nur bei passender Signatur.
4. Öffne das Menü. Es sollte **Version 1.4.0 · Rev. 8** anzeigen. Vergleiche die achtstellige Commit-ID mit dem gebauten Git-Stand. Bei einem Quellarchiv ohne Git-Metadaten erscheint ein Strich.

## Geräteprüfung vor der Veröffentlichung

Auf einem separaten Testgerät oder Emulator mit Testdaten aus 1.3.0 prüfen. Android-Version, Gerät, Commit, Signaturvariante und Ergebnis je Fall festhalten.

| Prüfung | Erwartetes Ergebnis |
|---|---|
| Vor und nach dem Update dieselbe Woche öffnen | Tageswerte, Zusatznamen, Fotos und Sprache bleiben erhalten. |
| ZIP aus 1.3.0 in eine leere Testinstallation importieren und den Import wiederholen | Die Inhalte stimmen mit dem Ausgangsbestand überein. Scans erscheinen nur einmal. |
| Mit mehr als 90 Tagen Daten alle Zeiträume wählen und in einem Diagramm wischen | Alle fünf Diagramme und Zeitraumstatistiken folgen der Auswahl. Die separat gewählte Kalenderwoche bleibt erhalten. Die Navigation führt zurück zum neuesten Datum. |
| Ein Datum in überlappenden Ansichten vergleichen | Der geglättete Wert bleibt gleich. Die 30- und 60-Tage-Ansichten zeigen Montagstrenner, die 90-Tage-Ansicht blendet sie aus. |
| Einen OnePager bei gleichmäßigem Licht und mit Schatten auf einer gewellten Seite fotografieren | Vor dem Speichern Skalenwerte und Faktoren mit dem Papier vergleichen. Abweichungen und Warnungen dokumentieren. |
| Auf einem schmalen Display zwischen Deutsch und Englisch wechseln | Die Zeitraumwahl bleibt lesbar. Version, Revision und Commit sind in beiden Sprachen vollständig sichtbar. |

Ergänzend die [Basisprüfungen aus 1.3](GERAETEVALIDIERUNG-1.3.md) auf Android 12 oder älter und Android 13 oder neuer durchführen. Als Zielversion gilt jetzt 1.4.0 mit Code 8. Die reguläre Erinnerung um 06:00 Uhr separat prüfen.
