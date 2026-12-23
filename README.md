# Hospital Patient Priority Management System

**Data Structures – Individual Term Project 2026/2027 — Project 5**

A menu-driven Java application that manages an emergency department waiting room with a
**priority queue** (most urgent patient first, ties broken by arrival time) and compares it
with an ordinary **FIFO queue** on the same simulated patient stream. The project uses the
Princeton **algorithms, 4th edition** library (`lib/algs4.jar`) and includes an independently
implemented binary min-heap as the required "core algorithm from scratch".

| Item | Value |
| --- | --- |
| Student | Baran Can Köroğlu - 1007610 |
| Course | Data Structures (Individual Term Project 2026/2027) |
| Instructor | Asst. Prof. Dr. Afan Hasan |
| Teaching Assistant | Lorik Limani |
| Deadline | 27 December 2026, 23:59 |
| Selected project | **Project 5 – Hospital Patient Priority Management System** |
| Language / platform | Java 25 (JDK 25), console application |
| Required library | Princeton `algs4.jar` (bundled in `lib/algs4.jar`) |
| Dataset | 200 simulated patients in `data/patients.csv` (minimum required: 100) |
| Tests | 17 tests, all passing (`results/test_output.txt`) |
| Technical report | [`docs/Technical_Report.md`](docs/Technical_Report.md) (PDF: `docs/Technical_Report.pdf`) |
| GitHub repository | <https://github.com/Barancan111/data-structures-project> |

---

## 1. Highlights

- **Priority waiting room** ordered by a `java.util.Comparator`: lower urgency number first
  (`1 = Critical` … `5 = Non-urgent`), then earlier arrival time, then patient ID.
- **Own core data structure:** `BinaryHeapPriorityQueue` — an array-based binary min-heap
  written completely from scratch (`swim`, `sink`, dynamic resizing, comparator support,
  comparison counter, non-destructive ordered snapshot).
- **Required comparison:** the same patient stream is simulated twice with one unchanged
  engine (`SimulationEngine`) — once with the priority queue and once with a FIFO queue
  (`algs4 Queue`). The own heap result is also verified against `algs4 MinPQ` and matches
  exactly (same order, start times and waiting times).
- **algs4 classes used:** `MinPQ`, `MaxPQ`, `Queue`, `SeparateChainingHashST`, `Merge`,
  `Stopwatch`, `In`-compatible file reading is handled by `java.nio` with UTF-8 validation.
- **Full expected functionality:** patient registration with validation, treating the next
  patient, priority-ordered waiting list, lookup by ID, treated-patient log, end-of-shift
  reports (average and maximum waiting time per urgency level, longest waits), and the
  policy comparison.
- **Reproducible results:** deterministic dataset generator (seed 2026), 17 self-contained
  tests, benchmark with medians of repeated trials, saved console transcripts, and SVG
  charts generated from real program output.

![Average waiting time by urgency level – priority queue vs FIFO](results/chart_wait_by_urgency.svg)

---

## 2. Repository Structure

