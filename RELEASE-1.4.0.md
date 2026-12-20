# NothingBox 1.4.0 – Dashboard & Scanning Improvements

## Verläufe vergleichen

Wähle 1, 2 oder 3 Monate (30, 60 oder 90 Tage) oder das gesamte Archiv. Wische in einem Diagramm nach rechts, um ältere Wochen anzusehen. Alle fünf Diagramme, die Stress-Statistik und die Häufigkeiten der Belastungsfaktoren folgen dem gewählten Zeitraum. Über die Navigation kannst du auch ohne Wischgesten zum neuesten Eintrag zurückkehren.

- Eine gestrichelte Linie zeigt den gewichteten 14-Tage-Mittelwert. Das farbige Band zeigt die Streuung der Tageswerte (± eine gewichtete Standardabweichung).
- An den Rändern der Datenreihe berücksichtigt die Berechnung die verfügbaren Tage. Lücken innerhalb der Reihe bleiben sichtbar.
- Wochenlinien kennzeichnen Montage bei Zeiträumen bis 60 Tage. In längeren Ansichten entfallen Wochenlinien und einzelne Tagespunkte.

## OnePager scannen

Die Erkennung gleicht ungleichmäßige Beleuchtung aus und korrigiert lokale Verzerrungen bei gewellten Buchseiten. Dünne Rahmenreste werden bei der Punktsuche herausgefiltert. Prüfe vor dem Speichern besonders kleine Punkte direkt am Skalenrand.

## Weitere Änderungen

- Das Dashboard zeigt die Kaffeetasse neben dem Titel.
- Im Menü stehen Version, Android-Revision und die Kurz-ID des beim Build verwendeten Commits. Bei Builds ohne Git-Metadaten erscheint ein Strich.

## Update von 1.3.0

Datenbankschema und Sicherungsformat bleiben unverändert. Exportiere vor dem Update eine vollständige ZIP-Sicherung und lass die bisherige App installiert. Die neue APK muss mit demselben Schlüssel signiert sein.
