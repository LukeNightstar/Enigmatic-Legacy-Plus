#!/usr/bin/env bash
# Boots the dev server and client and drives the client through the dev-only mod in src/devhooks.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

# Gradle and the game need Java 21. The machine's default java is newer, so JAVA_HOME is set here whatever the caller exported.
JAVA21=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
[[ -d "$JAVA21" ]] || JAVA21="$(/usr/libexec/java_home -v 21)"
export JAVA_HOME="$JAVA21"

OFFSET="${EL_PORT_OFFSET:-0}"
export EL_PORT_OFFSET="$OFFSET"
SERVER_PORT=$((25885 + 2 * OFFSET))
RCON_PORT=$((25886 + 2 * OFFSET))
RCON_PASSWORD=enigmaticlegacyplus
SERVER_DIR="$ROOT/runs/server"
CLIENT_DIR="$ROOT/runs/client"
SERVER_LOG="$ROOT/runs/server-console.log"
CLIENT_LOG="$ROOT/runs/client-console.log"

usage() {
    cat <<EOF
Usage: tools/dev.sh <command>

  server-up            Boot the dev server on 127.0.0.1:$SERVER_PORT (RCON $RCON_PORT) and wait for Done. Before the first boot it
                       writes runs/server/eula.txt and sets online-mode=false, enable-rcon, rcon.port, rcon.password, server-port
                       and server-ip in runs/server/server.properties, so the offline dev client and RCON work with no manual
                       step. The world is set to a peaceful morning with the day and weather cycles off.
  rcon "<command>"     Run one server command over RCON and print the reply, as in rcon "op Dev".
  server-down          Stop the dev server.
  client-up            Start the dev client as player Dev, joining 127.0.0.1:$SERVER_PORT, and wait until the server logs the join.
                       The server must be up. Before the first start it sets pauseOnLostFocus:false in runs/client/options.txt,
                       so a window in the background does not open the pause menu. The window opens on the desktop: the driver
                       needs no focus, so leave it alone.
  client-reconnect     Make the running client join the server again after a kick or a server restart, and wait for the
                       join. It works while the client is in no world (the disconnect screen, the title screen).
  client-down          Stop the dev client.
  eldev "<action> [args]"
                       Run one enigmaticlegacyplus_dev driver action on the Dev client and print its JSON result. Exits 1 when the
                       result has "ok":false. Needs the server and the client up.
                       Keys are a key mapping by short name (jump, sneak, sprint, forward, back, left, right, togglePerspective,
                       the key it is bound to now), a keyboard key by name (space, f5, e, escape, enter, left.shift, left_shift),
                       or a GLFW code. Sneak is "sneak" or left.shift, jump is "jump" or space, F5 is "f5" or togglePerspective.
                       Input:   chat <text>, type <text>, chars <text> (typed into the focused screen), enter,
                                key <key> (press and release in the same frame; a movement key never registers),
                                keydown|keyup <key> (hold a key until keyup),
                                hold <key> <ticks> [delay] [repeat][, <key> <ticks> [delay] [repeat]]... (press now or after delay client
                                ticks, release that many ticks later: "hold space 3"; "hold jump 2, sneak 5 2" presses sneak 2 ticks
                                after jump; a trailing "repeat" also sends a GLFW_REPEAT event on every tick the key is down, as an OS
                                does for a held key: "hold x 30 repeat"),
                                look <yaw> <pitch> (set the player's rotation), bindkey <mapping id> <key>,
                                click|rclick <guiX> <guiY> [button], mousedown <guiX> <guiY> [button], mouseup [button],
                                clickslot <slot> [button], shiftslot <slot>, use|attack (what the crosshair is on),
                                hover <guiX> <guiY>|off, hoverslot <slot>.
                       Observe: state (JSON: player = pos, deltaMovement, yaw, pitch, onGround, pose, isAutoSpinAttack,
                                isFallFlying, health, gamemode, camera, flying, mayfly (the raw ability flag), mayFly (with the
                                creative flight attribute), creativeFlight, experience, curios = slot id to items;
                                also inventory, screen, carried, tooltips, toasts, chat, window, sounds, held keys,
                                trace and record progress),
                                trace <ticks 1..200> (starts one sample per client tick, replaces an earlier trace, returns at
                                once), tracedump [from [count]] (the samples as rows under "columns": tick, x, y, z, dx, dy, dz,
                                yaw, pitch, ground, spin, pose, height, fallFly, sneak, jump, flying, mayfly, hurt, camY (camera height
                                in the last frame), camHit (frames since the last sample whose camera was within 0.05 of a
                                block), camLow (lowest camera height above the drawn feet in those frames); "running" says
                                whether it still records; a long dump stops early and "next" is the index to ask for),
                                screenshot <name> (runs/client/screenshots/<name>.png),
                                record <name> <ticks> (one screenshot per client tick in runs/client/screenshots/<name>/0001.png
                                ..., returns at once; state.record shows progress; ffmpeg -framerate 20 -i %04d.png makes a video),
                                guiscale <n>, resize <width> <height> (window points; Retina makes the frames twice as large).

EL_PORT_OFFSET=n moves the server to 25885+2n and RCON to 25886+2n.
EL_LOG_LEVEL=DEBUG on server-up or client-up logs DEBUG lines (the default is INFO).
EOF
}

java_pids_in() {
    lsof -a -c java -d cwd -Fpn 2>/dev/null | awk -v dir="$1" '/^p/ { pid = substr($0, 2) } /^n/ && substr($0, 2) == dir { print pid }'
}

port_pid() {
    lsof -tiTCP:"$1" -sTCP:LISTEN 2>/dev/null | head -1 || true
}

wait_for_log() {
    local log="$1" pattern="$2" pid="$3" timeout="$4" started
    started=$(date +%s)
    until grep -q "$pattern" "$log" 2>/dev/null; do
        if ! kill -0 "$pid" 2>/dev/null; then
            echo "dev.sh: process exited before '$pattern'. Last lines of $log:" >&2
            tail -40 "$log" >&2
            return 1
        fi
        if (($(date +%s) - started > timeout)); then
            echo "dev.sh: timed out after ${timeout}s waiting for '$pattern' in $log" >&2
            return 1
        fi
        sleep 0.5
    done
}

rcon() {
    python3 -I "$ROOT/tools/rcon.py" "$RCON_PORT" "$RCON_PASSWORD" "$@"
}

# Sets key=value in a server.properties (separator =) or key:value in an options.txt (separator :), keeping every other line.
set_line() {
    local file="$1" separator="$2" key="$3" value="$4"
    touch "$file"
    if grep -q "^$key$separator" "$file"; then
        sed -i '' "s|^$key$separator.*|$key$separator$value|" "$file"
    else
        printf '%s%s%s
' "$key" "$separator" "$value" >>"$file"
    fi
}

prepare_server() {
    local props="$SERVER_DIR/server.properties"
    mkdir -p "$SERVER_DIR"
    echo "eula=true" >"$SERVER_DIR/eula.txt"
    set_line "$props" = online-mode false
    set_line "$props" = enforce-secure-profile false
    set_line "$props" = enable-rcon true
    set_line "$props" = rcon.port "$RCON_PORT"
    set_line "$props" = rcon.password "$RCON_PASSWORD"
    set_line "$props" = server-port "$SERVER_PORT"
    set_line "$props" = server-ip 127.0.0.1
    # An RCON reply would otherwise show up in the chat of every op, the Dev player's included.
    set_line "$props" = broadcast-rcon-to-ops false
}

prepare_client() {
    local options="$CLIENT_DIR/options.txt"
    mkdir -p "$CLIENT_DIR"
    set_line "$options" : pauseOnLostFocus false
    set_line "$options" : tutorialStep none
    set_line "$options" : onboardAccessibility false
}

# Hostile mobs kept killing the test player at night, so every dev world is a peaceful morning with the clock and weather stopped.
# Peaceful also removes summoned hostile mobs; run "rcon 'difficulty easy'" for a test that needs one.
peaceful_morning() {
    local setup
    for setup in "difficulty peaceful" "gamerule doDaylightCycle false" "gamerule doWeatherCycle false" "time set 1000" "weather clear"; do
        rcon "$setup" >/dev/null
    done
}

cmd_server_up() {
    if [[ -n "$(port_pid "$SERVER_PORT")" ]]; then
        echo "dev.sh: something already listens on $SERVER_PORT. Run tools/dev.sh server-down first." >&2
        return 1
    fi
    prepare_server
    mkdir -p "$ROOT/runs"
    local started
    started=$(date +%s)
    nohup sh ./gradlew runDevServer --console=plain >"$SERVER_LOG" 2>&1 &
    echo $! >"$ROOT/runs/server.pid"
    wait_for_log "$SERVER_LOG" 'Done (' "$!" 600
    peaceful_morning
    echo "dev.sh: server up on 127.0.0.1:$SERVER_PORT, RCON $RCON_PORT, $(($(date +%s) - started))s including Gradle"
}

cmd_server_down() {
    local gradle_pid
    gradle_pid="$(cat "$ROOT/runs/server.pid" 2>/dev/null || true)"
    if [[ -n "$(port_pid "$RCON_PORT")" ]]; then
        rcon stop >/dev/null || true
    fi
    for _ in $(seq 1 120); do
        [[ -z "$(port_pid "$SERVER_PORT")" ]] && { [[ -z "$gradle_pid" ]] || ! kill -0 "$gradle_pid" 2>/dev/null; } && break
        sleep 0.5
    done
    local java_pid
    java_pid="$(port_pid "$SERVER_PORT")"
    [[ -n "$java_pid" ]] && kill "$java_pid"
    [[ -n "$gradle_pid" ]] && kill "$gradle_pid" 2>/dev/null || true
    rm -f "$ROOT/runs/server.pid"
    echo "dev.sh: server down"
}

# Waits until the server has logged more joins of Dev than the count given.
wait_for_join() {
    local joins="$1" started
    started=$(date +%s)
    until (($(grep -ac 'Dev joined the game' "$SERVER_LOG" 2>/dev/null || true) > joins)); do
        if (($(date +%s) - started > 120)); then
            echo "dev.sh: Dev did not join within 120s. See $CLIENT_LOG and $SERVER_LOG" >&2
            return 1
        fi
        sleep 0.5
    done
}

cmd_client_up() {
    local launcher
    launcher="$(cat "$ROOT/runs/client.pid" 2>/dev/null || true)"
    if [[ -n "$(java_pids_in "$CLIENT_DIR")" ]] || { [[ -n "$launcher" ]] && kill -0 "$launcher" 2>/dev/null; }; then
        echo "dev.sh: a client is already running. Run tools/dev.sh client-down first." >&2
        return 1
    fi
    if [[ -z "$(port_pid "$SERVER_PORT")" ]]; then
        echo "dev.sh: no server listens on $SERVER_PORT. Run tools/dev.sh server-up first." >&2
        return 1
    fi
    prepare_client
    local joins
    joins="$(grep -ac 'Dev joined the game' "$SERVER_LOG" 2>/dev/null || true)"
    mkdir -p "$ROOT/runs"
    nohup sh ./gradlew runDevClient --console=plain >"$CLIENT_LOG" 2>&1 &
    echo $! >"$ROOT/runs/client.pid"
    wait_for_log "$CLIENT_LOG" 'Connecting to 127.0.0.1' "$!" 600
    wait_for_join "$joins"
    echo "dev.sh: client up, Dev joined 127.0.0.1:$SERVER_PORT, log $CLIENT_LOG"
}

cmd_client_reconnect() {
    if [[ -z "$(java_pids_in "$CLIENT_DIR")" ]]; then
        echo "dev.sh: no client is running. Run tools/dev.sh client-up." >&2
        return 1
    fi
    local joins
    joins="$(grep -ac 'Dev joined the game' "$SERVER_LOG" 2>/dev/null || true)"
    # The dev mod on the client reads this file while it is in no world, and connects to the address in it.
    printf '127.0.0.1:%s\n' "$SERVER_PORT" >"$CLIENT_DIR/eldev-reconnect"
    wait_for_join "$joins"
    echo "dev.sh: Dev joined 127.0.0.1:$SERVER_PORT again"
}

cmd_client_down() {
    local gradle_pid pid
    gradle_pid="$(cat "$ROOT/runs/client.pid" 2>/dev/null || true)"
    for pid in $(java_pids_in "$CLIENT_DIR"); do kill "$pid"; done
    [[ -n "$gradle_pid" ]] && kill "$gradle_pid" 2>/dev/null || true
    rm -f "$ROOT/runs/client.pid"
    for _ in $(seq 1 60); do [[ -z "$(java_pids_in "$CLIENT_DIR")" ]] && break; sleep 0.5; done
    echo "dev.sh: client down"
}

cmd_eldev() {
    (($# == 1)) || { echo 'dev.sh: usage: tools/dev.sh eldev "<action> [args]"' >&2; return 1; }
    local reply id line started
    reply="$(rcon "eldev Dev $1")"
    id="$(sed -n 's/.*enigmaticlegacyplus_dev: sent \([0-9][0-9]*\).*/\1/p' <<<"$reply")"
    [[ -n "$id" ]] || { echo "dev.sh: eldev was not sent: $reply" >&2; return 1; }
    started=$(date +%s)
    until line="$(grep -a -m1 "enigmaticlegacyplus_dev: result $id " "$SERVER_LOG")"; do
        if (($(date +%s) - started >= 20)); then
            echo "dev.sh: no result for eldev request $id within 20s" >&2
            return 1
        fi
        sleep 0.2
    done
    line="${line#*enigmaticlegacyplus_dev: result $id }"
    printf '%s\n' "$line"
    [[ "$line" != '{"ok":false'* ]]
}

case "${1:-}" in
    server-up) shift; cmd_server_up "$@" ;;
    rcon) shift; rcon "$@" ;;
    server-down) shift; cmd_server_down ;;
    client-up) shift; cmd_client_up "$@" ;;
    client-reconnect) shift; cmd_client_reconnect ;;
    client-down) shift; cmd_client_down ;;
    eldev) shift; cmd_eldev "$@" ;;
    *) usage; [[ -z "${1:-}" ]] || exit 1 ;;
esac
