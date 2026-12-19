# Mars Robot Simulator

Toy robot on a 5x5 table, driven by `PLACE X,Y,F`, `MOVE`, `LEFT`, `RIGHT` and `REPORT`. A Java 21 CLI with no framework dependencies.

## Quick start

Requires JDK 21+. Maven is not needed (wrapper included; use `mvnw.cmd` on Windows).

| Task | Command |
|---|---|
| Build + run all tests | `./mvnw clean verify` |
| Run a file | `java -jar target/mars-robot-1.0-SNAPSHOT.jar samples/example-c.txt` |
| Pipe stdin | `printf 'PLACE 0,0,NORTH\nMOVE\nREPORT\n' \| java -jar target/mars-robot-1.0-SNAPSHOT.jar` |
| Type interactively | `java -jar target/mars-robot-1.0-SNAPSHOT.jar` (Ctrl-D to finish) |
| Explain ignored commands | add `-v` / `--verbose` (reasons go to stderr) |
| Custom table size | add `-s` / `--size WxH`, e.g. `java -jar target/mars-robot-1.0-SNAPSHOT.jar --size 3x3 samples/small-table.txt` |
| Help | `-h` / `--help` |

| Exit code | Meaning |
|---|---|
| 0 | Success |
| 1 | File missing or unreadable |
| 2 | Invalid arguments |

## Rules and assumptions

| Situation | Behaviour |
|---|---|
| Commands before the first valid PLACE | Ignored |
| PLACE off the table | Ignored; robot stays where it was (or stays unplaced) |
| MOVE that would fall off | Ignored; later commands still run |
| Repeated PLACE | Allowed; replaces the robot |
| REPORT output | `X,Y,F` on stdout, e.g. `3,3,NORTH` |
| Letter case, extra whitespace | Accepted: `place 1 , 2 , north` |
| Malformed line (`PLACE 1,2`, `MOVE 3`, `JUMP`) | Ignored; `--verbose` says why, e.g. `'UP' is not a direction (NORTH, EAST, SOUTH, WEST)` |
| Blank lines, `#` comments (whole-line or trailing) | Skipped, e.g. `MOVE  # north edge` runs MOVE |
| Output timing | Each REPORT prints immediately, not at end of input |

## Design

| Package | Contents | Notes |
|---|---|---|
| `domain` | `Direction`, `Position`, `Table`, `Robot` | Immutable records/enum; no I/O |
| `command` | `Command` + 5 implementations, `Outcome`, `CommandParser`, `ParseResult` | Commands return an `Outcome` (`Updated` / `Reported` / `Ignored(reason)`) instead of printing |
| `simulation` | `Simulator` | Holds the current robot; executes one line at a time |
| `cli` | `Main` | Argument handling and I/O only |

| Decision | Why |
|---|---|
| Robot is immutable; "not placed" is `Optional.empty()` | No null checks or `placed` flag; invalid states can't exist |
| Fall check lives in `MoveCommand`, PLACE check in `PlaceCommand` | Each rule is in exactly one place |
| "Ignore until placed" lives in `RobotCommand` | Shared by MOVE/LEFT/RIGHT/REPORT; not repeated |
| `sealed` interfaces for `Command`, `Outcome` and `ParseResult` | Compiler checks every case is handled |
| Parser never throws; returns `Parsed(command)` or `Invalid(reason)` | Bad input can't crash the run, and the user learns why |
| Table size is a constructor argument (default 5x5), exposed as `--size` | Other sizes or obstacles later only touch `Table` |
| No framework | Spec needs none; keeps the core reusable from a web layer |

## Rules I challenged (slightly)

| Spec says | Choice | Reason |
|---|---|---|
| Ignored commands are silently discarded | Still silent by default; `--verbose` explains each on stderr | Debuggable without changing the required output |
| Exact command format | Case-insensitive, spaces around commas allowed | Friendlier for typed input |
| Input is file or stdin | Both, plus `#` comments (whole-line or trailing) and an interactive hint | Self-documenting test data, better CLI UX |
| Table is 5x5 | 5x5 by default; `--size WxH` for any other size | Shows the rules don't depend on the hard-coded size |

## Tests

| Area | Covers |
|---|---|
| `domain` | Rotations, every edge and corner, non-square tables, immutability |
| `command` | Each command placed/unplaced, falls on all 4 edges, valid and malformed PLACE syntax |
| `simulation` | Classic examples, re-PLACE, ignored-before-PLACE, perimeter walk, custom table |
| `cli` | stdin, file, `--verbose`, `--size`, help, bad arguments, missing file |
| `samples/` | Every `*.txt` is run through the CLI and compared with its `*.expected` file |

Tests are grouped with `@Nested` by method under test.

| To add a sample | File |
|---|---|
| Input commands | `samples/name.txt` |
| Expected stdout | `samples/name.expected` |
| Extra CLI options (optional) | `samples/name.args`, e.g. `--size 3x3` |

## Possible next steps

| Extension | Change needed |
|---|---|
| REST API | New `web` package (Spring Boot controller + DTOs) calling `Simulator`; core unchanged |
| Angular / React UI | Calls the REST API and draws the grid |
| Obstacles | Extend `Table.contains` |
| Multiple robots | One `Simulator` per robot, or a robot id on commands |

## AI usage

| Tool | Used for |
|---|---|
| Claude Code | Planning, scaffolding classes and tests, review suggestions, README draft |
| Me | Scope and design decisions, reviewing every change, running and verifying the build and samples |