```
HospitalPatientPrioritySystem/
├── .idea/                          IntelliJ IDEA shared project configuration
│   ├── libraries/algs4.xml         algs4 library -> lib/algs4.jar
│   ├── runConfigurations/          run buttons: Main, Tests, Generator, Benchmark, Charts
│   ├── encodings.xml, misc.xml, modules.xml
├── HospitalPatientPrioritySystem.iml
├── lib/
│   └── algs4.jar                   official Princeton algs4 library (bundled)
├── data/
│   ├── patients.csv                200 simulated patients (seed 2026) – the project dataset
│   ├── invalid_sample.csv          duplicate-ID sample used by the error-handling demo
│   └── invalid_format.csv          malformed-row sample used by the error-handling demo
├── src/hospital/
│   ├── app/                        Main, HospitalConsoleApp, ConsoleFormatter
│   ├── model/                      Patient, PatientStatus, PatientComparator,
│   │                               ArrivalComparator, WaitingTimeComparator
│   ├── structures/                 PatientQueue, BinaryHeapPriorityQueue (own core),
│   │                               Algs4MinPQAdapter, FifoPatientQueue
│   ├── core/                       HospitalPrioritySystem, SimulationEngine, SimulationResult,
│   │                               PolicyComparison, ComparisonResult, ReportService
│   ├── io/                         PatientCsvReader, PatientDatasetGenerator
│   └── benchmark/                  PerformanceBenchmark, BenchmarkChartGenerator
├── test/hospital/test/
│   └── HospitalSystemTest.java     17 tests, no external test framework needed
├── scripts/                        PowerShell helpers + saved console input scripts
│   ├── build.ps1, run_tests.ps1, run_app.ps1, run_benchmark.ps1
│   ├── regenerate_results.ps1      rebuilds every generated file in data/ and results/
│   ├── export_report.ps1           docs/Technical_Report.md -> self-contained HTML + PDF
│   ├── render_diagrams.ps1         docs/diagrams/*.mmd -> PNG (Mermaid, needs internet)
│   └── demo_input.txt, comparison_input.txt, error_handling_input.txt
├── results/
│   ├── console_demo.txt            full interactive session transcript (200+ patients)
│   ├── policy_comparison_200.txt   priority vs FIFO comparison for the 200-patient dataset
│   ├── error_handling_demo.txt     validation and error-handling transcript
│   ├── test_output.txt             test-suite output (17 passed)
│   ├── generator_output.txt        dataset generator output
│   ├── benchmark_output.txt        benchmark console table
│   ├── benchmark_results.csv       benchmark measurements (median of 5 trials)
│   └── chart_*.svg                 four charts generated from the real results
├── docs/
│   ├── Technical_Report.md         full technical report (11 required sections)
│   ├── Technical_Report.pdf        printable report, 39 pages (cover, TOC, 11 sections, appendices)
│   ├── Technical_Report.html       self-contained HTML with embedded CSS, diagrams and charts
│   ├── report.css                  print stylesheet used for the HTML/PDF export
│   └── diagrams/                   Mermaid sources (*.mmd) and rendered PNGs:
│                                   class, state and sequence diagrams (Section 4)
├── README.md
└── .gitignore
```

---

## 3. Quick Start in IntelliJ IDEA

The project is pre-configured as an IntelliJ IDEA module (same layout as the course setup):

1. Open **IntelliJ IDEA → File → Open** and select this folder
   (`HospitalPatientPrioritySystem` / `Varsayılan Proje`). Choose **Trust Project** if asked.
2. The project SDK is named `temurin-25` (JetBrains Runtime / Temurin JDK 25 installed on this
   machine). If IntelliJ shows a different SDK on another computer, go to
   **File → Project Structure → Project → SDK** and select any JDK 17 or newer
   (the bundled `lib/algs4.jar` is already attached as a project library).
3. Use the shared run configurations (top-right drop-down or **Run → Edit Configurations**):

| Run configuration | Main class | What it does |
| --- | --- | --- |
| `1. Console App (Main)` | `hospital.app.Main` | Interactive menu-driven application |
| `2. Run All Tests (17 tests)` | `hospital.test.HospitalSystemTest` | Runs the complete test suite |
| `3. Generate Dataset (200 patients)` | `hospital.io.PatientDatasetGenerator` | Regenerates `data/patients.csv` |
| `4. Performance Benchmark` | `hospital.benchmark.PerformanceBenchmark` | Runs the benchmark, writes CSV |
| `5. Generate Report Charts` | `hospital.benchmark.BenchmarkChartGenerator` | Generates the SVG charts |

All configurations use the project root as working directory, so relative paths such as
`data/patients.csv` work without changes.

> **IntelliJ console input:** after starting `1. Console App (Main)`, type the menu number and
> press **Enter** in the Run tool window. The default dataset is loaded automatically on start.

---

## 4. Command-Line Usage (Windows PowerShell)

All commands are run from the project root. PowerShell 5 requires `;` between classpath entries
(on Linux/macOS use `:` instead).

