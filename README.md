# Mars Robot Simulator

Toy robot on a 5x5 table, driven by `PLACE X,Y,F`, `MOVE`, `LEFT`, `RIGHT` and `REPORT`. A Java 21 CLI plus an interactive web UI; the simulation core has no framework dependencies.

## Quick start

Requires JDK 21+. Maven is not needed (wrapper included). To skip building, download `mars-robot-1.1.0.jar` (CLI) or `mars-robot-1.1.0-web.jar` (web UI) from [Releases](https://github.com/YuqingLethe/4G_Clinical_Mars_Robot/releases) and drop `target/` from the commands below.

| Task | macOS / Linux | Windows (PowerShell) |
|---|---|---|
| Build + run all tests | `./mvnw clean verify` | `.\mvnw.cmd clean verify` |
| Run a file | `java -jar target/mars-robot-1.1.0.jar samples/example-c.txt` | `java -jar target\mars-robot-1.1.0.jar samples\example-c.txt` |
| Pipe stdin | `printf 'PLACE 0,0,NORTH\nMOVE\nREPORT\n' \| java -jar target/mars-robot-1.1.0.jar` | `"PLACE 0,0,NORTH","MOVE","REPORT" \| java -jar target\mars-robot-1.1.0.jar` |
| Type commands | `java -jar target/mars-robot-1.1.0.jar` | `java -jar target\mars-robot-1.1.0.jar` |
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

## Web UI

`./mvnw clean verify` also builds `target/mars-robot-1.1.0-web.jar` (Spring Boot, self-contained).

| Task | Command |
|---|---|
| Start | `java -jar target/mars-robot-1.1.0-web.jar`, then open http://localhost:8080 |
| Start on another port | add `--server.port=9090` |
| Start from source | `./mvnw spring-boot:run` (Windows: `.\mvnw.cmd spring-boot:run`) |
| Stop | Ctrl-C |

One robot, three equal ways to control it; the table and the log show the result of all three.

| Part | Role | Clear button clears |
|---|---|---|
| **Table** | Output: robot position, pulse on success, shake when ignored | The robot (log keeps a `— table cleared —` marker) |
| **Log** | Output: every command tagged `click` / `command` / `script`, with its result or the reason it was ignored | Log entries only |
| ① **Click & drive** | Click a tile to `PLACE` (with the chosen facing); buttons or keys `↑` `←` `→` `R` | — |
| ② **Command** | Type any single command, e.g. `PLACE 1,2,NORTH` | — (empties itself after Send) |
| ③ **Script** | Several commands sent one step at a time (paste a file from `samples/`); ① and ② are locked while it runs. **Example** puts the example script back | Script text only |

### API

Each request runs **one** command. The robot is kept per browser session (`HttpSession` cookie); no database.

| Endpoint | Body | Returns |
|---|---|---|
| `GET /api/simulation` | none | Current state |
| `POST /api/simulation/commands` | `{"command": "MOVE"}` | New state + outcome of this command |
| `POST /api/simulation/reset` | none | Empty table |

```json
{"table": {"width": 5, "height": 5},
 "robot": {"x": 0, "y": 4, "facing": "NORTH"},
 "outcome": {"type": "IGNORED", "message": "MOVE ignored: robot would fall off the table"}}
```

| Field | Values |
|---|---|
| `robot` | `null` until the first valid PLACE |
| `outcome.type` | `UPDATED`, `REPORTED` (`message` is `X,Y,F`), `IGNORED` (`message` is the reason), `SKIPPED` (blank or comment) |
| Errors | `400` with `{"error": "..."}` for a blank, missing or multi-line command; ignored commands are still `200` |

Try it with curl (`-c`/`-b` keep the session cookie):

```bash
curl -c s.txt -b s.txt -H 'Content-Type: application/json' -d '{"command":"PLACE 0,0,NORTH"}' localhost:8080/api/simulation/commands
curl -c s.txt -b s.txt -H 'Content-Type: application/json' -d '{"command":"REPORT"}' localhost:8080/api/simulation/commands
```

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
| `web` | `SimulationController`, `dto/` records, static `index.html` / `app.js` / `style.css` | Maps HTTP to `Simulator`; the only package that uses Spring |

| Decision | Why |
|---|---|
| Robot is immutable; "not placed" is `Optional.empty()` | No null checks or `placed` flag; invalid states can't exist |
| Fall check lives in `MoveCommand`, PLACE check in `PlaceCommand` | Each rule is in exactly one place |
| "Ignore until placed" lives in `RobotCommand` | Shared by MOVE/LEFT/RIGHT/REPORT; not repeated |
| `sealed` interfaces for `Command`, `Outcome` and `ParseResult` | Compiler checks every case is handled |
| Parser never throws; returns `Parsed(command)` or `Invalid(reason)` | Bad input can't crash the run, and the user learns why |
| Table size is a constructor argument (default 5x5), exposed as `--size` | Other sizes or obstacles later only touch `Table` |
| No framework in the core | The web layer was added without changing any rule; only a `table()` getter was added |
| Web state in `HttpSession`, one `Simulator` per session | Step-by-step API without a database; sessions are isolated; access is synchronized per simulator |
| JSON uses DTO records, not domain objects | The API contract can't change by accident when the domain changes |
| Two jars from one build | CLI jar stays small (~40 KB) and framework-free at runtime; web jar is self-contained |
| UI is plain HTML/JS, no build step | Light; user input is rendered with `textContent`, never as HTML |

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
| `web` | Each endpoint with MockMvc (state across requests, isolated sessions, ignored commands, 400s); a real-server test for the page and session cookie |

Tests are grouped with `@Nested` by method or endpoint under test.

| To add a sample | File |
|---|---|
| Input commands | `samples/name.txt` |
| Expected stdout | `samples/name.expected` |
| Extra CLI options (optional) | `samples/name.args`, e.g. `--size 3x3` |

## Possible next steps

| Extension | Change needed |
|---|---|
| Angular / React UI | Replace the static page; the JSON API stays the same |
| State in a database or Redis | Replace the `HttpSession` lookup in `SimulationController` |
| Table size in the web UI | Accept a size on reset; `Simulator` already supports it |
| Obstacles | Extend `Table.contains` |
| Multiple robots | One `Simulator` per robot, or a robot id on commands |

## AI usage

| Tool | Used for |
|---|---|
| Claude Code | Planning, scaffolding classes and tests, review suggestions, README draft |
| Me | Scope and design decisions, reviewing every change, running and verifying the build and samples |
