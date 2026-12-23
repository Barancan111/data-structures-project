# Hospital Patient Priority Management System

## Technical Report — Data Structures Individual Term Project 2026/2027 (Project 5)

| | |
| --- | --- |
| **Student** | Baran Can Köroğlu - 1007610 |
| **Course** | Data Structures — Individual Term Project 2026/2027 |
| **Instructor** | Asst. Prof. Dr. Afan Hasan |
| **Teaching Assistant** | Lorik Limani |
| **Selected project** | Project 5 — Hospital Patient Priority Management System |
| **Submission deadline** | 27 December 2026, 23:59 |
| **GitHub repository** | [https://github.com/Barancan111/data-structures-project](https://github.com/Barancan111/data-structures-project) |
| **Date** | 24 December 2026 |

### Abstract

This report presents the design, implementation, testing and evaluation of a
menu-driven **Hospital Patient Priority Management System** written in Java with the
Princeton *algorithms, 4th edition* (`algs4`) library. The emergency department waiting room
is managed by a priority queue ordered with a `java.util.Comparator`: lower urgency number
first (1 = critical … 5 = non-urgent), ties broken by earlier arrival time and finally by
patient ID. The core data structure — an array-based binary min-heap — is implemented
independently from scratch (`BinaryHeapPriorityQueue`) with `swim`, `sink`, dynamic resizing,
a comparison counter and a non-destructive ordered snapshot. The system additionally uses
`algs4 MinPQ`, `MaxPQ`, `Queue`, `SeparateChainingHashST`, `Merge` and `Stopwatch`. On a
deterministic 200-patient dataset, the priority policy treats critical and emergency patients
(levels 1–2) **63.3 % sooner on average** than an ordinary FIFO queue over the identical
patient stream (average wait 380.71 min vs. 1036.48 min; maximum wait 659 min vs. 2164 min),
while non-urgent patients intentionally wait longer. The own heap produced exactly the same
treatment order and waiting times as `algs4 MinPQ`. Seventeen automated tests pass. In the
performance benchmark (N = 1,000 … 64,000), the own heap's measured comparator calls follow
the theoretical `c · N log₂ N` curve (mean c = 1.757) and its run time is in the same range
as the library heap, whereas the O(1)-per-operation FIFO queue is about 20× faster than the
heap at N = 64,000. All results are reproducible from the bundled scripts.

---

## Table of Contents

1. [Introduction and Objectives](#1-introduction-and-objectives)
2. [Problem Definition](#2-problem-definition)
3. [Functional Requirements](#3-functional-requirements)
4. [System Design and UML](#4-system-design-and-uml)
5. [Selected Algorithms and Data Structures](#5-selected-algorithms-and-data-structures)
6. [Implementation Details](#6-implementation-details)
7. [Algorithm Comparison and Complexity Analysis](#7-algorithm-comparison-and-complexity-analysis)
8. [Testing Methodology and Results](#8-testing-methodology-and-results)
9. [Performance Evaluation](#9-performance-evaluation)
10. [Conclusion and Possible Improvements](#10-conclusion-and-possible-improvements)
11. [References](#11-references)

---

## 1. Introduction and Objectives

### 1.1 Background and Motivation

Emergency departments do not serve patients strictly in arrival order. A patient with chest
pain must be seen before a patient with a minor complaint who arrived earlier. The data
structure that naturally models this rule is a **priority queue**: every arriving patient is
inserted with a priority, and the next patient treated is always the one with the highest
priority currently waiting. A priority queue is conventionally implemented as a **binary
heap**, which supports insertion and removal of the highest-priority element in O(log N)
time and inspection of the next element in O(1). A **FIFO queue** (first in, first out) is
the traditional and simplest alternative: every operation is O(1), but urgency is ignored.
Choosing between the two is therefore a genuine engineering trade-off between algorithmic
cost per operation and the quality (fairness) of the service order.

### 1.2 Objectives

The project was carried out to achieve the following objectives:

1. Model a realistic emergency department waiting room with patients described by ID, name,
   urgency level (1 = critical … 5 = non-urgent), arrival time and status.
2. Manage the waiting room with a priority queue ordered by a `java.util.Comparator`
   (urgency first, then arrival time) and support registration, treating the next patient,
   waiting-list display, lookup by ID, treated-patient log and end-of-shift reports.
3. Independently implement **at least one core algorithm/data structure from scratch** — the
   array-based binary min-heap priority queue `BinaryHeapPriorityQueue`.
4. Use the required Princeton `algs4` library and at least three relevant data structures or
   algorithms (`MinPQ`, `MaxPQ`, `Queue`, `SeparateChainingHashST`, `Merge`, `Stopwatch`).
5. Perform the required comparison between a priority queue and an ordinary FIFO queue on the
   same patient stream, report average and maximum waiting time per urgency level, and explain
   the O(log N) heap versus O(1) FIFO costs.
6. Provide input validation and error handling, an object-oriented design and a menu-driven
   console interface.
7. Test the system with meaningful tests including edge cases, record execution times and
   evaluate performance on several dataset sizes (N up to 64,000).
8. Produce complete documentation (README, technical report, diagrams, charts and raw output
   files) and deliver a repository-style project folder ready for the course submission.

### 1.3 Scope: Why Project 5

Of the suggested projects, Project 5 was selected because it concentrates on the core
data-structure topics of the course — priority queues/heaps, queues, hash symbol tables and
sorting — without requiring graph algorithms, external datasets or a graphical interface. Its
output is deterministic and easy to verify by hand, which makes correctness arguments and the
priority-vs-FIFO comparison particularly clear.

### 1.4 Structure of the Report

Section 2 formalises the problem; Section 3 lists functional and non-functional requirements;
Section 4 presents the architecture and UML diagrams; Section 5 explains the selected
algorithms and data structures; Section 6 describes implementation details; Section 7
analyses the priority-queue versus FIFO comparison and complexity; Section 8 reports the
testing process and results; Section 9 evaluates performance empirically; Section 10
concludes and suggests improvements; Section 11 lists references.

---

## 2. Problem Definition

### 2.1 Informal Statement

An emergency department is staffed by **one doctor** during a simulated shift that starts at
08:00. A stream of 200 simulated patients is known in advance (or new patients may be
registered interactively). Each patient has an urgency level from 1 (critical) to 5
(non-urgent) and an arrival time. When the doctor is free, all patients whose arrival time
has been reached are available. The system must decide which available patient is treated
next, record waiting times, and produce statistics per urgency level under two policies:

- **Priority policy** — the most urgent available patient is treated first; ties are broken
  by earlier arrival time.
- **FIFO policy** — the available patient who arrived first is treated first, regardless of
  urgency.

The two policies are compared on exactly the same patient stream.

### 2.2 Formal Model

A patient is a tuple `p = (id, name, u, a)` where `id` is a unique identifier, `name` is the
patient's name, `u ∈ {1,2,3,4,5}` is the urgency level and `a ≥ 0` is the arrival time in
minutes after 08:00. During the simulation the patient additionally has a status
`σ ∈ {SCHEDULED, WAITING, TREATED}`, a treatment start time and a waiting time.

**Priority order.** Patient `p` has higher priority than patient `q` (`p ≺ q`) if and only if

```
u_p < u_q
or (u_p = u_q and a_p < a_q)
or (u_p = u_q and a_p = a_q and id_p < id_q  lexicographically).
```

The three rules form a total order, which is implemented by `PatientComparator`. This third
rule is a deterministic tie-breaker; it makes the removal order unique even when two patients
have the same urgency and arrival time.

**Treatment duration (service time).** The doctor needs `s(u)` minutes to treat a patient,
depending on urgency:

| Urgency u | Label | Service time s(u) |
| ---: | --- | ---: |
| 1 | Critical | 30 min |
| 2 | Emergency | 20 min |
| 3 | Urgent | 15 min |
| 4 | Standard | 10 min |
| 5 | Non-urgent | 5 min |

**Discrete-event simulation.** The clock starts at `c = 0` (08:00). While untreated patients
remain:

1. If the waiting room is empty and the next scheduled arrival is at time `a_next > c`, the
   clock jumps to `c ← a_next` (the doctor is idle).
2. Every scheduled patient with `a ≤ c` is admitted to the waiting room (`SCHEDULED → WAITING`).
3. The queue policy removes the next patient `p` from the waiting room. The treatment starts
   immediately at `t_start = max(c, a_p)`, so the waiting time is `w_p = t_start − a_p ≥ 0`.
   The patient becomes `TREATED` and the clock advances to `c ← t_start + s(u_p)`.

For a treated set of patients `T`, the statistics reported per urgency level `k` are

- `n_k` — number of treated patients with urgency `k`;
- `W̄_k = (1 / n_k) · Σ w_p` — average waiting time of level `k` (0 if `n_k = 0`);
- `M_k = max w_p` — maximum waiting time of level `k`.

The report also gives the overall average `W̄ = (1/|T|) · Σ w_p`, the overall maximum, and the
aggregate for **critical levels 1–2** (`n_{1-2} = n_1 + n_2`,
`W̄_{1-2} = (Σ_{k∈{1,2}} Σ w_p) / n_{1-2}`), which measures how well the policy protects the
most urgent patients.

### 2.3 Inputs and Outputs

| Category | Item | Description |
| --- | --- | --- |
| Input | Patient dataset | UTF-8 CSV `id,name,urgency,arrivalTime` with ≥ 100 records; bundled `data/patients.csv` has 200 records |
| Input | Interactive commands | Menu choices, new-patient fields (ID, name, urgency, optional arrival time), CSV paths, lookup IDs |
| Output | Waiting list | Patients waiting now in priority order with rank, current waiting time, scheduled-arrival count |
| Output | Treatment result | Patient treated by "treat next", start/finish time, waiting time, updated queue status |
| Output | Patient lookup | Details and status of any patient (waiting with position, scheduled or treated) |
| Output | Treated log | FIFO list of treated patients with arrival, start, waiting time and service time |
| Output | Reports | Per-urgency average/maximum waits, overall and critical aggregates, top longest waits |
| Output | Policy comparison | Priority vs FIFO per-urgency table, percentage changes, longest waits under each policy |
| Output | Files | `results/benchmark_results.csv`, SVG charts, console transcripts, test output |

### 2.4 Assumptions and Limitations

- There is a single doctor; patients cannot be treated in parallel.
- Service times are deterministic constants per urgency level; no breaks, emergencies or
  treatment failures are modelled.
- A patient who has arrived stays until treated; every patient is eventually treated. The
  simulation continues past the end of the nominal shift, and times beyond midnight are
  printed with a day suffix such as `02:10+2d`.
- Waiting time excludes treatment time.
- With 200 patients and one doctor the total treatment workload is
  11·30 + 41·20 + 52·15 + 57·10 + 39·5 = **2,695 patient-minutes** (≈ 45 hours), far more than
  one 8-hour shift. The waiting times are therefore large in absolute terms; this is a
  property of the simulated workload, not of the data structures, and the relative comparison
  between the two policies remains meaningful.

---

## 3. Functional Requirements

### 3.1 Functional Requirements

| ID | Requirement | Implemented in | Status |
| --- | --- | --- | --- |
| FR-01 | Load patients from a CSV file, validate every record (ID, name, urgency 1–5, non-negative arrival), reject duplicate IDs; an invalid load must leave the current state unchanged | `PatientCsvReader`, `HospitalPrioritySystem.loadPatients` | Done |
| FR-02 | Register a new patient with validated fields; reject duplicates and invalid urgency; admit immediately if arrival ≤ clock, otherwise schedule the arrival | `HospitalPrioritySystem.registerPatient`, `HospitalConsoleApp.registerPatient` | Done |
| FR-03 | Provide a deterministic generator for simulated datasets of at least 100 patients (bundled: 200, seed 2026) | `PatientDatasetGenerator` | Done |
| FR-04 | Display the waiting list in priority order (urgency, then arrival) with current waiting time and number of scheduled future arrivals | `HospitalPrioritySystem.getWaitingList`, `ConsoleFormatter.formatWaitingList` | Done |
| FR-05 | "Treat next patient": remove the highest-priority arrived patient, record waiting time, advance the clock, log the patient; when nobody is waiting, jump to the next arrival; return a clear message when nobody is left | `HospitalPrioritySystem.treatNext`, `ConsoleFormatter.formatTreatment` | Done |
| FR-06 | Look up a patient by ID (case-insensitive) and show details plus current status, waiting position, or treatment results | `HospitalPrioritySystem.findPatient`, `getWaitingPosition`, `ConsoleFormatter.formatPatientDetail` | Done |
| FR-07 | Show the treated-patient log in treatment order | `HospitalPrioritySystem.getTreatedPatients`, `ConsoleFormatter.formatTreatedLog` | Done |
| FR-08 | End-of-shift report: treated count, average and maximum waiting time per urgency level, overall and critical aggregates, top longest waits | `SimulationResult`, `ReportService.topLongestWaits`, `ConsoleFormatter.formatSimulationSummary` | Done |
| FR-09 | Full longest-waits ordering and top-k queries on treated patients | `ReportService.longestWaitsFirst` (`algs4 Merge.sort`), `ReportService.topLongestWaits` (`algs4 MaxPQ`) | Done |
| FR-10 | Required comparison: run priority queue and FIFO queue on the same patient stream, report average and maximum waiting times per urgency level and the difference; verify the own heap against `algs4 MinPQ` | `SimulationEngine`, `PolicyComparison`, `ComparisonResult`, `ConsoleFormatter.formatComparison` | Done |
| FR-11 | Menu-driven console UI with input validation, clear error messages, graceful handling of end of input and automatic loading of `data/patients.csv` when present | `HospitalConsoleApp`, `Main`, `ConsoleFormatter` | Done |
| FR-12 | Record benchmark measurements, write a CSV file and generate report charts from real output | `PerformanceBenchmark`, `BenchmarkChartGenerator` | Done |

### 3.2 Non-Functional Requirements

| ID | Requirement | How it is satisfied |
| --- | --- | --- |
| NFR-01 | Use the required `algs4` library | `lib/algs4.jar` is bundled and used for `MinPQ`, `MaxPQ`, `Queue`, `SeparateChainingHashST`, `Merge` and `Stopwatch` |
| NFR-02 | Use at least three relevant data structures/algorithms | Six algs4 classes plus the own binary heap, comparator-based ordering and hashing |
| NFR-03 | Independently implement at least one core algorithm | `BinaryHeapPriorityQueue` — array-based binary min-heap with `swim`, `sink`, resizing, comparison counter and non-destructive snapshot |
| NFR-04 | Object-oriented design | Model, structures, core, I/O, benchmark and UI packages; interface `PatientQueue`; encapsulation; immutable key fields; Strategy and Adapter patterns |
| NFR-05 | Input validation and error handling | Validation in `Patient` constructor, CSV reader, generator, system operations, comparators and console prompts; errors are reported with clear messages and never corrupt state |
| NFR-06 | Reproducibility | Fixed seeds, deterministic simulation, self-contained test runner, PowerShell scripts, saved transcripts and charts |
| NFR-07 | Efficiency | Heap operations O(log N); hash lookup O(1) average; reports O(N log N) or O(N + k log N); typical 200-patient operations complete in well under a millisecond |
| NFR-08 | Documentation and testing | README, this report, 17 automated tests, UML diagrams, four charts, raw benchmark CSV and console evidence |

### 3.3 Mapping to the Brief's Expected Functionality

| Brief expectation | Where it is demonstrated |
| --- | --- |
| Valid patient registration with urgency validation | `results/console_demo.txt` (new patient `P0201`, first urgency entry `9` rejected, then `1` accepted); `results/error_handling_demo.txt` (duplicate registration rejected); test 10 |
| "Treat next patient" selects most urgent, then earliest arrival | `results/console_demo.txt` (`P0001`, then `P0015` ahead of earlier less-urgent arrivals); test 08, 10 |
| Waiting list displayed in priority order | `results/console_demo.txt` menu option 3; test 10, 11 |
| Patient lookup by ID with details and waiting status | `results/console_demo.txt` (lookups `p0004`, `P0015`, `P0201`, `P0001`, `P9999`); test 10 |
| End-of-shift reports: treated, average waiting time per urgency, longest waits | `results/console_demo.txt` (session report) and `results/policy_comparison_200.txt` (full shift); `ReportService`; tests 09, 12, 16 |
| Priority queue vs. ordinary FIFO queue comparison, average and maximum waiting time per urgency, O(log N) vs. O(1) discussion | Section 7 and 9, `results/policy_comparison_200.txt`, `results/chart_wait_by_urgency.svg`, `results/benchmark_results.csv` |

---

## 4. System Design and UML

### 4.1 Architecture

The system is organised into six packages under `src/hospital/`. Dependencies point in one
direction: the console app depends on core, I/O and benchmark services; core depends on the
queue abstraction and model; structures depend only on model (plus `algs4`); the model package
has no project dependencies.

| Package | Responsibility | Classes |
| --- | --- | --- |
| `hospital.model` | Domain entities and comparators | `Patient`, `PatientStatus`, `PatientComparator`, `ArrivalComparator`, `WaitingTimeComparator` |
| `hospital.structures` | Waiting-room queue abstraction and implementations | `PatientQueue` (interface), `BinaryHeapPriorityQueue` (own), `Algs4MinPQAdapter`, `FifoPatientQueue` |
| `hospital.core` | Business logic, simulation, comparison and reports | `HospitalPrioritySystem`, `SimulationEngine`, `SimulationResult`, `PolicyComparison`, `ComparisonResult`, `ReportService` |
| `hospital.io` | Dataset generation and CSV parsing | `PatientDatasetGenerator`, `PatientCsvReader` |
| `hospital.benchmark` | Timing experiments and chart generation | `PerformanceBenchmark`, `BenchmarkChartGenerator` |
| `hospital.app` | Menu-driven console user interface | `Main`, `HospitalConsoleApp`, `ConsoleFormatter` |

### 4.2 UML Class Diagram

![UML class diagram of the Hospital Patient Priority Management System](diagrams/class_diagram.png)

*Figure 4.1 — UML class diagram (source: `docs/diagrams/class_diagram.mmd`; rendered with
Mermaid). Boxes tagged `«algs4»` are library classes from `algs4.jar`; `«utility»` classes
contain only static methods; `«interface»` marks interfaces; dashed arrows denote
dependencies (`..>`), solid arrows with hollow triangles denote interface realization.*

The central design idea is the **Strategy pattern** around `PatientQueue`:

- `SimulationEngine.run(stream, queue, policyName)` knows only the `PatientQueue` interface
  (`add`, `removeNext`, `peekNext`, `isEmpty`, `size`, `clear`, `snapshotInOrder`,
  `implementationName`). The policy is injected as the queue object, so the very same
  simulation code runs the priority policy and the FIFO baseline.
- `BinaryHeapPriorityQueue` implements the priority policy with the student-written heap.
- `Algs4MinPQAdapter` is an **Adapter** that wraps `algs4 MinPQ<Patient>` behind the same
  interface; it is used for verification and for the library-heap benchmark column.
- `FifoPatientQueue` adapts `algs4 Queue<Patient>` and implements the FIFO baseline.
- `PolicyComparison` is a small factory/facade that creates the three queue instances, runs
  the engine three times and returns an immutable `ComparisonResult`.

Other relationships:

- `Patient` owns a `PatientStatus`; its key fields are immutable, while status, treatment
  start time and waiting time change during treatment.
- `HospitalPrioritySystem` (the interactive engine) uses `SeparateChainingHashST` for records,
  two `MinPQ` instances (waiting room ordered by `PatientComparator`, future arrivals ordered
  by `ArrivalComparator`) and a `Queue` as the FIFO treated-patient log.
- `ReportService` uses `algs4 Merge.sort` and `algs4 MaxPQ` on treated patients.
- `PerformanceBenchmark` depends on the three `PatientQueue` implementations, the simulation
  engine and `algs4 Stopwatch`.
- `HospitalConsoleApp` mediates between the user and `HospitalPrioritySystem`,
  `PolicyComparison`, `PatientCsvReader` and `PatientDatasetGenerator`.

### 4.3 Patient State Model

![Patient status state diagram](diagrams/state_diagram.png)

*Figure 4.2 — Patient lifecycle. A patient is `SCHEDULED` if registered/loaded with a future
arrival, and becomes `WAITING` when the clock reaches the arrival time. `treatNext()` moves
the chosen waiting patient to `TREATED`.*

| State | Meaning | Allowed transitions |
| --- | --- | --- |
| `SCHEDULED` | Registered, arrival time not reached yet; stored in the scheduled-arrivals `MinPQ` | → `WAITING` when `clock ≥ arrivalTime` (`admitArrivals`) |
| `WAITING` | Arrived and waiting; present in the waiting-room priority queue (or FIFO queue in the baseline) | → `TREATED` by `treatNext()` / `markTreated` |
| `TREATED` | Treatment started and finished; waiting time recorded; appended to the treated log | terminal; `markWaiting` / `markTreated` throw `IllegalStateException` |

### 4.4 Sequence of the Required Policy Comparison

![Sequence diagram of menu option 8](diagrams/sequence_diagram.png)

*Figure 4.3 — Sequence diagram for menu option 8 ("Compare priority queue vs. FIFO queue").
The comparison uses a snapshot of all registered patients sorted by arrival time; the
simulation engine itself does not modify those dataset objects (each run works on fresh
copies).*

### 4.5 Key Design Decisions

1. **One simulation engine, two policies.** Keeping the policy behind `PatientQueue` guarantees
   that the comparison is fair: arrival admission, idle-clock jumps, service times and
   statistics are identical; only the removal order differs.
2. **Own heap behind an interface.** The student-written heap and the library heap share the
   `PatientQueue` interface, so tests can compare them directly (test 06, test 12) and the
   benchmark can time them symmetrically.
3. **Transactional dataset loading.** `loadPatients` validates the whole list and builds new
   data structures before replacing the current state, so a malformed file never leaves the
   application in a half-loaded state.
4. **FIFO treated log.** Treated patients are kept in an `algs4 Queue`, so the log is naturally
   in treatment order and demonstrates the FIFO structure in a second role.
5. **Deterministic tie-breaking.** `PatientComparator` and `ArrivalComparator` include the
   patient ID as last tie-breaker, making removal orders unique and reproducible.
6. **`Merge.sort` needs `Comparable`.** `algs4 Merge.sort` only accepts `Comparable[]` arrays;
   `ReportService` therefore wraps each patient in a private `WaitingTimeEntry` whose
   `compareTo` orders longest wait first, more urgent first on ties, then by ID.
7. **"HashST" role.** `algs4` does not contain a class named `HashST`; the library's hash
   symbol table is `SeparateChainingHashST`, which is used for patient lookup by ID.

---

## 5. Selected Algorithms and Data Structures

### 5.1 Overview

| Requirement / role | Selected algorithm or data structure | Source | Where used |
| --- | --- | --- | --- |
| Own core implementation | Array-based binary min-heap (`swim`, `sink`, resizing) | **From scratch** | `BinaryHeapPriorityQueue` — priority policy in the required comparison, benchmark column |
| Priority waiting room | Binary min-heap (`MinPQ`) with `PatientComparator` | algs4 | `HospitalPrioritySystem.waitingRoom`, `Algs4MinPQAdapter`, verification run in `PolicyComparison` |
| Arrival scheduling | Binary min-heap (`MinPQ`) with `ArrivalComparator` | algs4 | Future arrivals in `HospitalPrioritySystem` and `SimulationEngine` |
| FIFO policy and treated log | Linked-list FIFO queue (`Queue`) | algs4 | `FifoPatientQueue`, `HospitalPrioritySystem.treatedLog`, treated collection in `SimulationEngine` |
| Lookup by ID | Separate-chaining hash symbol table (`SeparateChainingHashST<String, Patient>`) | algs4 | `HospitalPrioritySystem.findPatient`, duplicate checks, registration |
| Longest-waits ordering | Top-down mergesort (`Merge.sort`) | algs4 | `ReportService.longestWaitsFirst`, comparison report top-3 |
| Top-k longest waits | Max-oriented binary heap (`MaxPQ`) with `WaitingTimeComparator` | algs4 | `ReportService.topLongestWaits`, top-5 in reports |
| Timing | Wall-clock stopwatch (`Stopwatch`) | algs4 | `PerformanceBenchmark` |
| Ordering rules | `java.util.Comparator` | JDK | `PatientComparator`, `ArrivalComparator`, `WaitingTimeComparator` |

This satisfies the "at least three relevant algorithms/data structures" requirement with room
to spare, while the own binary heap fulfils the independent-implementation requirement.

### 5.2 Own Core Algorithm: `BinaryHeapPriorityQueue`

#### 5.2.1 Representation and Invariants

The heap is a **complete binary tree** stored in a **1-based array** `heap[1..size]`
(`heap[0]` is unused):

- the highest-priority (minimum by comparator) patient is at `heap[1]`;
- the children of index `k` are `2k` and `2k+1`; the parent of `k` is `k/2`;
- **heap-order invariant:** for every `k > 1`, `heap[k/2]` is not greater than `heap[k]`
  according to the comparator;
- the array has length `capacity + 1` and is resized to keep `size < capacity`; it starts at
  capacity 16, doubles when full, and halves when the size falls to at most a quarter of the
  capacity (and the capacity is above the initial value).

The class also maintains a `long comparisons` counter incremented on every comparator call
made by `add` and `removeNext`, which is used in the empirical analysis of Section 9.

#### 5.2.2 Core Operations

```java
@Override
public void add(Patient patient) {
    if (patient == null) {
        throw new IllegalArgumentException("Patient must not be null.");
    }
    if (size == heap.length - 1) {
        resize(2 * (heap.length - 1));
    }
    heap[++size] = patient;
    swim(size);
}

@Override
public Patient removeNext() {
    if (isEmpty()) {
        throw new NoSuchElementException("Priority queue underflow");
    }
    Patient highestPriority = heap[1];
    exchange(1, size);
    heap[size] = null;               // avoid loitering
    size--;
    sink(1);
    if ((heap.length - 1) > INITIAL_CAPACITY && size <= (heap.length - 1) / 4) {
        resize((heap.length - 1) / 2);
    }
    return highestPriority;
}

/** Moves the element at index k up until its parent is not larger than it. */
private void swim(int k) {
    while (k > 1) {
        int parent = k / 2;
        if (!greater(parent, k)) {
            break;
        }
        exchange(parent, k);
        k = parent;
    }
}

/** Moves the element at index k down until both children are not smaller than it. */
private void sink(int k) {
    while (2 * k <= size) {
        int child = 2 * k;
        if (child < size && comparator.compare(heap[child], heap[child + 1]) > 0) {
            child++;                     // choose the smaller child
        }
        if (comparator.compare(heap[k], heap[child]) <= 0) {
            break;
        }
        exchange(heap, k, child);
        k = child;
    }
}
```

`peekNext()` returns `heap[1]` in O(1). `snapshotInOrder()` copies the heap array and drains
the copy (repeatedly taking the root and sinking the moved last element), returning the
patients in removal order without touching the real heap or its comparison counter. This is
used for display and equals the order obtained by repeated `removeNext()` calls.

#### 5.2.3 Pseudocode

```
ADD(x):
    if size == capacity - 1: RESIZE(2 * capacity)
    size <- size + 1
    heap[size] <- x
    k <- size
    while k > 1 and heap[k] < heap[floor(k/2)]:
        swap(heap[k], heap[floor(k/2)])
        k <- floor(k/2)                         # swim

REMOVE-NEXT():
    if size == 0: error "underflow"
    top <- heap[1]
    swap(heap[1], heap[size])
    heap[size] <- null
    size <- size - 1
    k <- 1
    while 2k <= size:                           # sink
        child <- 2k
        if child < size and heap[child+1] < heap[child]: child <- child + 1
        if heap[k] <= heap[child]: break
        swap(heap[k], heap[child])
        k <- child
    if capacity > 16 and size <= capacity / 4: RESIZE(capacity / 2)
    return top

PEEK-NEXT(): return heap[1]
SNAPSHOT-IN-ORDER():
    copy <- COPY(heap[1..size]); result <- empty list; m <- size
    while m > 0:
        result.add(copy[1])
        swap(copy[1], copy[m]); m <- m - 1
        SINK-ON(copy, m, 1)          # counting disabled
    return result
```

`swap(a, b)` is written inline as `exchange(a, b)` in the Java source; the `<` comparison
denotes the injected `Comparator<Patient>`, not a numeric comparison.

#### 5.2.4 Correctness Argument

- **Heap order is preserved by `add`.** Placing the new element at the end can violate the
  invariant only between it and its parent. `swim` fixes the violation by an exchange and
  repeats at the parent; all other parent–child relations are untouched, and the loop ends
  when the parent is not greater or the root is reached.
- **Heap order is preserved by `removeNext`.** Before the operation the root is the minimum
  and both subtrees are heaps. Moving the last element to the root can violate the invariant
  only between the root and its children. `sink` exchanges the element with its smaller child
  when that child is smaller, restoring the relation at that node, and continues at the child;
  after the loop every node is at least as small as its children, so the invariant holds.
- **`removeNext` returns the maximum-priority patient.** By induction on the heap order, the
  root is not greater than any node (transitivity of the total order given by
  `PatientComparator`), so `heap[1]` is the unique highest-priority element.
- **The snapshot equals repeated removals.** `snapshotInOrder` performs exactly the same
  removal sequence on an independent copy; non-destructiveness is verified by test 05.
- **Tests 03, 04, 06** check the invariant after every operation, resizing behaviour,
  duplicates and equality with `algs4 MinPQ` on 300 random patients with many ties.

#### 5.2.5 Complexity of the Own Heap

| Operation | Comparisons (worst case) | Exchanges (worst case) | Time |
| --- | --- | --- | --- |
| `add` (insert) | ≤ 1 + ⌊log₂ N⌋ (one per level while swimming) | ≤ ⌊log₂ N⌋ | O(log N) |
| `removeNext` (delete-min) | ≤ 1 + 2⌊log₂ N⌋ (two per level while sinking) | ≤ ⌊log₂ N⌋ | O(log N) |
| `peekNext` | 0 | 0 | O(1) |
| `isEmpty`, `size` | 0 | 0 | O(1) |
| `clear` | 0 | 0 | O(N) to null references (bounded by capacity) |
| `snapshotInOrder` | O(N log N) without counting | ≤ N log₂ N | O(N log N) |
| `isMinHeapOrdered` (test/debug) | N − 1 | 0 | O(N) |
| `resize` (doubling/halving) | 0 | 0 (array copy) | O(N) for one resize; O(1) amortized per operation |
| Memory | — | — | O(N) |

A sequence of N insertions followed by N delete-min operations therefore costs
**O(N log N)** time in total, and the heap never uses more than O(N) space. The benchmark in
Section 9 measures comparator calls and confirms this growth empirically.

### 5.3 Library Data Structures and Algorithms

**`algs4 MinPQ<Patient>` (binary heap).** Used with `PatientComparator` for the waiting room
of the interactive system and for the verification run of the comparison; used with
`ArrivalComparator` to schedule future arrivals. Its iterator traverses a copy and yields the
keys in ascending order, so `getWaitingList()` can display the entire waiting room in removal
order without modifying it in O(N log N) time. `destroy` operation is not needed.

**`algs4 Queue<Patient>` (linked-list FIFO).** `enqueue`, `dequeue`, `peek`, `isEmpty`, `size`
and iteration are all O(1) per operation (amortized/constant) and O(N) space. It backs the
FIFO baseline and the treated-patient log.

**`algs4 SeparateChainingHashST<String, Patient>`.** An unordered symbol table implemented
with hashing and separate chaining. `put(key, value)`, `get(key)`, `contains(key)`, `delete`
and `size` take O(1) average time (O(N) worst case if all keys collide). The patient ID is
normalized to upper case and used as the key, giving average O(1) lookup (menu option 5),
duplicate detection during registration and dataset loading, and `keys()` iteration to build
the full patient list sorted by arrival time.

**`algs4 Merge.sort(Comparable[])`.** A stable top-down mergesort that sorts an array in
O(N log N) time (between ½N log₂ N and N log₂ N comparisons) and O(N) extra space. Because
`Merge` has no `Comparator` overload, `ReportService.longestWaitsFirst` prepares an array of
private `WaitingTimeEntry` objects (each holding one patient) whose `compareTo` places longer
waits first, more urgent patients first on ties, then smaller ID first. `Merge.sort` sorts
that array in place; the original patient list is never modified.

**`algs4 MaxPQ<Patient>` with `WaitingTimeComparator`.** A max-oriented binary heap. The
comparator defines the longer-waiting patient as "greater" (ties: lower urgency number is
greater, then smaller ID is greater), so `delMax` yields the longest waiting patient first.
`ReportService.topLongestWaits(treated, k)` inserts all N treated patients (O(N log N) worst
case, O(N) for the build phase in practice via one-by-one insertion) and performs k
`delMax` operations (O(k log N)); the result is the k longest waits. This avoids sorting all
N patients when only the top 5 or top 3 are needed.

**`algs4 Stopwatch`.** Used in `PerformanceBenchmark`; `elapsedTime()` returns seconds as a
double with millisecond resolution. Section 9 explains how inner repetitions compensate for
that resolution.

**No `HashST` in algs4.** The brief refers to a hash symbol table ("HashST"); the current
algs4 library provides `SeparateChainingHashST` and `LinearProbingHashST` under other names.
`SeparateChainingHashST` fills that role and is documented in the README.

### 5.4 Comparators

| Comparator | First key | Second key | Third key | Used by |
| --- | --- | --- | --- | --- |
| `PatientComparator` | urgency ascending (1 first) | arrival time ascending | patient ID ascending | Waiting-room `MinPQ`, `BinaryHeapPriorityQueue`, `Algs4MinPQAdapter` |
| `ArrivalComparator` | arrival time ascending | patient ID ascending | — | Scheduled-arrivals `MinPQ`; `getAllPatientsByArrival` |
| `WaitingTimeComparator` | waiting time **descending** ("longer is greater") | urgency ascending (more urgent is greater) | patient ID ascending (smaller ID is greater) | `MaxPQ` top-k longest waits |

The `Comparator` interface is the only abstraction the student-written heap knows about, so
the heap is a general, reusable priority queue and not hard-coded to patients.

---

## 6. Implementation Details

### 6.1 Source Inventory

The project contains 23 Java source files (22 in `src/`, 1 test file):

| Area | Files | Notes |
| --- | ---: | --- |
| `hospital.model` | 5 | `Patient`, `PatientStatus`, three comparators |
| `hospital.structures` | 4 | `PatientQueue`, `BinaryHeapPriorityQueue`, `Algs4MinPQAdapter`, `FifoPatientQueue` |
| `hospital.core` | 6 | Interactive system, simulation engine, result objects, comparison, reports |
| `hospital.io` | 2 | CSV reader, dataset generator |
| `hospital.benchmark` | 2 | `PerformanceBenchmark`, `BenchmarkChartGenerator` |
| `hospital.app` | 3 | `Main`, `HospitalConsoleApp`, `ConsoleFormatter` |
| `test` | 1 | `hospital.test.HospitalSystemTest` (17 tests) |

### 6.2 Model Layer

- **`Patient`** — fields `id`, `name`, `urgency`, `arrivalTime` (final) and `status`,
  `treatmentStartTime`, `waitingTime` (mutable during the simulation). The constructor trims
  `id`/`name` and validates: non-blank ID and name, urgency in 1..5, arrival ≥ 0, throwing
  `IllegalArgumentException` with a descriptive message. Static helpers provide urgency
  labels (`Critical`, `Emergency`, `Urgent`, `Standard`, `Non-urgent`) and service times
  (30, 20, 15, 10, 5 minutes). `markWaiting()` rejects already treated patients;
  `markTreated(start)` rejects treated patients, rejects `start < arrivalTime` and records
  `waitingTime = start − arrivalTime`. `getFinishTime()` is only valid for treated patients.
  `copy()` returns a fresh `SCHEDULED` copy used by the simulation engine so batch runs never
  mutate the dataset. `equals`/`hashCode` are based on the unique ID.
- **Comparators** — stateless, final classes implementing `Comparator<Patient>` as described
  in Section 5.4.

### 6.3 Structures Layer

- **`PatientQueue`** — the common abstraction (`add`, `removeNext`, `peekNext`, `isEmpty`,
  `size`, `clear`, `snapshotInOrder`, `implementationName`). `removeNext` and `peekNext`
  throw `NoSuchElementException` on an empty queue; `add(null)` throws
  `IllegalArgumentException`.
- **`BinaryHeapPriorityQueue`** — the independent implementation of Section 5.2.
- **`Algs4MinPQAdapter`** — wraps `new MinPQ<>(comparator)`; `clear()` drains the queue,
  `snapshotInOrder()` iterates the `MinPQ` (ascending order on a private copy),
  `implementationName()` returns `"algs4 MinPQ (binary heap)"`.
- **`FifoPatientQueue`** — wraps `new Queue<>()`; `snapshotInOrder()` iterates the queue in
  FIFO order; `implementationName()` returns `"algs4 Queue (linked-list FIFO)"`.

### 6.4 Simulation Engine

`SimulationEngine.run(List<Patient> stream, PatientQueue queue, String policyName)` validates
its arguments (non-null, blank policy rejected, queue must be empty at start, no null
patients), copies every patient into an `algs4 MinPQ` ordered by `ArrivalComparator` for the
scheduled arrivals, and runs the event loop:

```java
Queue<Patient> treated = new Queue<>();
int clock = 0;

while (!arrivals.isEmpty() || !queue.isEmpty()) {
    // If the waiting room is empty, the doctor is idle until the next patient arrives.
    if (queue.isEmpty() && !arrivals.isEmpty() && clock < arrivals.min().getArrivalTime()) {
        clock = arrivals.min().getArrivalTime();
    }

    // Admit every patient whose arrival time has been reached.
    while (!arrivals.isEmpty() && arrivals.min().getArrivalTime() <= clock) {
        Patient arriving = arrivals.delMin();
        arriving.markWaiting();
        queue.add(arriving);
    }

    // Serve the next patient chosen by the queue policy.
    Patient next = queue.removeNext();
    int startTime = Math.max(clock, next.getArrivalTime());
    next.markTreated(startTime);
    clock = next.getFinishTime();
    treated.enqueue(next);
}
```

The treated patients are copied into an unmodifiable list and passed to the
`SimulationResult` constructor, which computes per-urgency counts, sums, maxima, the overall
average/maximum and the completion time in a single O(N) pass. Every dataset element stays
`SCHEDULED` after the run (verified by test 12).

**Why the engine still needs `MinPQ` for arrivals.** Arrivals in the CSV are sorted, but the
interactive system can register a patient with any arrival time and the simulation engine
accepts arbitrary lists. A `MinPQ` with `ArrivalComparator` keeps the same engine correct for
unsorted streams. For the FIFO policy, arrival handling is therefore O(N log N) while the
waiting room itself is O(1); for the priority policy both the arrival heap and the waiting
heap are O(log N) per operation.

### 6.5 Interactive Waiting-Room Engine (`HospitalPrioritySystem`)

| Field | Type | Role |
| --- | --- | --- |
| `records` | `SeparateChainingHashST<String, Patient>` | All registered patients by normalized ID |
| `waitingRoom` | `MinPQ<Patient>` with `PatientComparator` | Arrived patients in priority order |
| `scheduledArrivals` | `MinPQ<Patient>` with `ArrivalComparator` | Registered patients whose arrival time is in the future |
| `treatedLog` | `Queue<Patient>` | Treated patients in treatment order (FIFO log) |
| `clock` | `int` | Minutes since 08:00; starts at 0 |

Important operations:

- **`normalizeId(id)`** — trims, upper-cases with `Locale.ROOT` and rejects null/blank IDs.
- **`loadPatients(list)`** — validates the whole list first (no nulls, normalized IDs unique)
  and constructs new maps/queues; only then replaces the state and resets the clock to 0.
  Arrivals with time 0 are admitted immediately, so the 200-patient dataset starts with 2
  waiting patients and 198 scheduled.
- **`registerPatient(patient)`** — rejects duplicates through `records.contains(id)`; stores a
  fresh copy; if `arrivalTime <= clock` the patient is marked `WAITING` and inserted into
  `waitingRoom`, otherwise into `scheduledArrivals`. Returns the stored instance.
- **`admitArrivals()`** — moves every scheduled patient with `arrivalTime <= clock` into the
  waiting room (marking it `WAITING`).
- **`treatNext()`** — admits arrivals; when the waiting room is empty but scheduled patients
  exist, jumps the clock to the next arrival time and admits again; returns `null` if no
  patient is left in either structure. Otherwise removes the minimum from `waitingRoom`, sets
  `startTime = max(clock, arrivalTime)`, marks the patient treated, advances the clock by the
  service time and enqueues the patient in `treatedLog`.
- **`getWaitingList()`** — admits arrivals and iterates `waitingRoom`, whose iterator yields
  patients in ascending priority order without modifying the queue.
- **`findPatient(id)`** — normalizes the ID and performs `records.get` in average O(1).
  Unknown or blank IDs return `null`.
- **`getWaitingPosition(id)`** — returns the 1-based rank of a waiting patient in priority
  order, or −1 if unknown, still scheduled or already treated.
- **`getAllPatientsByArrival()`** — collects all records and sorts them by
  `ArrivalComparator`; used as the stream for the full-shift comparison (so the comparison
  uses every registered patient, including newly registered ones).
- **Counts** — `getWaitingCount()`, `getScheduledCount()`, `getTreatedCount()`,
  `getRegisteredCount()` and `getCurrentTime()` feed the status bar and reports.

### 6.6 Dataset Generator and CSV Reader

**`PatientDatasetGenerator`** — deterministic with `java.util.Random(seed)`:

1. draw `count` arrival minutes uniformly from 0..479 and sort them (`Arrays.sort`);
2. for each patient in arrival order, assign ID `P0001`, `P0002`, … and a name from fixed
   ASCII first-name and last-name lists;
3. draw urgency from 0..99: 0–7 → 1 (8 %), 8–24 → 2 (17 %), 25–49 → 3 (25 %), 50–79 → 4
   (30 %), 80–99 → 5 (20 %);
4. write CSV with header `id,name,urgency,arrivalTime` in UTF-8, creating parent directories.

CLI: `PatientDatasetGenerator [count] [outputCsv] [seed]`; defaults `200`, `data/patients.csv`,
`2026`; invalid arguments produce a clear error message and exit code 1. The bundled
`data/patients.csv` (seed 2026) contains 11 / 41 / 52 / 57 / 39 patients of urgency 1 / 2 /
3 / 4 / 5.

**`PatientCsvReader`** — reads UTF-8 text line by line, strips a leading BOM, ignores blank
lines and an optional header, and parses exactly four comma-separated fields. Every problem
is reported as an `IllegalArgumentException` containing the line number, or as a
`NoSuchFileException`/`IOException` for I/O problems. Rejections include: wrong column
count, non-integer urgency or arrival time, urgency outside 1..5, negative arrival time,
blank ID or name. Duplicate IDs are detected by `HospitalPrioritySystem.loadPatients`
(case-insensitive after normalization). Example messages from the error-handling demo:

```
Could not read file 'data\does_not_exist.csv': file not found.
Invalid dataset: Duplicate patient ID in dataset: P9001
Invalid dataset: Invalid CSV at line 3: Urgency must be between 1 and 5, but was 9.
```

### 6.7 Console Application

`Main` creates a `Scanner(System.in)` and a `HospitalConsoleApp(scanner, System.out)` and calls
`run()`. On startup the app prints a banner and, if `data/patients.csv` exists, loads it
automatically and shows a dataset summary (count, urgency distribution, arrival window,
waiting/scheduled split). Each loop iteration prints a status bar, the 11 menu options, and
reads a validated whole number 0..10.

| Menu option | Action | Validation / behaviour |
| --- | --- | --- |
| 1 | Load CSV | Defaults to current/default path; reports missing file, malformed CSV or duplicate IDs without changing state |
| 2 | Register patient | Non-blank ID/name; urgency prompt repeats until 1..5; arrival defaults to current clock (Enter); duplicate IDs rejected |
| 3 | Show waiting list | Top 25 waiting patients in priority order with current waiting time; notes hidden rows and scheduled count |
| 4 | Treat next patient | Shows full treatment record and new queue/clock status; informative message when nobody is left |
| 5 | Look up patient by ID | Case-insensitive; shows details and status-specific fields (position, "arrives in", or treatment times) |
| 6 | Treated-patient log | FIFO log table |
| 7 | Session report | Statistics for patients treated so far, top 5 longest waits via `MaxPQ`, partial-report note |
| 8 | Compare policies | Full-shift simulation of all registered patients with own heap, algs4 MinPQ verification and FIFO |
| 9 | Generate dataset | Count, output path and seed with defaults; optionally loads the generated dataset |
| 10 | Run benchmark | Runs the default benchmark and prints the table |
| 0 | Exit | Prints `Goodbye.` |

Input helpers (`readLine`, `readInt`, `readOptionalInt`, `readNonBlank`) re-prompt after
invalid input and return `null` at end of input, so the application never hangs or crashes on
empty or exhausted stdin. All prompts use `out.print` and the code runs line-based reading, so
the application is fully scriptable by redirecting a text file to standard input (used to
produce the saved transcripts). `ConsoleFormatter` centralizes formatting: clock values as
`HH:MM` with `+Nd` day suffix after midnight, fixed-width tables, `Locale.ROOT` numbers, and
percentage-change descriptions such as `97.4% less`.

### 6.8 Benchmark and Chart Generation

`PerformanceBenchmark.run(sizes, trials, csvOutput, out)`:

1. warms up the JVM with two runs on 2,000 patients;
2. for each N generates a fresh deterministic dataset (seed 2026) and runs `trials = 5`
   trials; for each trial and each measured operation the work is repeated `R` times inside
   one `Stopwatch` window, where `R = min(250, ceil(120,000 / N))` — giving R = 120, 60, 30,
   15, 8, 4, 2 for N = 1,000 … 64,000. This amortizes the 1 ms resolution of `Stopwatch`;
3. reports the **median** of the five trial values for each column and writes a CSV file with
   a comment line, a header and one row per N.

The benchmark measures separate insert-all and remove-all times for the own heap, an
`Algs4MinPQAdapter` and the FIFO queue (for each structure, `R` filled queues are built
first, then drained, so the two phases are timed independently), the complete priority and
FIFO simulations via `SimulationEngine`, and the own heap's comparator call count for the
last repetition (deterministic, identical in every trial).

`BenchmarkChartGenerator` reads the benchmark CSV and the dataset, runs `PolicyComparison`
for the waiting-time chart, and writes four self-contained SVG files with axes, grid lines,
legends, value labels and source notes. Chart generation uses only outgoing real results —
no numbers are typed in by hand.

### 6.9 Validation and Error-Handling Summary

| Situation | Handling | Evidence |
| --- | --- | --- |
| Non-numeric or out-of-range menu input | Re-prompt with a message | `error_handling_demo.txt` (`'abc' is not a valid whole number`, `Please enter a number between 0 and 10`) |
| Urgency outside 1..5 | Constructor and console prompt reject; re-prompt in console | test 01, 15; `console_demo.txt` |
| Blank/ID/name or negative arrival | `IllegalArgumentException` with message | test 01, 15 |
| Duplicate ID in registration | Rejected, state unchanged | test 10; `error_handling_demo.txt` |
| Duplicate ID in dataset | Whole load rejected, previous state kept | test 10; `error_handling_demo.txt` |
| Missing CSV file | `NoSuchFileException` → friendly message | test 15; `error_handling_demo.txt` |
| Malformed CSV row (columns, number format, urgency, arrival) | `IllegalArgumentException` with line number | test 15; `error_handling_demo.txt` |
| Blank CSV fields | Rejected via `Patient` validation | test 15 |
| Empty CSV file | Empty list reported to the user; current state unchanged | test 14; console `loadPatients` |
| Unknown patient lookup / blank ID | Message `No patient found ...` / re-prompt | test 10; `error_handling_demo.txt` |
| Empty queue remove/peek | `NoSuchElementException` | tests 03, 04, 07 |
| Null arguments | `IllegalArgumentException` | tests 04, 07, 09, 16, 17 |
| Treated patient re-entering or duplicate treatment | `IllegalStateException` | test 01 |
| Treatment before arrival | `IllegalArgumentException` | test 01 |
| Non-empty queue passed to the simulation engine | `IllegalArgumentException` | test 09 |
| Untreated patient passed to report service | `IllegalArgumentException` | test 16 |
| Invalid benchmark arguments (empty sizes, size < 1, trials < 1) | `IllegalArgumentException` | test 17 |
| End of input (EOF) | Input helpers return `null`; app exits gracefully | scripted runs; test suite unaffected |

### 6.10 Object-Oriented Design Principles

- **Encapsulation:** all mutable state is private; access is through methods that preserve
  invariants (e.g. `Patient.markTreated` enforces the state machine; `BinaryHeapPriorityQueue`
  keeps its array private).
- **Abstraction and polymorphism:** `PatientQueue` hides all four queue implementations from
  the simulation engine; `Comparator<Patient>` parameterizes the heap order.
- **Single responsibility:** `Patient` holds data and state rules, `SimulationEngine` runs a
  policy, `ReportService` orders results, `ConsoleFormatter` formats text, `HospitalConsoleApp`
  handles interaction, I/O classes handle files.
- **Open/closed:** a new waiting-room policy can be added by implementing `PatientQueue`
  without changing `SimulationEngine`, `PolicyComparison` only needs one more `run` call.
- **Immutability:** comparator classes, `SimulationResult`, `ComparisonResult` and the patient
  key fields are immutable; `SimulationResult` exposes an unmodifiable patient list.

---

## 7. Algorithm Comparison and Complexity Analysis

### 7.1 Theoretical Comparison

Let N be the number of patients in a priority queue / queue and h = ⌊log₂ N⌋ the height of a
binary heap.

| Operation | Own binary heap (worst case) | `algs4 MinPQ` (worst case) | FIFO `algs4 Queue` (worst case) | Hash ST `SeparateChainingHashST` (average) |
| --- | --- | --- | --- | --- |
| Insert / enqueue / put | O(log N) | O(log N) | O(1) | O(1) |
| Remove highest priority / dequeue | O(log N) | O(log N) | O(1) | — |
| Peek / min / front | O(1) | O(1) | O(1) | — |
| Lookup by key (`get`) | — | — | — | O(1) average, O(N) worst |
| `size` / `isEmpty` | O(1) | O(1) | O(1) | O(1) |
| Memory | O(N) | O(N) | O(N) | O(N) |

**Derivation for the heap (array of N elements, height h = ⌊log₂ N⌋):**

- **Insert (swim):** the new item is appended at the bottom (level ≤ h) and at most one
  comparison is made per level while it moves up. Comparisons ≤ 1 + h; exchanges ≤ h. Cost
  O(log N).
- **Delete-min (sink):** the last element moves to the root and at each level at most two
  comparisons are made (choose the smaller child; compare with it). Comparisons ≤ 2h (+1);
  exchanges ≤ h. Cost O(log N).
- **Build by N insertions + N delete-mins:** O(N log N) total comparisons. The measured
  count in Section 9 is ≈ 1.76 · N log₂ N, i.e. ≈ 0.88 log₂ N comparisons per operation on
  average, well inside the worst-case bounds.
- **Dynamic array:** doubling on growth and halving at ¼ occupancy makes the total copying
  cost over any sequence of operations O(N); each operation is O(1) amortized for copying.
  The 1/4 threshold prevents thrashing between grow and shrink near half-full.

**FIFO queue:** linked-list `enqueue` appends at the tail and `dequeue` removes the head, each
touching a constant number of references → O(1) worst case per operation, no comparisons.

**Full simulation:** for N patients, each patient is inserted once into the arrivals heap and
removed once (O(N log N) for both policies). Beyond that, the priority policy performs N
insertions and N removals in the waiting heap — O(N log N) — whereas the FIFO policy performs
N enqueues and N dequeues in O(1) each — O(N). Therefore the priority simulation is
dominated by O(N log N) and the FIFO simulation by the arrival heap, which is also
O(N log N) unless the stream is presorted (in practice both policies are O(N log N), and the
priority policy has the larger constant).

**Reports:** per-urgency statistics are computed in one O(N) pass over treated patients.
`longestWaitsFirst` uses `Merge.sort` → O(N log N) time, O(N) space, independent of input
order, and is stable. `topLongestWaits(k)` builds a `MaxPQ` by N insertions (O(N log N) worst
case) and performs k deletions (O(k log N)); for small k this avoids sorting the whole array
and produces results identical to the first k entries of the full ordering (confirmed in
test 16).

### 7.2 Required Comparison on the 200-Patient Dataset

The comparison uses every patient in `data/patients.csv` (seed 2026), the same single-doctor
simulation engine, and only swaps the waiting-room queue. Complete program output:
`results/policy_comparison_200.txt`.

| Urgency | Label | Treated | Priority avg wait (min) | FIFO avg wait (min) | Difference (PQ − FIFO) | Priority max (min) | FIFO max (min) |
| ---: | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | Critical | 11 | **24.18** | 944.64 | **−920.45** | **71** | 1707 |
| 2 | Emergency | 41 | **476.37** | 1061.12 | **−584.76** | **659** | 2164 |
| 3 | Urgent | 52 | 1275.02 | 1212.71 | +62.31 | 1441 | 2181 |
| 4 | Standard | 57 | 1971.91 | 1135.68 | +836.23 | 2026 | 2206 |
| 5 | Non-urgent | 39 | 2376.23 | 1053.15 | +1323.08 | 2494 | 2194 |
| | **All patients** | **200** | 1455.85 | 1113.83 | +342.02 | 2494 | 2206 |
| | **Critical (levels 1–2)** | **52** | **380.71** | 1036.48 | **−655.77** | **659** | 2164 |

*Table 7.1 — Average and maximum waiting time per urgency level, priority queue vs FIFO
queue, same 200-patient stream. Treated counts are identical because every patient is
eventually treated; only the order changes.*

| Group | Priority avg (min) | FIFO avg (min) | Change relative to FIFO |
| --- | ---: | ---: | ---: |
| Level 1 — Critical | 24.18 | 944.64 | **−97.4 %** |
| Level 2 — Emergency | 476.37 | 1061.12 | **−55.1 %** |
| Level 3 — Urgent | 1275.02 | 1212.71 | +5.1 % |
| Level 4 — Standard | 1971.91 | 1135.68 | +73.6 % |
| Level 5 — Non-urgent | 2376.23 | 1053.15 | +125.6 % |
| Critical levels 1–2 | 380.71 | 1036.48 | **−63.3 %** |
| All patients | 1455.85 | 1113.83 | +30.7 % |

*Table 7.2 — Percentage change in average waiting time (negative = priority queue improves).*

![Average waiting time by urgency level, priority queue vs FIFO](../results/chart_wait_by_urgency.svg)

*Figure 7.1 — Average waiting time per urgency level for both policies (generated by
`BenchmarkChartGenerator` from the same simulation).*

**Longest waits.** Sorting all treated patients longest-first with `algs4 Merge.sort` gives:

| Policy | Rank | Patient | Urgency | Waited (min) | Arrived | Started |
| --- | ---: | --- | ---: | ---: | --- | --- |
| Priority | 1 | P0006 Murat Celik | 5 | 2494 | 08:06 | 01:40+2d |
| Priority | 2 | P0011 Mert Turan | 5 | 2485 | 08:20 | 01:45+2d |
| Priority | 3 | P0017 Ismail Ozturk | 5 | 2485 | 08:30 | 01:55+2d |
| FIFO | 1 | P0200 Mustafa Demir | 4 | 2206 | 15:59 | 04:45+2d |
| FIFO | 2 | P0199 Busra Aslan | 4 | 2198 | 15:57 | 04:35+2d |
| FIFO | 3 | P0198 Ahmet Yildirim | 5 | 2194 | 15:56 | 04:30+2d |

*Table 7.3 — Top 3 longest waits under each policy (`+2d` = second day after 08:00 of day 1).*

**Verification.** Running the same simulation with `algs4 MinPQ` instead of the own binary
heap produced the identical treatment order, identical treatment start times and identical
waiting times for all 200 patients (`own binary heap matches algs4 MinPQ: YES`).

**Interpretation.**

1. **Triage works as intended.** Critical patients wait 24.18 min on average instead of
   944.64 min (−97.4 %), and the worst critical wait falls from 1,707 to 71 min. Emergency
   patients improve by 55.1 %. Across the two most urgent levels the average falls from
   1,036.48 to 380.71 min (−63.3 %) and the maximum from 2,164 to 659 min.
2. **The improvement is paid for by lower-urgency patients.** Urgent patients are 5.1 %
   slower; standard patients wait 73.6 % longer and non-urgent patients 125.6 % longer.
   Because a single doctor must still perform 2,695 patient-minutes of treatment, every
   minute saved for a critical patient is added to someone treated later. The priority
   policy deliberately postpones non-urgent patients.
3. **Overall average waiting time increases by 30.7 %** (1113.83 → 1455.85 min). This is not
   a contradiction: the priority queue does not minimise the sum of waiting times; it
   minimises waiting time for high-priority patients. For the 200-patient FIFO stream, the
   last arrivals already wait less than earlier ones would under triage, and inserting
   urgent patients ahead of many waiting patients shifts a large number of lower-priority
   waits upward.
4. **Starvation risk.** Under continuous arrivals of more urgent patients, non-urgent
   patients can be postponed for a long time (up to 2,494 min here). Practical triage systems
   add an aging mechanism so that a patient's effective priority improves the longer they
   wait (suggested as future work in Section 10).

### 7.3 Hand-Verified Example: Why Order Matters

Test 08 checks a crafted five-patient stream by hand. Service times: urgency 1 → 30,
2 → 20, 3 → 15, 4 → 10, 5 → 5 minutes.

| Patient | Urgency | Arrival | Service | Priority: start, wait, finish | FIFO: start, wait, finish |
| --- | ---: | ---: | ---: | --- | --- |
| P1 Standard | 4 | 0 | 10 | 0, 0, 10 (1st) | 0, 0, 10 (1st) |
| P2 Critical | 1 | 10 | 30 | 10, 0, 40 (2nd) | 30, 20, 60 (4th) |
| P3 Emergency | 2 | 20 | 20 | 40, 20, 60 (3rd) | 60, 40, 80 (5th) |
| P4 Non-urgent | 5 | 0 | 5 | 75, 75, 80 (5th) | 10, 10, 15 (2nd) |
| P5 Urgent | 3 | 5 | 15 | 60, 55, 75 (4th) | 15, 10, 30 (3rd) |

*Table 7.4 — Treatment order and waiting times for the crafted scenario.*

- **Priority order:** P1 (only arrival at minute 0), then at minute 10 the newly arrived
  critical P2 is treated immediately; P3 (emergency) follows; then P5 (urgent, arrived 5)
  and finally P4 (non-urgent, arrived 0). Total wait 150 min, average 30.0 min; critical
  levels 1–2 average 10.0 min, maximum 20 min.
- **FIFO order:** P1, P4 (arrival 0), P5 (arrival 5), P2 (arrival 10), P3 (arrival 20). Total
  wait 80 min, average 16.0 min; critical levels 1–2 average 30.0 min, maximum 40 min.
- Both policies finish at minute 80 because the total service time is 80 min. FIFO has the
  smaller total wait here, while the priority queue cuts the critical patient's wait from
  20 min to 0 and the critical-level average from 30 to 10 min. This tiny example reproduces
  the same trade-off observed on the 200-patient dataset.

### 7.4 Heap vs. FIFO: When to Use Which

| Criterion | Binary-heap priority queue | FIFO queue |
| --- | --- | --- |
| Time per insert / remove | O(log N) / O(log N) | O(1) / O(1) |
| Ordering guarantee | Best-priority element always served next | Arrival order only |
| Best for | Triage, scheduling with priorities, Dijkstra-like algorithms, top-k queries | Fair first-come-first-served service, buffering, breadth-first traversal, logs |
| Response to a late urgent arrival | Immediate promotion ahead of waiting lower-priority items | Must wait behind everyone who arrived earlier |
| Starvation | Possible for low-priority items under sustained load | Impossible (bounded by number of earlier arrivals) |
| Suitability for this system | Required policy: protects critical patients, the clinical objective | Baseline: simple and fast but unsafe for triage |

The asymptotic difference O(log N) vs O(1) is the price of maintaining order; Section 9
quantifies it. For realistic hospital datasets (hundreds of patients) both are far below
human time scales, so the priority queue's O(log N) cost is negligible compared with the
clinical benefit of urgency ordering.

---

## 8. Testing Methodology and Results

### 8.1 Testing Strategy

Testing combines white-box and black-box techniques without requiring any external test
framework: `test/hospital/test/HospitalSystemTest.java` is a self-contained runner with a
small assertion library (`check`, `assertTrue`, `assertNull`, `assertEquals`,
`expectThrows`) and temporary directories for file tests. Each test is independent; the
runner catches `Throwable`, reports `[PASS]` or `[FAIL]` with a stack trace, prints a summary
and exits with code 1 if any test fails. Random inputs use fixed seeds (`new Random(7)`, etc.)
so failures are reproducible. File tests create and delete their own temporary CSV files and
never modify the bundled dataset.

Coverage targets:

- **Unit level:** `Patient`, comparators, `BinaryHeapPriorityQueue`, CSV reader, generator,
  `SimulationResult`, `ReportService`, `PerformanceBenchmark` (smoke).
- **Integration level:** `PolicyComparison` (engine + all three queue implementations),
  `HospitalPrioritySystem` (hash table + two heaps + FIFO log), console transcripts produced
  by piping scripted input to `Main`.
- **Edge cases:** empty queues, empty streams, empty files, single patient, duplicates
  (keys and IDs), resizing up and down, equal keys with tie-breakers, maximum dataset
  boundaries, invalid numbers, negative values, blank strings, null arguments, end of input,
  k = 0 and k > N in top-k.
- **System level:** the interactive engine is compared against the batch engine on the full
  200-patient dataset (test 11); the shuffled input files and transcripts verify end-to-end
  behaviour.

### 8.2 Test Cases and Results

| # | Test | Key assertions | Result |
| ---: | --- | --- | --- |
| 01 | Patient validation, status transitions and service times | Trimming; valid urgency 1..5 and labels/service times (30/20/15/10/5); rejects urgency 0/6, blank/null ID/name, negative arrival, treatment before arrival; `markWaiting`/`markTreated`; illegal double treatment or re-entry throws `IllegalStateException`; `copy()` is fresh | PASS |
| 02 | Comparator ordering | `PatientComparator`: urgency, arrival, ID tie-break, equal keys → 0; `ArrivalComparator` order; `WaitingTimeComparator`: longer wait is greater, urgency tie-break, actual `MaxPQ.delMax` order `C1, B1, A1, D1` | PASS |
| 03 | Own binary heap returns patients in priority order | 60 random inserts; heap-order check and size after each insert; peek == next removed; removal order equals sorted order; heap property after each removal; underflow throws; comparisons counted | PASS |
| 04 | Own binary heap: resizing, duplicates, clear, underflow | 300 equal-key patients inserted (array growth); 295 removed (array shrink) and order by ID verified; regrow with 100 more; same object inserted three times removed three times; `clear`; null rejected | PASS |
| 05 | Own binary heap: snapshot is non-destructive | Snapshot of 40 random patients does not change size, comparison count, heap order or `peekNext`; snapshot equals actual removal order; empty snapshot is empty | PASS |
| 06 | Own binary heap vs `algs4 MinPQ` | 300 random patients over only 5 urgencies and 50 arrival values (many ties): identical size, identical 300-element snapshot order, identical removal order | PASS |
| 07 | FIFO queue returns patients in arrival order | Empty queue underflow on remove/peek; insertion order preserved regardless of urgency; peek, non-destructive snapshot, clear, null rejected, implementation name mentions `Queue` | PASS |
| 08 | Crafted simulation: priority vs FIFO waiting times | Exact treatment order and waiting-time sequences for the 5-patient scenario of Table 7.4; completion time 80 for both; totals 150 vs 80; averages 30.0 vs 16.0; critical averages 10.0 vs 30.0, maxima 20 vs 40; own heap and algs4 MinPQ agree | PASS |
| 09 | Simulation statistics, empty input, edge cases | Empty stream gives zeros; single patient arriving at 15 starts at 15 and finishes at 35; original patient stays `SCHEDULED`; invalid engine arguments; manual `SimulationResult` statistics (counts, averages, maxima, ranges, total, overall average, completion); untreated patient and invalid urgency rejected | PASS |
| 10 | `HospitalPrioritySystem` workflow | Empty system; case-insensitive IDs; arrival at 0 waiting immediately; future arrival scheduled; duplicate registration rejected; treatment timing and clock updates across 5 patients (waits 0, 0, 0, 5, 10); failed duplicate load preserves state; valid reload resets clock and log; `clear` | PASS |
| 11 | Interactive system vs batch engine | All 200 generated patients treated through `HospitalPrioritySystem` in the same order, with the same waiting time for every patient and the same overall average as `SimulationEngine` with `algs4 MinPQ` | PASS |
| 12 | Policy comparison on dataset | Own heap matches algs4; 200 treated under both; same per-level counts; critical average and maximum smaller under priority; non-urgent average larger; dataset objects stay `SCHEDULED`; empty comparison gives zero counts and a match | PASS |
| 13 | Generated dataset properties and `data/patients.csv` | 100-patient generation ≥ 100, unique IDs, arrivals in 0..479 sorted, non-blank names, status `SCHEDULED`; same seed reproduces every field; 200-patient dataset has all 5 urgency levels; count 0 and −5 rejected; bundled CSV exists, has ≥ 100 rows, unique IDs, sorted arrivals | PASS |
| 14 | CSV reader: valid, headerless, empty, round trip | UTF-8 BOM + header + blank lines parsed; headerless single record; empty file → empty list; writer/reader round trip of 25 generated patients in a nested directory | PASS |
| 15 | CSV reader: malformed input and missing file | Nine malformed files (too few/many columns, non-numeric urgency/arrival, urgency 6 and 0, negative arrival, blank name/ID) each report `line 2`; missing file throws `NoSuchFileException`; null path rejected | PASS |
| 16 | `ReportService`: `Merge.sort` order and `MaxPQ` top-k | Longest-first order with ties (`B` urgency 1 before `C` urgency 5 at 30 min); input list unchanged; top-2 and top-10 equal the ordering prefix; top-0 empty; untreated patient, negative k and null rejected | PASS |
| 17 | Performance benchmark smoke test | 128 and 512 patients: finite non-negative timings for all eight timing columns, positive comparison counts, comparisons grow with N; CSV has comment, header and two data rows; invalid sizes and trials rejected | PASS |

### 8.3 Test Execution Output

Command: `java -cp "out\classes;lib\algs4.jar" hospital.test.HospitalSystemTest` (or run
configuration `2. Run All Tests (17 tests)`). Full saved output:
`results/test_output.txt`.

```
Running Hospital Patient Priority Management System tests ...
================================================================================
[PASS] 01 - Patient validation, status transitions and service times
[PASS] 02 - PatientComparator, ArrivalComparator and WaitingTimeComparator ordering
[PASS] 03 - Own binary heap returns patients in priority order
[PASS] 04 - Own binary heap: resizing, duplicates, clear and underflow
[PASS] 05 - Own binary heap: snapshotInOrder is non-destructive
[PASS] 06 - Own binary heap agrees with algs4 MinPQ on random data
[PASS] 07 - FIFO queue returns patients in arrival order
[PASS] 08 - Crafted simulation: priority queue vs FIFO waiting times
[PASS] 09 - Simulation statistics, empty input and edge cases
[PASS] 10 - HospitalPrioritySystem workflow: register, look up, treat, load
[PASS] 11 - Interactive system matches the batch simulation engine
[PASS] 12 - Policy comparison on the generated dataset
[PASS] 13 - Generated dataset properties and data/patients.csv
[PASS] 14 - CSV reader: valid, headerless, empty and round-trip files
[PASS] 15 - CSV reader: malformed input and missing file
[PASS] 16 - ReportService: Merge.sort ordering and MaxPQ top-k
[PASS] 17 - Performance benchmark smoke test
================================================================================
Tests passed: 17, failed: 0, total: 17
Total test-suite execution time: 0.37 s (includes one benchmark smoke run)
```

### 8.4 System-Level Evidence

- **Interactive transcript** (`results/console_demo.txt`, input `scripts/demo_input.txt`):
  default dataset loads automatically (2 waiting, 198 scheduled); waiting list at 08:00 and
  at 09:00; `P0001` treated (wait 0, finishes 08:30); `P0015` (critical, arrived 08:27) treated
  next at 08:30 (wait 3) instead of FIFO; lookup `p0004` → `WAITING - position 1 of 28`;
  lookup `P0015` → `TREATED`; treated log; partial session report (2 treated, top-5 longest
  waits); registration of `P0201` with invalid urgency `9` rejected and re-prompted, then
  arrival default = current clock 60 → waiting; treat next → `P0201`; lookups; policy
  comparison on 201 patients; exit.
- **Policy comparison transcript** (`results/policy_comparison_200.txt`, input
  `scripts/comparison_input.txt`): the full comparison report of Section 7.2.
- **Error-handling transcript** (`results/error_handling_demo.txt`, input
  `scripts/error_handling_input.txt`): `abc` and `99` rejected at the menu; missing file,
  duplicate-ID dataset (`P9001`) and malformed CSV (line 3 urgency 9) rejected without losing
  the loaded dataset; lookup `P9999` not found; duplicate registration `P0001` rejected;
  unknown `Zzz` not found; exit.

### 8.5 Threats to Validity and Testing Limitations

- The suite is self-contained rather than JUnit-based; it provides clear pass/fail reporting
  and nonzero exit on failure, but does not integrate with IDE test runners or coverage
  tools.
- Randomised tests use fixed seeds; they cover many ties but are not exhaustive. Property-
  based or fuzz testing would strengthen the evidence further.
- Benchmark timings depend on the JVM, JIT, garbage collector and machine; medians, warm-up
  and inner repetitions reduce noise but absolute numbers are not portable.
- The simulation was verified against hand calculations on small scenarios and against
  itself between the interactive and batch engines; there is no external clinical reference
  dataset.

---

## 9. Performance Evaluation

### 9.1 Environment and Benchmark Settings

| Component | Value |
| --- | --- |
| CPU | Intel Core Ultra 5 225F |
| RAM | 15.7 GB |
| Operating system | Microsoft Windows 11 Pro (version 10.0.26300) |
| Java | OpenJDK 25.0.5.1 LTS (Temurin-25.0.5.1+2, 64-bit) |
| Compiler | javac 25.0.5.1 |
| Library | `lib/algs4.jar` (official Princeton algs4, 1,187,711 bytes) |
| Dataset sizes N | 1,000; 2,000; 4,000; 8,000; 16,000; 32,000; 64,000 (seed 2026, fresh per N) |
| Trials | 5 timed trials per N; median reported |
| Warm-up | 2 runs on 2,000 patients before measuring |
| Timer | `algs4 Stopwatch` (1 ms resolution), inner repetition count R = min(250, ⌈120,000 / N⌉) |
| Total benchmark wall-clock time | 5.96 s (including warm-up) |

**Measurement procedure.** `Stopwatch` reports elapsed seconds with millisecond resolution.
For each operation the code repeats the complete work R times inside one stopwatch window
and divides by R, yielding sub-millisecond average times: R = 120 (N = 1,000), 60 (2,000),
30 (4,000), 15 (8,000), 8 (16,000), 4 (32,000), 2 (64,000). Each timing excludes generating
the dataset (done once per N before the trials). Insertion and removal phases are timed
separately: for a structure, R heaps/queues are filled during the insert window and then all
R are drained during the remove window, so removal timing contains no insertion cost.
Comparator calls are counted exactly by `BinaryHeapPriorityQueue` during the last repetition
(deterministic).

### 9.2 Raw Benchmark Results

Source: `results/benchmark_output.txt` and `results/benchmark_results.csv`.

| N | R | Own insert (ms) | Own remove (ms) | algs4 insert (ms) | algs4 remove (ms) | FIFO add (ms) | FIFO remove (ms) | PQ simulation (ms) | FIFO simulation (ms) | Own heap comparisons |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1,000 | 120 | 0.0167 | 0.0917 | 0.0167 | 0.1000 | 0.0083 | 0.0083 | 0.2500 | 0.1333 | 16,890 |
| 2,000 | 60 | 0.0167 | 0.2000 | 0.0167 | 0.2167 | 0.0167 | 0.0000 | 0.5000 | 0.2667 | 37,668 |
| 4,000 | 30 | 0.0667 | 0.5333 | 0.1000 | 0.5333 | 0.0333 | 0.0000 | 1.3000 | 0.6333 | 83,410 |
| 8,000 | 15 | 0.2000 | 1.2667 | 0.2667 | 1.2000 | 0.1333 | 0.0667 | 2.8000 | 1.4000 | 182,850 |
| 16,000 | 8 | 0.5000 | 3.5000 | 0.5000 | 3.8750 | 0.1250 | 0.1250 | 7.7500 | 3.6250 | 397,488 |
| 32,000 | 4 | 1.7500 | 12.2500 | 1.5000 | 14.0000 | 0.7500 | 0.0000 | 23.5000 | 12.5000 | 859,358 |
| 64,000 | 2 | 4.0000 | 35.5000 | 5.0000 | 37.0000 | 1.5000 | 0.5000 | 63.0000 | 27.5000 | 1,845,833 |

*Table 9.1 — Median times in milliseconds (five trials; each value averaged over R inner
repetitions). Own = `BinaryHeapPriorityQueue`; algs4 = `Algs4MinPQAdapter` (`MinPQ`); FIFO =
`FifoPatientQueue` (`Queue`). Simulation columns time the complete `SimulationEngine.run`
including data-structure copies and arrival scheduling.*

### 9.3 Derived Results

| N | Own total ins+rem (ms) | algs4 total (ms) | FIFO total (ms) | PQ sim (ms) | FIFO sim (ms) | Sim ratio PQ/FIFO | Calls / (N log₂ N) | Calls per heap op = Calls / (2N) | ratio to log₂ N |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1,000 | 0.108 | 0.117 | 0.017 | 0.250 | 0.133 | 1.88 | 1.695 | 8.445 | 0.847 |
| 2,000 | 0.217 | 0.233 | 0.017 | 0.500 | 0.267 | 1.88 | 1.718 | 9.417 | 0.859 |
| 4,000 | 0.600 | 0.633 | 0.033 | 1.300 | 0.633 | 2.05 | 1.743 | 10.426 | 0.871 |
| 8,000 | 1.467 | 1.467 | 0.200 | 2.800 | 1.400 | 2.00 | 1.763 | 11.428 | 0.881 |
| 16,000 | 4.000 | 4.375 | 0.250 | 7.750 | 3.625 | 2.14 | 1.779 | 12.422 | 0.889 |
| 32,000 | 14.000 | 15.500 | 0.750 | 23.500 | 12.500 | 1.88 | 1.794 | 13.427 | 0.897 |
| 64,000 | 39.500 | 42.000 | 2.000 | 63.000 | 27.500 | 2.29 | 1.806 | 14.421 | 0.903 |

*Table 9.2 — Totals (insert + remove), simulation ratio, and normalised comparison counts.
log₂ N values: 9.966, 10.966, 11.966, 12.966, 13.966, 14.966, 15.966.*

### 9.4 Analysis

1. **Own heap vs. library heap (correctness and competitiveness).** The total time of the own
   heap is within a few percent of `algs4 MinPQ` at every size: 0.108 vs 0.117 ms at
   N = 1,000; 4.000 vs 4.375 ms at 16,000; 39.500 vs 42.000 ms at 64,000. At N = 32,000 the
   own heap is faster (14.0 vs 15.5 ms); at N = 64,000 the library's removal phase is
   slightly faster (37.0 vs 35.5 ms for the own heap). These small differences are within
   JIT and measurement noise, and both implementations perform the same number of
   comparisons asymptotically. Combined with the exact order equivalence in tests 06 and 12,
   this shows the from-scratch heap is a correct and practical implementation.
2. **Heap vs. FIFO: O(log N) vs. O(1).** FIFO add+remove is the fastest column at every size:
   0.017 ms at N = 1,000 and 2.000 ms at N = 64,000, where the own heap needs 39.500 ms —
   about **19.75× slower** in total. The gap grows with N because each heap operation walks
   up/down O(log N) levels while enqueue/dequeue touch only head/tail references. Insertion
   alone is cheaper for the heap than removal (4.0 vs 35.5 ms at N = 64,000) because `swim`
   moves each new element only a few levels on average for random data, whereas `sink`
   traverses nearly the whole height and performs two comparisons per level.
3. **Growth rate.** Doubling N multiplies the own heap's total time by roughly 2.7–3.5 in the
   large-size range (1.467 → 4.000 → 14.000 → 39.500 ms), somewhat above the ideal
   N log N factor of about 2.15–2.33. This is expected from cache effects, object allocation
   and garbage collection when arrays and node objects become larger; the asymptotic trend
   remains clearly super-linear relative to FIFO's doubling ratio (≈ 2.0–2.7 at small sizes
   where the 1 ms timer resolution dominates, and 2.0 from 32,000 to 64,000: 1.0 → 2.0 ms).
4. **Comparator-call evidence for O(N log N) and O(log N).** `Calls / (N log₂ N)` stays
   between 1.695 and 1.806 (mean 1.757) across a 64× range of N, so the total number of
   comparisons grows as Θ(N log₂ N) for insert-all plus remove-all. Per heap operation the
   count is 8.44 … 14.42 comparisons, which is 0.847 … 0.903 times log₂ N — squarely inside
   the theoretical bounds (≤ 1 + log₂ N for insertion, ≤ 1 + 2 log₂ N for removal). The
   slight upward drift of the ratio is consistent with the average swim/sink depth growing
   as the heap height grows.
5. **End-to-end simulation time.** The priority-policy simulation takes about 1.9–2.3× the
   FIFO simulation time across all sizes (e.g. 63.0 vs 27.5 ms at N = 64,000; 23.5 vs
   12.5 ms at 32,000). Both simulations build an arrival `MinPQ`, copy all patients and
   compute all statistics; the difference comes from the waiting-room operations. The FIFO
   simulation is not O(N) overall in this implementation because of the arrival heap, but
   its waiting-room part is O(N) while the priority waiting-room part is O(N log N).
6. **Relevance to the hospital dataset.** For N = 200, every operation is far below a
   millisecond (the N = 1,000 simulation is 0.25 ms for the priority policy). The choice
   between the two policies is therefore governed by patient outcomes, not by heap
   overhead; the O(log N) cost matters only at large scale or in high-throughput settings.

### 9.5 Charts

![Queue processing time: own heap, algs4 MinPQ, FIFO](../results/chart_queue_processing.svg)

*Figure 9.1 — Time to insert all N patients and remove them all (own heap vs. algs4 MinPQ
vs. FIFO). Generated from `results/benchmark_results.csv`.*

![Simulation time: priority vs FIFO](../results/chart_simulation_time.svg)

*Figure 9.2 — End-to-end simulation time under both policies (same engine, different
waiting-room queue).*

![Comparator calls of the own heap vs N log N reference](../results/chart_heap_comparisons.svg)

*Figure 9.3 — Measured comparator calls of `BinaryHeapPriorityQueue` against the reference
curve c · N log₂ N (c = 1.76, the mean of the per-size ratios).*

### 9.6 Threats to Validity

- **Timer resolution:** `Stopwatch` has 1 ms resolution; inner repetitions R amortize it, but
  the smallest average values (e.g. FIFO remove at N = 2,000 reported as 0.0000 ms) are
  quantized and should be read as "below the resolution". This affects only tiny
  sub-millisecond values and not the overall trends.
- **JIT compilation and garbage collection:** warm-up and 5-trial medians reduce, but do not
  eliminate, JIT and GC noise; a single outlier trial is ignored by the median. Timings vary
  between runs and machines, while comparison counts are deterministic.
- **Microbenchmark scope:** the benchmark measures one thread, one JVM (no JMH harness), and
  the datasets are synthetic random streams. Different urgency distributions would change
  average swim/sink depths.
- **Input size range:** N up to 64,000 is sufficient to observe the N log N growth; larger
  sizes would increase GC pressure and run time.

---

## 10. Conclusion and Possible Improvements

### 10.1 Summary of Achievements

The project delivered a complete, tested and documented Hospital Patient Priority Management
System:

- **Correct priority waiting room:** a comparator-ordered priority queue treats critical and
  emergency patients first and breaks ties by arrival time and ID.
- **Independent core implementation:** `BinaryHeapPriorityQueue` implements the binary
  min-heap from scratch with `swim`, `sink`, resizing, comparison counting and a
  non-destructive ordered snapshot; it matches `algs4 MinPQ` exactly on random and real data.
- **Required comparison completed:** on the same 200-patient stream, the priority policy
  reduces the average waiting time of critical/emergency patients by 63.3 % (380.71 vs
  1036.48 min) and the maximum by 69.5 % (659 vs 2164 min), at the cost of longer waits for
  lower-urgency patients (non-urgent +125.6 %) and a 30.7 % higher overall average.
- **Complexity explained and measured:** heap operations are O(log N) while FIFO operations
  are O(1); measured comparator calls follow c · N log₂ N (mean c = 1.757) and increase from
  8.4 to 14.4 per heap operation as log₂ N grows from ≈ 10 to ≈ 16.
- **Library and language requirements fulfilled:** `MinPQ`, `MaxPQ`, `Queue`,
  `SeparateChainingHashST`, `Merge`, `Stopwatch` and custom `java.util.Comparator`s are used
  for their proper purposes.
- **Quality assurance:** 17 automated tests pass covering validation, edge cases, resizing,
  duplicates, CSV errors, statistics, reports, the full workflow and benchmark smoke tests;
  the console app handles invalid input and EOF gracefully.
- **Full documentation and reproducibility:** README, this report, UML class/state/sequence
  diagrams, four charts, saved transcripts and scripts that regenerate every result.

### 10.2 Lessons Learned

1. A priority queue changes *who* waits, not *how much total work exists*; evaluating a policy
   requires per-group metrics, not only the overall average.
2. Encapsulating the policy behind a common interface (`PatientQueue`) makes controlled
   experiments trivial and eliminates confounding differences between simulations.
3. Testing a data structure against a trusted library implementation on inputs with many
   equal keys is an effective way to detect tie-breaking and invariant bugs; two failures
   found during development (a reversed `MaxPQ` comparator and a message expectation in a
   test) were caught immediately by the suite.
4. A 1 ms stopwatch needs inner repetitions to measure sub-millisecond operations; counting
   comparisons provides deterministic evidence that complements wall-clock timings.
5. Defensive boundaries (constructor validation, transactional loading, EOF-safe input)
   substantially improve robustness of an interactive console program.

### 10.3 Limitations

- Single doctor with deterministic service times; no stochastic arrivals or treatment
  durations.
- No aging mechanism: non-urgent patients can be postponed substantially under load.
- Console-only interface; no database persistence or export of reports beyond CSV/SVG/text.
- Benchmark is a single-JVM microbenchmark without a statistical framework.

### 10.4 Possible Improvements

1. **Multiple doctors / treatment rooms:** maintain an array of waiting-room priority queues
   and assign each arriving patient to the least-loaded doctor (a natural extension to
   multi-way heaps or a global heap feeding idle doctors).
2. **Aging (anti-starvation):** periodically increase the effective priority of patients who
   have waited beyond a threshold; requires a heap that supports `decrease-key` or a
   `IndexMinPQ`, which would be an interesting extension of the own heap implementation.
3. **Richer simulation:** stochastic service times, urgent inter-arrival patterns, lunch
   breaks, and time-varying arrival rates; compare additional policies (e.g. weighted fair
   queueing, earliest-deadline-first).
4. **Additional own implementations:** a from-scratch merge sort or hash table to reduce
   reliance on the library for comparison, and an indexed heap to support arbitrary priority
   updates (cancel/update registration).
5. **Interactive features:** editing/cancelling a registration, exporting reports to CSV/PDF,
   a simple JavaFX/Swing GUI with a live waiting-list view.
6. **Testing and benchmarking infrastructure:** JUnit 5 tests integrated into a CI workflow
   (GitHub Actions), property-based tests for heap invariants, and a JMH-based benchmark for
   more rigorous statistics (confidence intervals, multiple forks).
7. **Persistence:** store registered patients and treatment history in a file or lightweight
   database so sessions can resume.
8. **Usability:** command-line arguments for batch mode (e.g. direct comparison report file),
   configurable service times and urgency labels, and localisation.

### 10.5 Final Remark

Project 5 demonstrates that a classic data structure — the binary heap — is small enough to
implement from scratch with confidence, yet has a direct impact on a real scheduling problem:
moving from FIFO to urgency-ordered care dramatically reduces waiting for the most critical
patients, while its O(log N) cost remains negligible at realistic scales.

---

## 11. References

[1] R. Sedgewick and K. Wayne, *Algorithms*, 4th ed. Upper Saddle River, NJ: Addison-Wesley,
2011.

[2] R. Sedgewick and K. Wayne, "Algorithms, 4th Edition — Booksite and Java Code," Princeton
University. [Online]. Available: https://algs4.cs.princeton.edu/ (Java library: https://algs4.cs.princeton.edu/code/) — classes `MinPQ`, `MaxPQ`, `Queue`, `SeparateChainingHashST`, `Merge`, `Stopwatch`.

[3] Oracle, "Java Platform, Standard Edition 25 & Java Development Kit 25 API Specification,"
2026. [Online]. Available: https://docs.oracle.com/en/java/javase/25/docs/api/ — `java.util.Comparator`, `java.lang.Comparable`, `java.util.Objects`.

[4] T. H. Cormen, C. E. Leiserson, R. L. Rivest, and C. Stein, *Introduction to Algorithms*,
4th ed. Cambridge, MA: MIT Press, 2022 — chapters on heapsort, priority queues and hash
tables.

[5] M. A. Weiss, *Data Structures and Algorithm Analysis in Java*, 3rd ed. Boston, MA:
Pearson, 2012 — priority queues (binary heaps) and hashing.

[6] A. Hasan and L. Limani, "Data Structures — Individual Term Project 2026/2027," course
brief (PDF), 2026 — Project 5: Hospital Patient Priority Management System.

[7] Mermaid, "Diagramming and charting tool — documentation." [Online]. Available:
https://mermaid.js.org/ — used for the class, state and sequence diagrams in Section 4
(sources in `docs/diagrams/*.mmd`).

---

## Appendix A — Reproducing the Results

All commands are executed from the project root.

| Step | IntelliJ IDEA | Command line (Windows PowerShell) |
| --- | --- | --- |
| Compile | Build → Rebuild Project | `powershell -ExecutionPolicy Bypass -File scripts\build.ps1` |
| Run tests | Run configuration `2. Run All Tests (17 tests)` | `powershell -ExecutionPolicy Bypass -File scripts\run_tests.ps1` |
| Console app | Run configuration `1. Console App (Main)` | `powershell -ExecutionPolicy Bypass -File scripts\run_app.ps1` |
| Generate dataset | Run configuration `3. Generate Dataset (200 patients)` | `java -cp "out\classes;lib\algs4.jar" hospital.io.PatientDatasetGenerator 200 data/patients.csv 2026` |
| Benchmark + charts | Run configurations `4. Performance Benchmark`, `5. Generate Report Charts` | `powershell -ExecutionPolicy Bypass -File scripts\run_benchmark.ps1` |
| Everything above + transcripts | — | `powershell -ExecutionPolicy Bypass -File scripts\regenerate_results.ps1` |
| Re-render UML diagrams (internet) | — | `powershell -ExecutionPolicy Bypass -File scripts\render_diagrams.ps1` |

## Appendix B — Evidence Files

| File | Produced by | Content |
| --- | --- | --- |
| `data/patients.csv` | `PatientDatasetGenerator` (200, seed 2026) | 200 simulated patients |
| `results/generator_output.txt` | Generator | Count and urgency distribution |
| `results/test_output.txt` | `HospitalSystemTest` | 17 PASS lines, summary, 0.37 s |
| `results/benchmark_output.txt` | `PerformanceBenchmark` | Raw benchmark table |
| `results/benchmark_results.csv` | `PerformanceBenchmark` | Machine-readable benchmark data |
| `results/chart_*.svg` | `BenchmarkChartGenerator` | Four charts used in this report |
| `results/console_demo.txt` | `Main` + `scripts/demo_input.txt` | Full interactive session transcript |
| `results/policy_comparison_200.txt` | `Main` + `scripts/comparison_input.txt` | Comparison report for 200 patients |
| `results/error_handling_demo.txt` | `Main` + `scripts/error_handling_input.txt` | Validation and error-handling transcript |
| `docs/diagrams/class_diagram.png`, `state_diagram.png`, `sequence_diagram.png` | `scripts/render_diagrams.ps1` (Mermaid) | UML figures of Section 4 |
