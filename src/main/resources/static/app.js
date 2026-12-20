"use strict";

// One robot, three inputs (click & drive, command, script), two shared outputs (table, log).
// Every input sends exactly one command per request; the server keeps the robot per session.

const API = "/api/simulation";
const STEP_DELAY_MS = 500;
const MAX_LOG_ENTRIES = 200;
const ARROWS = { NORTH: "▲", EAST: "▶", SOUTH: "▼", WEST: "◀" };
const KEY_COMMANDS = { ArrowUp: "MOVE", ArrowLeft: "LEFT", ArrowRight: "RIGHT", r: "REPORT", R: "REPORT" };
// Shown on load and restored by the Example button: the brief's example C, ending at 3,3,NORTH.
const EXAMPLE_SCRIPT = ["PLACE 1,2,EAST", "MOVE", "MOVE", "LEFT", "MOVE", "REPORT"].join("\n");

const board = document.getElementById("board");
const status = document.getElementById("status");
const log = document.getElementById("log");
const clickCard = document.getElementById("card-click");
const commandCard = document.getElementById("card-command");
const commandForm = document.getElementById("command-form");
const commandInput = document.getElementById("command-input");
const scriptForm = document.getElementById("script-form");
const scriptInput = document.getElementById("script-input");
const runScriptButton = document.getElementById("run-script");
const stopScriptButton = document.getElementById("stop-script");

let boardSize = null;
let scriptRunning = false;
// Requests run one after another, so fast clicks are applied in the order they were made.
let queue = Promise.resolve();

function enqueue(task) {
    queue = queue.then(task);
    return queue;
}

async function request(path, body) {
    const options = body === undefined
        ? { method: "GET" }
        : { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) };
    const response = await fetch(API + path, options);
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
        throw new Error(data.error || `HTTP ${response.status}`);
    }
    return data;
}

/** @param source "click", "command" or "script": shown in the log so it is clear who did what. */
function sendCommand(command, source) {
    return enqueue(async () => {
        try {
            const state = await request("/commands", { command });
            render(state);
            animate(state);
            addLog(source, command, state.outcome);
        } catch (error) {
            addLog(source, command, { type: "ERROR", message: error.message });
        }
    });
}

// ---- table -------------------------------------------------------------------------------

function buildBoard(width, height) {
    board.replaceChildren();
    board.style.setProperty("--columns", width);
    // Top row is the north edge, so y counts down while x counts up.
    for (let y = height - 1; y >= 0; y--) {
        for (let x = 0; x < width; x++) {
            const cell = document.createElement("button");
            cell.type = "button";
            cell.className = (x + y) % 2 === 0 ? "cell alt" : "cell";
            cell.dataset.x = x;
            cell.dataset.y = y;
            cell.title = `PLACE ${x},${y}`;
            cell.setAttribute("aria-label", `Tile ${x},${y}`);

            const robot = document.createElement("span");
            robot.className = "robot";
            const coordinate = document.createElement("span");
            coordinate.className = "coordinate";
            coordinate.textContent = `${x},${y}`;

            cell.append(robot, coordinate);
            board.append(cell);
        }
    }
    boardSize = `${width}x${height}`;
}

function robotCell(robot) {
    return robot ? board.querySelector(`.cell[data-x="${robot.x}"][data-y="${robot.y}"]`) : null;
}

function render(state) {
    const { width, height } = state.table;
    if (boardSize !== `${width}x${height}`) {
        buildBoard(width, height);
    }
    const occupied = robotCell(state.robot);
    for (const cell of board.children) {
        cell.classList.toggle("occupied", cell === occupied);
        cell.querySelector(".robot").textContent = cell === occupied ? ARROWS[state.robot.facing] : "";
    }
    status.textContent = state.robot
        ? `Robot at ${state.robot.x},${state.robot.y} facing ${state.robot.facing}`
        : "Robot is not on the table yet";
}

/** Makes the effect of any input visible on the table: pulse on success, shake when ignored. */
function animate(state) {
    const type = state.outcome && state.outcome.type;
    const effect = { UPDATED: "pulse", REPORTED: "flash", IGNORED: "shake" }[type];
    const target = robotCell(state.robot) || (type === "IGNORED" ? board : null);
    if (!effect || !target) {
        return;
    }
    target.classList.remove("pulse", "flash", "shake");
    void target.offsetWidth; // restart the animation if the same class is applied twice in a row
    target.classList.add(effect);
}

