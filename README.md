# Mars Robot Simulator

Toy robot on a 5x5 table, driven by `PLACE X,Y,F`, `MOVE`, `LEFT`, `RIGHT` and `REPORT`. A Java 21 CLI with no framework dependencies.

## Quick start

Requires JDK 21+. Maven is not needed (wrapper included). To skip building, download `mars-robot-1.0.0.jar` from [Releases](https://github.com/YuqingLethe/4G_Clinical_Mars_Robot/releases) and drop `target/` from the commands below.

| Task | macOS / Linux | Windows (PowerShell) |
|---|---|---|
| Build + run all tests | `./mvnw clean verify` | `.\mvnw.cmd clean verify` |
| Run a file | `java -jar target/mars-robot-1.0.0.jar samples/example-c.txt` | `java -jar target\mars-robot-1.0.0.jar samples\example-c.txt` |
| Pipe stdin | `printf 'PLACE 0,0,NORTH\nMOVE\nREPORT\n' \| java -jar target/mars-robot-1.0.0.jar` | `"PLACE 0,0,NORTH","MOVE","REPORT" \| java -jar target\mars-robot-1.0.0.jar` |
| Type commands | `java -jar target/mars-robot-1.0.0.jar` | `java -jar target\mars-robot-1.0.0.jar` |
| From an IDE | Run `com.yoki.marsrobot.cli.Main` (add `-v` as a program argument) | same |

| Option | Effect |
|---|---|
| `-v`, `--verbose` | Explain each ignored command on stderr |
| `-s`, `--size WxH` | Table size, e.g. `--size 3x3 samples/small-table.txt` (default 5x5) |
| `-h`, `--help` | Show usage |

### Typing commands

One command per line; only `REPORT` prints a result (`X,Y,F`). Add `-v` to see why a command was ignored.

| To finish | macOS / Linux terminal | Windows terminal | IntelliJ console |
|---|---|---|---|
| Type `EXIT` or `QUIT` | ✓ | ✓ | ✓ |
| Send end of input | Ctrl-D | Ctrl-Z, then Enter | Cmd-D (macOS), Ctrl-D (Windows) |
| Abort | Ctrl-C | Ctrl-C | Stop button |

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
| `EXIT` / `QUIT` | Stops reading input (CLI control, not a robot command; not in the spec) |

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
| Input is file or stdin | Both, plus `#` comments (whole-line or trailing) and a usage hint on stderr when reading stdin | Self-documenting test data; typed input doesn't look frozen when commands print nothing |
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