```powershell
# Compile all main and test sources into out\classes
$files = Get-ChildItem src, test -Recurse -Filter *.java | ForEach-Object { $_.FullName }
New-Item -ItemType Directory -Force -Path 'out\classes' | Out-Null
javac -encoding UTF-8 -cp 'lib\algs4.jar' -d 'out\classes' $files

# Run the interactive console application
java -cp 'out\classes;lib\algs4.jar' hospital.app.Main

# Run the test suite
java -cp 'out\classes;lib\algs4.jar' hospital.test.HospitalSystemTest

# Generate a dataset (count, output CSV, seed) – defaults: 200, data/patients.csv, 2026
java -cp 'out\classes;lib\algs4.jar' hospital.io.PatientDatasetGenerator 200 data/patients.csv 2026

# Run the performance benchmark (writes results/benchmark_results.csv)
java -cp 'out\classes;lib\algs4.jar' hospital.benchmark.PerformanceBenchmark

# Regenerate the SVG charts from the benchmark CSV and the dataset
java -cp 'out\classes;lib\algs4.jar' hospital.benchmark.BenchmarkChartGenerator
```

Helper scripts automate the same steps:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build.ps1
powershell -ExecutionPolicy Bypass -File scripts\run_tests.ps1
powershell -ExecutionPolicy Bypass -File scripts\run_app.ps1
powershell -ExecutionPolicy Bypass -File scripts\run_benchmark.ps1
powershell -ExecutionPolicy Bypass -File scripts\regenerate_results.ps1   # everything above
powershell -ExecutionPolicy Bypass -File scripts\export_report.ps1        # rebuild report HTML + PDF
```

`export_report.ps1` needs Pandoc 3.x on `PATH` (or set `$env:PANDOC` to `pandoc.exe`); the PDF is
printed with headless Edge or Chrome. The already generated `docs/Technical_Report.html` and
`docs/Technical_Report.pdf` are included in the project, so this step is only needed after
editing the report. `render_diagrams.ps1` is only needed after editing a `.mmd` diagram.

Running the console app with a redirected input file reproduces the saved transcripts:

```powershell
Get-Content scripts\demo_input.txt | java -cp 'out\classes;lib\algs4.jar' hospital.app.Main
```

---

## 5. Console Menu

```
 1. Load patients from a CSV file
 2. Register a new patient
 3. Show the waiting list (priority order)
 4. Treat the next patient
 5. Look up a patient by ID
 6. Show the treated-patient log
 7. Session report (treated patients and waiting times)
 8. Compare priority queue vs. FIFO queue (full-shift simulation)
 9. Generate a random patient dataset
10. Run the performance benchmark
 0. Exit
```

The status bar above the menu always shows the shift clock, registered / waiting / scheduled /
treated counts. The simulated clock starts at **08:00 (minute 0)**. A patient is admitted to the
waiting room when the clock reaches the arrival time; each treatment advances the clock by the
urgency-dependent service time (30 / 20 / 15 / 10 / 5 minutes for levels 1–5). Clock values past
midnight are printed with a day suffix, e.g. `02:10+2d`.

Example from `results/console_demo.txt` (treating the first two patients):

```
 TREATED NEXT PATIENT
 Patient            : P0001 - Busra Tekin
 Urgency            : 1 - Critical  (service time 30 min)
 Arrived            : 08:00 (minute 0)
 Treatment start    : 08:00 (minute 0)
 Waiting time       : 0 min
 Treatment finishes : 08:30 (minute 30)

