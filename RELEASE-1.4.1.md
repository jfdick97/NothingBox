# NothingBox 1.4.1 · RC1

Version 1.4.1, Revision 9. RC1 bezeichnet den Teststand auf dem Branch `release/1.4.1-rc1`. Das Menü zeigt zusätzlich den kurzen Git-Commit. Alle Varianten nutzen dieselbe Application-ID `de.jfd.straingauge` und dasselbe Datenformat wie 1.4.0.

Die Trendkarte berücksichtigt jetzt die letzten 21 Kalendertage einschließlich heute. Auch am Sonntag geht eine gerade eingetragene Woche sofort in den Vergleich ein.

## Passende APK auswählen

Installiere genau eine Datei. Jede APK enthält die vollständige Anwendung.

| APK | Geeignet für |
|---|---|
| `NothingBox-1.4.1-arm64-v8a.apk` | Aktuelle ARM64-Smartphones wie das Galaxy S23 |
| `NothingBox-1.4.1-armeabi-v7a.apk` | Android-Geräte mit 32-Bit-ARM-System |
| `NothingBox-1.4.1-x86_64.apk` | Android mit 64-Bit-x86-System, etwa ein entsprechender Emulator |
| `NothingBox-1.4.1-x86.apk` | Android mit 32-Bit-x86-System |
| `NothingBox-1.4.1-universal.apk` | Alle vier Architekturen, falls die passende ABI unbekannt ist |

Bei verbundenem Testgerät zeigt `adb shell getprop ro.product.cpu.abilist` die unterstützten ABIs in bevorzugter Reihenfolge. Die erste passende ABI wählen.

## Signierter Build in Android Studio

1. Im Projektordner mit `git status` lokale Änderungen prüfen und bei Bedarf sichern. Dann im Terminal ausführen.

   ```powershell
   git fetch origin
   git switch release/1.4.1-rc1
   git pull --ff-only origin release/1.4.1-rc1
   git rev-parse --short=8 HEAD
   ```

2. Gradle synchronisieren. Für den ersten Kandidaten einen sauberen Build verwenden. Vor einem Clean ältere APKs und R8-Mappings außerhalb des Build-Ordners sichern.
3. **Build → Generate Signed Bundle / APK → APK** öffnen. Modul **app**, bisherigen Keystore und denselben Schlüsselalias wie bei 1.4.0 auswählen. Zugangsdaten lokal belassen.
4. Variante **release** wählen und den Build starten. Die Aufgabe `collectReleaseApks` prüft die Bibliotheken, protokolliert die Dateigrößen in Bytes und kopiert die APKs nach `app/build/outputs/nothingbox/`. Der Assistent kann zusätzlich die ursprünglichen APKs im gewählten Zielordner ablegen.
5. Nur die fünf frisch signierten Dateien verwenden. Die zum Build gehörige Datei `app/build/outputs/mapping/release/mapping.txt` zusammen mit Commit und APKs privat archivieren. Sie wird zur Auflösung von R8-Stacktraces benötigt.

## Installation über eine bestehende Version

Bei einer bisherigen Release-Installation die mit demselben Schlüssel signierte APK auf dem Telefon öffnen und **Aktualisieren** wählen. Alternativ im Projektordner bei verbundenem Gerät mit USB-Debugging und ADB im Suchpfad ausführen:

```powershell
adb install -r ".\app\build\outputs\nothingbox\NothingBox-1.4.1-arm64-v8a.apk"
```

Der grüne Run-Pfeil verwendet üblicherweise die Debug-Variante. Für eine bisherige Debug-Installation mit demselben Debug-Schlüssel ist das der passende Weg. Bei einem Signaturkonflikt die Aufforderung zur Deinstallation abbrechen und die ursprüngliche Signatur prüfen.

## Build ohne Signierschlüssel

Unter Windows im Projektordner `.\gradlew.bat :app:assembleRelease` ausführen, unter Linux oder macOS `bash gradlew :app:assembleRelease`. Ohne Signierkonfiguration tragen die Dateien den Zusatz `-unsigned`. Sie dienen nur der Build-Prüfung. Ein normaler Debug-Build bleibt ohne R8 und erzeugt eine einzelne APK.

R8 optimiert den Java- und Kotlin-Code. Die OpenCV-Java-Schnittstelle bleibt für native Aufrufe erhalten. Die vorkompilierten OpenCV-Bibliotheken werden nach Architektur verteilt. Die Universal-APK enthält alle vier.

## Gerätetest für das Update von 1.4.0

- Vorher eine vollständige ZIP-Sicherung außerhalb der App speichern. Bestehende Installation behalten. Bei einer abweichenden Signatur den ursprünglichen Schlüssel prüfen.
- Auf dem S23 die signierte ARM64-APK über 1.4.0 installieren. Im Menü Version 1.4.1, Revision 9 und den erwarteten Commit prüfen.
- Gespeicherte Tage, Zusatznamen, Fotos und Sprache vergleichen. Einträge bearbeiten, App neu starten und Persistenz prüfen.
- Künstliches Testblatt und echtes Kamerafoto auswerten. Skalen und Faktoren prüfen. Einen Testscan speichern und erneut öffnen.
- In der Trendkarte prüfen, dass der Zeitraum heute endet und vor 20 Tagen beginnt. Für jede Messgröße mit mindestens vier Einträgen je 7-Tage-Zeitraum die drei 7-Tage-Mittelwerte vergleichen, sofern ein Trend angezeigt wird.
- Dashboard verschieben, Sprache wechseln, ZIP exportieren und in einer separaten Testinstallation importieren.
- Wenn verfügbar, die Universal-APK und die weiteren ABIs auf passenden Geräten oder Emulatoren testen. Je Test APK, Android-Version, Commit und Ergebnis festhalten.
