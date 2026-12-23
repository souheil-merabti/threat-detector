# Multi-Threaded Threat Detector

Desktop-Anwendung (Uni-Projekt, Modul DAC / Concurrency Programming,
Université Constantine 2), die URLs und Nachrichten regelbasiert auf
Bedrohungen prüft – in Sprint 2 mit echtem Multithreading.

## Was die Anwendung kann

- **Regelbasierte Analyse** von URLs und Nachrichten
  (`UrlRuleEngine`, `MessageRuleEngine`) mit Risikostufen
  LOW / MEDIUM / HIGH und Begründung pro Treffer
- **Batch-Scan aus CSV-Dateien** mit Fortschrittsanzeige,
  Laufzeit und Zeilen pro Sekunde
- **Multithreading:** Thread-Pool mit 1–64 Threads einstellbar
  (`ThreadPoolExecutor`), thread-sichere Zähler (`AtomicInteger`),
  Verlauf in `CopyOnWriteArrayList`, Ergebnisse bleiben in CSV-Reihenfolge
- **FailSafe-Engine:** Nach 5 Sekunden Timeout gilt ein Ergebnis als
  „Not Verified“ – niemals fälschlich als „Safe“
- **Abbrechen** eines laufenden Scans ohne Blockieren der Oberfläche;
  unfertige Zeilen werden „Not Verified“
- **Swing-GUI** mit Status pro Zeile (Waiting/Running/Done/Cancelled),
  Thread-Name und Risk Meter (1/5 bis 5/5)

## Benchmark

1000 Zeilen mit simulierter Latenz von 5 ms pro Zeile:

| Threads | Zeit |
|--------:|-----:|
| 1       | 5128 ms |
| 16      | 326 ms |

Ohne Wartezeit (reine lokale Regeln, 10.000 Zeilen in ca. 200 ms)
bringen Threads dagegen fast nichts – Details in `BENCHMARK.md`.

## Technik

- **Java 17**, Swing für die Oberfläche
- `java.util.concurrent`: `ThreadPoolExecutor`, `AtomicInteger`,
  `CopyOnWriteArrayList`, `SwingWorker` als Brücke zwischen
  Hintergrund-Threads und GUI
- Eigene Tests ohne Framework (z. B. `ConcurrentBatchScanTest`, 17/17 grün)

## Projektstruktur

```
src/
├── gui/       Swing-Oberfläche (MainWindow, RiskMeter, Tabellen …)
├── engine/    Regel-Engines und FailSafe-Engine
├── message/   Nachrichten-Analyse
├── model/     Datenmodelle (CsvRow, ScanResult, RiskLevel …)
└── service/   Batch-Scan (sequenziell + concurrent), CSV-Loader, Benchmark
```

## Was ich gelernt habe

- Warum Threads nur helfen, wenn es Wartezeit gibt (I/O, Latenz) –
  und bei reiner CPU-Arbeit kaum etwas bringen
- Race Conditions vermeiden: atomare Zähler statt `int++`,
  Ergebnis-Slots statt gemeinsamer Liste ohne Ordnung
- GUI-Regel in Swing: nie aus einem Hintergrund-Thread direkt
  die Oberfläche ändern – dafür gibt es `SwingWorker`
  (`doInBackground` / `publish` / `process`)

## Autor

Souheil Merabti, Constantine (Algerien).