Queue status -> waiting: 16, scheduled: 183, treated: 1 | Shift time: 08:30 (minute 30)
```

The second treatment picks `P0015` (Critical, arrived 08:27) ahead of less urgent patients who
arrived earlier — the priority queue in action.

---

## 6. Dataset

`data/patients.csv` contains **200 simulated patient records** generated by
`PatientDatasetGenerator` with seed **2026** (the brief requires at least 100):

```csv
id,name,urgency,arrivalTime
P0001,Busra Tekin,1,0
P0002,Emre Cetin,3,0
P0003,Ibrahim Aydin,4,1
...
P0200,Mustafa Demir,4,479
```

| Field | Meaning |
| --- | --- |
| `id` | Unique patient ID (`P0001` … `P0200`); lookup is case-insensitive |
| `name` | Patient name (ASCII first + last name) |
| `urgency` | 1 = Critical, 2 = Emergency, 3 = Urgent, 4 = Standard, 5 = Non-urgent |
| `arrivalTime` | Minutes after 08:00 (shift window 0..479, i.e. 08:00–15:59) |

Urgency distribution of the bundled dataset: Critical **11**, Emergency **41**, Urgent **52**,
Standard **57**, Non-urgent **39** (total **200**). The generator picks urgency with
probabilities 8 / 17 / 25 / 30 / 20 %, draws arrival minutes uniformly from 0..479, sorts
records by arrival time, and always reproduces the same dataset for the same seed.

The CSV reader also accepts files without a header, ignores blank lines, strips a UTF-8 BOM,
and reports every format problem with its line number (e.g. `Invalid CSV at line 3: ...`).

---

## 7. Data Structures and Algorithms

### 7.1 Where each structure is used

| Role in the system | Structure / algorithm | Origin |
| --- | --- | --- |
| **Own core implementation** — priority waiting room used in the required comparison | `BinaryHeapPriorityQueue` (array-based binary min-heap, `swim` / `sink`, 1-based array, dynamic array resizing) | **Written from scratch** (`src/hospital/structures/BinaryHeapPriorityQueue.java`) |
| Priority waiting room in the interactive system | `algs4 MinPQ<Patient>` with `PatientComparator` | algs4 library |
| Scheduled (future) arrivals queue | `algs4 MinPQ<Patient>` with `ArrivalComparator` | algs4 library |
| FIFO baseline queue (policy comparison) and FIFO treated-patient log | `algs4 Queue<Patient>` (linked-list queue) | algs4 library |
| Patient lookup by ID | `algs4 SeparateChainingHashST<String, Patient>` (hash symbol table, O(1) average) | algs4 library |
| Longest-waits full ordering | `algs4 Merge.sort` (stable top-down mergesort, O(N log N)) over a `Comparable` wrapper | algs4 library |
| Top-k longest waits ("top 5" report, "top 3" in comparison) | `algs4 MaxPQ<Patient>` with `WaitingTimeComparator` | algs4 library |
| Verification of the own heap | `algs4 MinPQ<Patient>` runs the same simulation and must match exactly | algs4 library |
| Arrival-order listing for full-shift comparison | ArrayList + `ArrivalComparator` sort (consistency helper) | JDK |
| Benchmark timing | `algs4 Stopwatch` | algs4 library |
| Ordering | `java.util.Comparator`: `PatientComparator`, `ArrivalComparator`, `WaitingTimeComparator` | JDK |

> **Note on "HashST":** algs4 does not ship a class named `HashST`. The library's hash symbol
> table is `SeparateChainingHashST`, which fills the hash-table lookup role requested in the
> brief and is used for `put / get / contains / keys / size`.

### 7.2 Own core algorithm: `BinaryHeapPriorityQueue`

- The heap is a complete binary tree stored in a **1-based array**: index `1` is the
  highest-priority patient; children of `k` are `2k` and `2k+1`; parent of `k` is `k/2`.
- `add` appends the patient at the end and **swims** it up while it has higher priority than
  its parent — at most ⌊log₂ N⌋ exchanges, **O(log N)**.
- `removeNext` returns the root, moves the last element to the root, and **sinks** it by
  exchanging with the smaller child — **O(log N)**.
- `peekNext` returns the root in **O(1)**.
- The array doubles when full and halves when only 1/4 used → **O(N)** space, amortized O(1)
  resizing.
- `snapshotInOrder()` drains a private copy (non-destructive) to display the whole waiting list
  in removal order; `isMinHeapOrdered()` and `getComparisons()` support tests and the empirical
  analysis.
- Ties are handled by the comparator: urgency ascending → arrival time ascending → patient ID.

| Operation | Worst case | Notes |
| --- | --- | --- |
| `add` (insert) | O(log N) | ≤ 1 comparison per level while swimming |
| `removeNext` (delete-min) | O(log N) | 2 comparisons per level + 1 root access |
| `peekNext` | O(1) | |
| `snapshotInOrder` | O(N log N) | non-destructive, used only for display/reports |
| `isMinHeapOrdered` (test/debug) | O(N) | |
| Memory | O(N) | 1-based array with resizing |

### 7.3 Simulation model

One doctor processes a stream of patients during a simulated shift that starts at 08:00. When
the doctor is free, every patient whose arrival time has been reached enters the waiting queue;
the queue policy decides who is treated next. Treatment duration depends on urgency
(1 → 30 min, 2 → 20 min, 3 → 15 min, 4 → 10 min, 5 → 5 min). Waiting time is
`startTime − arrivalTime` (never negative). If the waiting room is empty the clock jumps to the
next scheduled arrival. With one doctor and 200 patients the total workload is about
2,695 minutes, so the simulated shift runs past midnight; this is expected and is only a
property of the simulated workload, not of the data structures.

---

## 8. Required Comparison: Priority Queue vs FIFO Queue

`PolicyComparison` runs `SimulationEngine` three times on the **same** patient stream:
priority policy with the own binary heap, FIFO policy with `algs4 Queue`, and priority policy
with `algs4 MinPQ` as a correctness check. The complete report for the 200-patient dataset is
in [`results/policy_comparison_200.txt`](results/policy_comparison_200.txt).

| Urgency | Label | Treated | PQ avg wait (min) | FIFO avg wait (min) | Avg difference | PQ max | FIFO max |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | Critical | 11 | **24.18** | 944.64 | −920.45 | **71** | 1707 |
| 2 | Emergency | 41 | **476.37** | 1061.12 | −584.76 | **659** | 2164 |
| 3 | Urgent | 52 | 1275.02 | 1212.71 | +62.31 | 1441 | 2181 |
| 4 | Standard | 57 | 1971.91 | 1135.68 | +836.23 | 2026 | 2206 |
| 5 | Non-urgent | 39 | 2376.23 | 1053.15 | +1323.08 | 2494 | 2194 |
| | **All patients** | **200** | 1455.85 | 1113.83 | +342.02 | 2494 | 2206 |
| | **Critical (levels 1–2)** | **52** | **380.71** | 1036.48 | **−655.77** | **659** | 2164 |

Change in average waiting time (priority queue relative to FIFO):

| Group | Change |
| --- | ---: |
| Level 1 – Critical | **97.4 % less** |
| Level 2 – Emergency | **55.1 % less** |
| Level 3 – Urgent | 5.1 % more |
| Level 4 – Standard | 73.6 % more |
| Level 5 – Non-urgent | 125.6 % more |
| Critical levels 1–2 | **63.3 % less** |
| All patients | 30.7 % more |

**Interpretation.** The priority queue does not reduce total workload — the same 200 patients
receive the same total service time — it reorders who is treated first. Critical and emergency
patients wait far less (critical maximum wait drops from 1,707 to 71 minutes), while
non-urgent patients wait longer. The overall average wait increases by 30.7 % because many
lower-urgency patients are deliberately deferred. This is the intended triage trade-off.
Longest waits under the priority policy belong to non-urgent patients (`P0006`, 2,494 min);
under FIFO they belong to the last arrivals of the day. The own binary heap and `algs4 MinPQ`
produce **identical** treatment order and waiting times (`matches: YES`).

---

## 9. Performance Benchmark

`PerformanceBenchmark` measures, for N = 1,000 … 64,000 (median of 5 trials, inner repetitions
to amortize the 1 ms resolution of `algs4 Stopwatch`), the time to insert all N patients and
remove all of them for the own heap, `algs4 MinPQ` and `algs4 Queue`, the end-to-end simulation
time under both policies, and the comparator calls of the own heap. Full output:
[`results/benchmark_output.txt`](results/benchmark_output.txt),
[`results/benchmark_results.csv`](results/benchmark_results.csv).

| N | Own heap ins+rem (ms) | algs4 MinPQ ins+rem (ms) | FIFO add+rem (ms) | PQ simulation (ms) | FIFO simulation (ms) | Own heap comparisons |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1,000 | 0.108 | 0.117 | 0.017 | 0.250 | 0.133 | 16,890 |
| 2,000 | 0.217 | 0.233 | 0.017 | 0.500 | 0.267 | 37,668 |
| 4,000 | 0.600 | 0.633 | 0.033 | 1.300 | 0.633 | 83,410 |
| 8,000 | 1.467 | 1.467 | 0.200 | 2.800 | 1.400 | 182,850 |
| 16,000 | 4.000 | 4.375 | 0.250 | 7.750 | 3.625 | 397,488 |
| 32,000 | 14.000 | 15.500 | 0.750 | 23.500 | 12.500 | 859,358 |
| 64,000 | 39.500 | 42.000 | 2.000 | 63.000 | 27.500 | 1,845,833 |

Key observations:

- **Heap vs FIFO:** at N = 64,000 the own heap needs 39.5 ms for all inserts and removals while
  the FIFO queue needs about 2 ms — the heap pays a logarithmic factor per operation. FIFO is
  O(1) per operation; a binary heap is O(log N).
- **Own heap vs algs4 MinPQ:** the own implementation is in the same performance class as the
  library heap (39.5 ms vs 42.0 ms at N = 64,000) and produced exactly the same removal order
  in all tests.
- **Simulation overhead:** the priority-policy simulation takes about 2× the FIFO simulation
  time at large N (63.0 ms vs 27.5 ms at N = 64,000), because every arriving patient goes
  through the binary heap. For the actual 200-patient dataset all operations take well under a
  millisecond — the algorithmic difference only becomes visible at large scale.
- **Growth of comparisons:** comparator calls grow as `c · N log₂ N` with c ≈ 1.70–1.81
  (mean 1.757); per heap operation that is about `0.85–0.90 · log₂ N` comparisons (8.4 at
  N = 1,000 up to 14.4 at N = 64,000), confirming the theoretical O(log N) per operation and
  O(N log N) for N insertions plus N removals.

| N | Own total (ms) | algs4 total (ms) | FIFO total (ms) | PQ sim (ms) | FIFO sim (ms) | Calls / (N log₂ N) | Calls / (2N) |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1,000 | 0.108 | 0.117 | 0.017 | 0.250 | 0.133 | 1.695 | 8.445 |
| 2,000 | 0.217 | 0.233 | 0.017 | 0.500 | 0.267 | 1.718 | 9.417 |
| 4,000 | 0.600 | 0.633 | 0.033 | 1.300 | 0.633 | 1.743 | 10.426 |
| 8,000 | 1.467 | 1.467 | 0.200 | 2.800 | 1.400 | 1.763 | 11.428 |
| 16,000 | 4.000 | 4.375 | 0.250 | 7.750 | 3.625 | 1.779 | 12.422 |
| 32,000 | 14.000 | 15.500 | 0.750 | 23.500 | 12.500 | 1.794 | 13.427 |
| 64,000 | 39.500 | 42.000 | 2.000 | 63.000 | 27.500 | 1.806 | 14.421 |

Charts generated from the CSV by `BenchmarkChartGenerator`:

- [`results/chart_queue_processing.svg`](results/chart_queue_processing.svg) — queue processing time (own heap vs algs4 vs FIFO)
- [`results/chart_simulation_time.svg`](results/chart_simulation_time.svg) — end-to-end simulation time
- [`results/chart_heap_comparisons.svg`](results/chart_heap_comparisons.svg) — measured comparator calls vs reference `N log N`

---

## 10. Complexity Summary

| Operation | Own binary heap (worst case) | algs4 MinPQ | FIFO algs4 Queue | algs4 hash ST (average) |
| --- | --- | --- | --- | --- |
| Insert / enqueue / put | O(log N) | O(log N) | O(1) | O(1) |
| Remove highest priority / dequeue | O(log N) | O(log N) | O(1) | — |
| Peek next | O(1) | O(1) | O(1) | — |
| Lookup patient by ID | — | — | — | O(1) average (O(N) worst case) |
| Build waiting list snapshot | O(N log N) copy-drain | O(N log N) | O(N) iteration | O(N) keys |
| Full shift simulation (N patients) | O(N log N) | O(N log N) | O(N) queue work (+ O(N log N) arrival MinPQ) | — |
| Longest-waits ordering (`Merge.sort`) | — | — | — | O(N log N) |
| Top-k longest waits (`MaxPQ`) | — | — | — | O(N + k log N) |
| Memory | O(N) | O(N) | O(N) | O(N) |

Detailed derivations, the complete UML model and the testing methodology are in the technical
report.

---

## 11. Testing

Run in IntelliJ with **`2. Run All Tests (17 tests)`** or from the command line:

```powershell
java -cp 'out\classes;lib\algs4.jar' hospital.test.HospitalSystemTest
```

The suite is self-contained (no JUnit download needed), prints `[PASS]` / `[FAIL]` per test,
and exits with code 1 if anything fails. Result of the latest run
([`results/test_output.txt`](results/test_output.txt)):

```
Tests passed: 17, failed: 0, total: 17
Total test-suite execution time: 0.37 s (includes one benchmark smoke run)
```

| # | Test | What it verifies |
| ---: | --- | --- |
| 01 | Patient validation, status transitions, service times | Trimming, field validation, urgency 1–5, service times, `markWaiting` / `markTreated` state rules, illegal transitions, copy |
| 02 | Comparator ordering | Priority order (urgency, arrival, ID), arrival order, MaxPQ waiting-time order on ties, actual `MaxPQ` removal order |
| 03 | Own binary heap priority order | 60 random inserts with heap-property check after every operation, sorted removal order, peek, size, empty underflow |
| 04 | Own heap resizing, duplicates, clear, underflow | Growth to 300 and shrink back (array resize paths), duplicate keys, equal keys tie-broken by ID, `clear`, null rejection |
| 05 | Own heap non-destructive snapshot | `snapshotInOrder` does not change size, comparator counter, heap order or peek; snapshot equals removal order |
| 06 | Own heap vs `algs4 MinPQ` | 300 patients with many ties: identical insertion size, snapshot order and removal order |
| 07 | FIFO queue | Enqueue/dequeue order ignores urgency, peek, snapshot, clear, empty underflow, null rejection |
| 08 | Crafted priority vs FIFO scenario | Hand-calculated treatment order and waiting times for 5 patients under both policies (e.g. critical patient waits 20 min under FIFO and 0 under priority) |
| 09 | Simulation statistics and edge cases | Empty stream, single patient (doctor idle until arrival), invalid arguments, manual average/max/total/completion checks, range queries |
| 10 | Interactive system workflow | Register walk-ins and future arrivals, admission at clock time, lookup normalization, duplicate rejection, queue position, treating in order, failed load keeps state, reload resets clock, `clear` |
| 11 | Interactive system vs batch engine | All 200 generated patients treated through the menu engine in the same order and with the same waits as `SimulationEngine` |
| 12 | Policy comparison on the dataset | Own heap matches algs4, all 200 treated, same counts per level, critical average and max wait reduced, non-urgent wait increased, input objects untouched, empty comparison |
| 13 | Generated dataset properties | 100-patient generation ≥ 100, unique IDs, sorted arrivals inside the shift, determinism for equal seeds, all 5 urgency levels in the 200-patient dataset, invalid counts, `data/patients.csv` ≥ 100 valid records |
| 14 | CSV reader — valid files | BOM + header + blank lines, headerless file, empty file, nested writer/reader round trip |
| 15 | CSV reader — invalid files | Wrong column count, non-numeric urgency/arrival, urgency out of range, negative arrival, blank ID/name, message contains line number, missing file |
| 16 | ReportService | `Merge.sort` longest-first order with ties, `MaxPQ` top-k for k = 2, 10, 0, original list untouched, untreated patient and negative k rejected |
| 17 | Benchmark smoke test | Small 128/512 benchmark returns finite non-negative timings, more comparisons for more patients, CSV format, invalid sizes/trials rejected |

Additional error-handling evidence from the console application is saved in
[`results/error_handling_demo.txt`](results/error_handling_demo.txt) (non-numeric menu input,
out-of-range option, missing file, duplicate IDs in a dataset, malformed CSV row, unknown
patient lookup, duplicate registration, blank-free ID lookup).

---

## 12. Results and Evidence Files

| File | Content |
| --- | --- |
| [`results/console_demo.txt`](results/console_demo.txt) | 26-step scripted menu session: waiting lists, treatments, lookups, log, session report, registration with invalid urgency retry, policy comparison, exit |
| [`results/policy_comparison_200.txt`](results/policy_comparison_200.txt) | Full comparison report for the bundled 200-patient dataset |
| [`results/error_handling_demo.txt`](results/error_handling_demo.txt) | Invalid inputs and error messages produced by the console app |
| [`results/test_output.txt`](results/test_output.txt) | Latest test run (17 / 17 passed) |
| [`results/benchmark_output.txt`](results/benchmark_output.txt), [`results/benchmark_results.csv`](results/benchmark_results.csv) | Benchmark table and raw CSV |
| [`results/generator_output.txt`](results/generator_output.txt) | Dataset generator summary (counts per urgency) |
| [`results/chart_wait_by_urgency.svg`](results/chart_wait_by_urgency.svg), [`chart_queue_processing.svg`](results/chart_queue_processing.svg), [`chart_simulation_time.svg`](results/chart_simulation_time.svg), [`chart_heap_comparisons.svg`](results/chart_heap_comparisons.svg) | Charts for the report |

All files above are deterministic outputs of `scripts/regenerate_results.ps1`; benchmark timings
are machine-dependent and will vary slightly between runs.

---

## 13. Technical Report

The full report (introduction, problem definition, requirements, design & UML, algorithms,
implementation, comparison & complexity analysis, testing, performance evaluation, conclusion,
references) is in [`docs/Technical_Report.md`](docs/Technical_Report.md). A ready-to-submit
printable version is provided as [`docs/Technical_Report.pdf`](docs/Technical_Report.pdf)
(39 pages, A4; the same content is also available as a self-contained
[`docs/Technical_Report.html`](docs/Technical_Report.html)).

The PDF includes a cover block, abstract, table of contents, 11 numbered sections, 27 tables,
the three UML diagrams and four charts. The cover block in `docs/Technical_Report.md` is
filled in with the student information (Baran Can Köroğlu - 1007610), the submission date and
the GitHub repository link; if you edit the report, re-run `scripts\export_report.ps1` to
regenerate the HTML and PDF files.

---

## 14. Publishing the Project on GitHub

The project is published as a private (course) repository at
<https://github.com/Barancan111/data-structures-project>. The repository contains the source
packages, datasets, tests, scripts, results and documentation, and its commit history is
grouped by development area (model, data structures, core logic, I/O, UI, benchmark, tests,
results and documentation).

To clone it on another computer and keep working on it:

```bash
git clone https://github.com/Barancan111/data-structures-project.git
cd data-structures-project
powershell -ExecutionPolicy Bypass -File scripts\run_tests.ps1
```

After making changes, publish them with a normal commit and push:

```bash
git add .
git commit -m "Describe the change"
git push
```

---

## 15. Submission Checklist

- [x] Source code, datasets, README, tests and technical report are organized in one project
      folder and in the submission ZIP.
- [x] Project compiles and all 17 tests pass (`scripts\run_tests.ps1`, 17 / 17 passed).
- [x] Menu options are demonstrated in `results\console_demo.txt` and
      `results\error_handling_demo.txt`; the app can be run in IntelliJ IDEA with
      `1. Console App (Main)` (or `scripts\run_app.ps1`).
- [x] Report cover page is filled in with the student information (Baran Can Köroğlu - 1007610),
      the date and the GitHub repository link, and the PDF/HTML report is regenerated.
- [x] GitHub repository link is set in the report and README
      (<https://github.com/Barancan111/data-structures-project>) and the commits are pushed.
- [ ] Make the repository accessible to the teaching staff (currently private: change it to
      public or add the instructor/TA as a collaborator) as requested in the course
      announcement.
- [ ] Upload the single ZIP file to OneDrive, test the share link, and submit the link
      through Microsoft Forms before **27 December 2026, 23:59**.

---

## 16. Notes and Limitations

- The waiting-room model has a single doctor and deterministic service times per urgency
  level; it is a discrete-event simulation designed to demonstrate data-structure behaviour,
  not a clinical scheduling tool.
- `algs4.jar` is bundled to satisfy the "required library" rule and make the project
  self-contained. Class files are loaded from `edu.princeton.cs.algs4.*`.
- The project uses Java 17+ features (switch expressions, `instanceof` patterns, records are
  not required) and was compiled and tested with JDK 25.
- The simulated 200-patient workload is heavier than one 8-hour shift (≈ 2,695 patient-minutes
  of treatment), so late treatments occur on the following day; the clock display marks these
  with a `+1d` / `+2d` suffix.
