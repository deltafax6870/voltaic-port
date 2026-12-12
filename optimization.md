# Voltaic: optimization report

[README](README.md) · [Benchmark contribution guide](CONTRIBUTING.md)

## Recorded results

“Original” means the compatible native baseline before the measured optimization.
It does not compare a running Minecraft 1.21.1 instance with Minecraft 26.1.2.
The numbers describe only the operation named in each row.

| Measured operation | Unit | Original median | Optimized median | Samples per variant |
|---|---|---:|---:|---:|
| Connection key CPU | nanoseconds / lookup | 79.3092 | 17.8984 | 16 |
| Connection key allocation | bytes / lookup | 64 | 0 | 16 |

![Original versus optimized measurements](benchmarks/results/original-vs-optimized.svg)

[Raw measured CSV](benchmarks/results/voltaic-connection-key.csv) · [Normalized plotting data](benchmarks/results/comparison.csv) · [Machine-readable summary](benchmarks/results/summary.json)

## What changed

Cable model data publishes immutable packed connection snapshots. Repeated mesh
cache-key queries reuse that published snapshot instead of constructing a List
and backing array from the supplier result. Publication preserves the six-face
connection state; it does not expose a mutable array to mesh workers. Atlas sprite
caches are replaced atomically on reload, and GUI tint scratch is thread-local.

## Measurement protocol and limits

This retained experiment compares actual production
ModelPropertyConnections.snapshot(ModelData) with the original
List.of(supplier.get()) key operation. It cycles through all 729 combinations of
six faces with three connection states. Java 25 uses eight warmup rounds,
sixteen paired alternating samples, one million queries per sample, thread CPU
time, allocated-byte counters, and an observable result sink.

This chart measures steady-state key retrieval only. It excludes snapshot
publication, mesh construction, GPU work, and whole-game retained heap or FPS.
The original raw samples are committed with their existing measured precision.
The benchmark source is included in src/test/java/voltaic/ConnectionBenchmarkTest.java;
run `./gradlew test --tests voltaic.ConnectionBenchmarkTest --info` after the
normal native build dependencies have been prepared.

## Recreate the plot

Install the plotting requirements in a separate Python environment, then run:

```sh
python3 -m pip install -r benchmarks/requirements.txt
python3 benchmarks/plot.py
```

The plotting script reads only committed comparison.csv. It does not inspect local
logs, authentication, launcher configuration, user directories, or network data.
Bars represent medians, dots show individual retained samples, and whiskers show
the interquartile range when enough samples are present. A single aggregate is
shown as a scalar with no invented uncertainty. SVG and PNG outputs are retained.

## Privacy and interpretation

Committed data retains sample numbers, units, game/toolchain versions, source
revisions, and integrity hashes. Names, player IDs, IP/MAC addresses, hostnames,
absolute workspace paths, tokens, and credentials are omitted. Original creator
attribution and license notices remain intact in the source repository.

Allocation is newly allocated bytes on the measuring thread; it is not retained
heap, RSS, or GPU memory. CPU time is not player-visible network latency. A cache
can reduce allocation while retaining memory, and multithreading can add overhead.
Neither a successful build nor a shorter startup log is a performance benchmark.
Full-modpack TPS, FPS, memory, and multiplayer behavior need their own matched
workloads before those broader improvements can be claimed.