// ---- log ---------------------------------------------------------------------------------

function describe(outcome) {
    switch (outcome.type) {
        case "UPDATED": return "✓";
        case "REPORTED": return `→ ${outcome.message}`;
        case "IGNORED": return outcome.message;
        case "SKIPPED": return "skipped (blank or comment)";
        default: return `error: ${outcome.message}`;
    }
}

function appendLogItem(item) {
    log.prepend(item);
    while (log.children.length > MAX_LOG_ENTRIES) {
        log.lastElementChild.remove();
    }
}

function addLog(source, command, outcome) {
    const item = document.createElement("li");
    item.className = `log-${outcome.type.toLowerCase()}`;
    const tag = document.createElement("span");
    tag.className = `source source-${source}`;
    tag.textContent = source;
    const text = document.createElement("code");
    text.textContent = command;
    const result = document.createElement("span");
    result.className = "result";
    result.textContent = describe(outcome);
    item.append(tag, text, result);
    appendLogItem(item);
}

function addLogMarker(text) {
    const item = document.createElement("li");
    item.className = "log-marker";
    item.textContent = `— ${text} —`;
    appendLogItem(item);
}

// ---- input 1: click & drive --------------------------------------------------------------

function selectedFacing() {
    return document.querySelector("input[name=facing]:checked").value;
}

board.addEventListener("click", (event) => {
    const cell = event.target.closest(".cell");
    if (cell && !scriptRunning) {
        sendCommand(`PLACE ${cell.dataset.x},${cell.dataset.y},${selectedFacing()}`, "click");
    }
});

document.querySelectorAll("[data-command]").forEach((button) => {
    button.addEventListener("click", () => sendCommand(button.dataset.command, "click"));
});

document.addEventListener("keydown", (event) => {
    const typing = event.target.closest("input[type=text], input:not([type]), textarea");
    if (typing || scriptRunning || event.ctrlKey || event.metaKey || event.altKey) {
        return;
    }
    const command = KEY_COMMANDS[event.key];
    if (command) {
        event.preventDefault();
        sendCommand(command, "click");
    }
});

// ---- input 2: command --------------------------------------------------------------------

commandForm.addEventListener("submit", (event) => {
    event.preventDefault();
    const command = commandInput.value.trim();
    if (command) {
        sendCommand(command, "command");
        commandInput.value = "";
    }
});

// ---- input 3: script ---------------------------------------------------------------------

/** While a script plays, the other inputs are locked so their commands never interleave with it. */
function setScriptRunning(running) {
    scriptRunning = running;
    runScriptButton.disabled = running;
    stopScriptButton.disabled = !running;
    for (const card of [clickCard, commandCard]) {
        card.classList.toggle("locked", running);
        card.querySelectorAll("button, input").forEach((control) => { control.disabled = running; });
    }
    board.classList.toggle("locked", running);
}

scriptForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const lines = scriptInput.value.split(/\r?\n/)
        .map((line) => line.trim())
        .filter((line) => line && !line.startsWith("#"));
    if (lines.length === 0) {
        return;
    }
    setScriptRunning(true);
    for (const line of lines) {
        if (!scriptRunning) {
            break;
        }
        await sendCommand(line, "script");
        await new Promise((resolve) => setTimeout(resolve, STEP_DELAY_MS));
    }
    setScriptRunning(false);
});

stopScriptButton.addEventListener("click", () => setScriptRunning(false));

document.getElementById("example-script").addEventListener("click", () => {
    scriptInput.value = EXAMPLE_SCRIPT;
    scriptInput.focus();
});

document.getElementById("clear-script").addEventListener("click", () => {
    scriptInput.value = "";
    scriptInput.focus();
});

// ---- clear buttons on the outputs --------------------------------------------------------

document.getElementById("clear-table").addEventListener("click", () => {
    setScriptRunning(false);
    enqueue(async () => {
        try {
            render(await request("/reset", {}));
            addLogMarker("table cleared");
        } catch (error) {
            addLog("click", "Clear table", { type: "ERROR", message: error.message });
        }
    });
});

document.getElementById("clear-log").addEventListener("click", () => log.replaceChildren());

// ---- start -------------------------------------------------------------------------------

scriptInput.value = EXAMPLE_SCRIPT;

enqueue(async () => {
    try {
        render(await request(""));
    } catch (error) {
        status.textContent = `Cannot reach the server: ${error.message}`;
    }
});
