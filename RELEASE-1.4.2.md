# NothingBox 1.4.2 · RC1

Version 1.4.2, Revision 10. Der Branch `release/1.4.2-rc1` baut auf dem 1.4.1-Kandidaten auf.

## Diagramme

- Bis zu 60 sichtbare Tage erhalten Montagslinien mit diagonalem Datum.
- Ab 61 Tagen markieren Linien jeden Monatsersten. Monatskürzel und zweistelliges Jahr helfen beim Jahreswechsel.
- „Alles“ zeigt höchstens 365 Kalendertage. Bei einem längeren Archiv heißt die Auswahl „1 Jahr“. Mit einer Wischbewegung nach rechts oder dem linken Pfeil erreichst du ältere Daten. „Aktuell“ führt zum neuesten Zeitraum.
- Alle fünf Diagramme bewegen sich gemeinsam, auch zwischen zwei Tagen. Mittelwerte, Tagesanzahl und Faktoren berücksichtigen weiterhin ganze Tage. Der 21-Tage-Trend und die 14-Tage-Glättung bleiben erhalten.

## Bauen und installieren

Vor einem Update ein vollständiges ZIP exportieren und die bisherige Installation behalten. Im Projektordner lokale Änderungen prüfen und gegebenenfalls sichern.

```powershell
git fetch origin
git switch release/1.4.2-rc1
git pull --ff-only origin release/1.4.2-rc1
git rev-parse --short=8 HEAD
```

Gradle synchronisieren. Für bisherige Debug-Installationen mit demselben Debug-Schlüssel den grünen Run-Pfeil nutzen. Für eine Release-Installation unter **Build → Generate Signed Bundle / APK → APK → release** mit dem bisherigen Keystore und Alias signieren. Die App-ID bleibt `de.jfd.straingauge`.

Die fünf Release-Dateien liegen unter `app/build/outputs/nothingbox/`. Für das Galaxy S23 ist `NothingBox-1.4.2-arm64-v8a.apk` vorgesehen. Weitere Varianten sind `armeabi-v7a`, `x86`, `x86_64` und `universal`. Eine passende signierte APK öffnen und **Aktualisieren** wählen. Bei Signaturkonflikt abbrechen. Die R8-Datei `app/build/outputs/mapping/release/mapping.txt` privat mit dem Build archivieren.

## Auf dem Gerät prüfen

1. In beiden Sprachen und den hellen und dunklen Designs die erste und letzte Beschriftung prüfen. Bei 60 Tagen müssen Montage, bei 61 Tagen Monatserste erscheinen.
2. Langsam weniger als einen Tag ziehen. Punkte, Kurven, Streuungsband und Linien müssen synchron folgen. Danach in beide Richtungen mit Schwung wischen.
3. Über den Jahreswechsel scrollen und die Beschriftung des Januars prüfen. Im Jahresfenster beide Pfeile und „Aktuell“ testen. Bei mehr als 365 Tagen muss der erste Eintrag erreichbar sein.
4. Zeitraum in beiden Auswahlleisten umstellen und die separate Kalenderwoche prüfen. Der Wochenvergleich soll seine Auswahl behalten.
