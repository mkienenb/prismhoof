# Implementation learnings: Unicorn Attack Animations

Append-only. Record something here only if the next agent working in this area would
otherwise have to re-derive it. Cross-cutting facts about the current code state, and
gotchas spanning more than one phase.

Phase-scoped discoveries go in that phase's own Learnings section instead.

This is not a retrospective. Do not record what changed or why the plan moved.

## Test harnesses

Both stood up in `pose-state-machine`.

- **Kotest** specs are in `src/test/kotlin`, run by `./gradlew test`. Anything they touch
  must be reachable without a world — `HornedEntity` is not constructible off a server.
  Factor pure arithmetic out of the entity (as `RearSpec` was) rather than trying to mock
  one. Kotest 5.9.1; `useJUnitPlatform()` is required or Gradle silently finds zero tests.
- **Fabric gametest**: `./gradlew runGametest`. The test class is
  `gametest/PoseGameTest.kt`, in the **main** source set, registered under the
  `fabric-gametest` entrypoint in `fabric.mod.json`. Two traps:
  - It must be a `class`, not an `object`. Minecraft reflects a no-arg constructor out of
    the registered class and a Kotlin `object`'s is private. For the same reason the
    entrypoint takes **no** `"adapter": "kotlin"`, unlike `main` and `client`.
  - Main source set, not a `gametest` one, because Fabric Loader resolves every entrypoint
    class when the real jar loads. A class that exists only in a side source set would
    dangle and the mod would fail to load in production. The entrypoint is only *invoked*
    under `-Dfabric-api.gametest`, so it stays inert in a normal launch.
- The gametest can read and write `internal` entity state (`pose`, `poseTicks`,
  `pairCooldown`) directly — same Gradle module, so no test-only accessors are needed.
- `./gradlew runGametest` emits loom deprecation warnings for `name`, `source`, `vmArg`
  and `runDir`. They are loom's own, not ours, and the run passes.
