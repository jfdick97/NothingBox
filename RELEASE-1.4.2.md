# NothingBox 1.4.2 · Revision 10

## Was ist neu?

- **Flüssiges Scrollen.** Wische in einem der fünf Diagramme, um alle Verläufe gemeinsam zu verschieben. Auch zwischen zwei Tagen folgen Kurven und Achsen der Bewegung.
- **Bessere Orientierung auf der Zeitachse.** Bis 60 Tage steht an jeder Montagslinie das Datum. Ab 61 Tagen markieren Monatslinien den ersten Tag des Monats, etwa „Jan 27“. Bei längeren Archiven zeigt „1 Jahr“ bis zu 365 Tage. Ältere Daten bleiben per Wischen erreichbar.
- **Aktuelle Trends.** Die Trendkarte vergleicht drei aufeinanderfolgende Siebentagesmittel bis einschließlich heute. So zählt eine am Sonntag erfasste Woche sofort. Die Glättung der Diagramme bleibt bei 14 Tagen.
- **Kleinere Downloads.** Neben der Universal-APK gibt es vier für die jeweilige Prozessorarchitektur optimierte APKs.

## Welche APK passt zu meinem Gerät?

Installiere **eine** der folgenden Dateien. Jede enthält die vollständige App.

| Datei | Gerät |
|---|---|
| `NothingBox-1.4.2-arm64-v8a.apk` | Die meisten aktuellen Android-Smartphones und Tablets |
| `NothingBox-1.4.2-armeabi-v7a.apk` | Geräte mit 32-Bit-ARM-System |
| `NothingBox-1.4.2-x86_64.apk` | Android auf 64-Bit-x86, etwa im Emulator |
| `NothingBox-1.4.2-x86.apk` | Android auf 32-Bit-x86 |
| `NothingBox-1.4.2-universal.apk` | Alle vier Architekturen, wenn du unsicher bist |

## Bestehende Installation aktualisieren

Exportiere vorher eine vollständige ZIP-Sicherung und bewahre sie außerhalb der App auf. Lass die App installiert, öffne die passende APK und wähle **Aktualisieren**. Bei einem Signaturkonflikt brich die Installation ab. Eine Deinstallation löscht lokale Daten.

Die Datenbank bleibt bei Schema 2. Die App arbeitet weiterhin offline.

## Aus dem Quellcode bauen

Das Projekt verwendet AGP 9.5.3, Gradle 9.6.0 und das integrierte Kotlin. Room 2.8.4 verwendet KSP. Für das SDK und die Gradle-JVM siehe [README](README.md).

Nach Veröffentlichung des Tags im sauberen Arbeitsverzeichnis ausführen:

```powershell
git fetch origin --tags
git switch --detach 1.4.2
git rev-parse --short=8 HEAD
```

Gradle synchronisieren. Für bisherige Debug-Installationen mit demselben Debug-Schlüssel den grünen Run-Pfeil nutzen. Für eine Release-Installation unter **Build → Generate Signed Bundle / APK → APK → release** mit dem bisherigen Keystore und Alias signieren. Die App-ID bleibt `de.jfd.straingauge`.

Die fünf Release-Dateien liegen unter `app/build/outputs/nothingbox/`. Für das Galaxy S23 ist `NothingBox-1.4.2-arm64-v8a.apk` vorgesehen. Weitere Varianten sind `armeabi-v7a`, `x86`, `x86_64` und `universal`. Eine passende signierte APK öffnen und **Aktualisieren** wählen. Bei Signaturkonflikt abbrechen. Die R8-Datei `app/build/outputs/mapping/release/mapping.txt` privat mit dem Build archivieren.

## Auf dem Gerät prüfen

1. In beiden Sprachen und den hellen und dunklen Designs die erste und letzte Beschriftung prüfen. Bei 60 Tagen müssen Montage, bei 61 Tagen Monatserste erscheinen.
2. Langsam weniger als einen Tag ziehen. Punkte, Kurven, Streuungsband und Linien müssen synchron folgen. Danach in beide Richtungen mit Schwung wischen.
3. Über den Jahreswechsel scrollen und die Beschriftung des Januars prüfen. Im Jahresfenster beide Pfeile und „Aktuell“ testen. Bei mehr als 365 Tagen muss der erste Eintrag erreichbar sein.
4. Zeitraum in beiden Auswahlleisten umstellen und die separate Kalenderwoche prüfen. Der Wochenvergleich soll seine Auswahl behalten.
