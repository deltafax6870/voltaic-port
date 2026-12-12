# Contributing

## Optimization and benchmark contributions

Read the [detailed optimization report](optimization.md) before changing performance-sensitive code.
Preserve the original creators and license notices. Identify a measured hot path,
retain a compatible baseline, and show correctness before timing the changed code.
Include raw paired measurements and the exact fixture/benchmark source. Run the
relevant native integration checks before proposing a runtime change.

Use thread-confined scratch only where ownership is explicit. Keep entity/world
mutation on the owning Minecraft thread. Deferred render submissions must own
immutable snapshots; never hand reusable scratch buffers to a later frame.

Committed measurements must omit personal identifiers, machine names, absolute
workspace paths, network addresses, player identifiers, and secrets. Do not commit
raw game logs or local authentication/configuration files. Keep source revisions,
artifact digests, game/toolchain versions, sample counts, and measurement units.
