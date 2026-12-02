#!/usr/bin/env bash
set -euo pipefail

export PATH="/opt/homebrew/bin:/usr/local/bin:$PATH"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
STATE="$ROOT/.dev-run"
mkdir -p "$STATE"

if [[ ! -f compose.dev.yaml ]]; then echo 'Missing compose.dev.yaml in project root.' >&2; exit 1; fi
if ! docker info >/dev/null 2>&1; then echo 'Start Docker Desktop first.' >&2; exit 1; fi
for command in mvn npm curl ollama lsof pgrep; do
  if ! command -v "$command" >/dev/null 2>&1; then echo "Missing required command: $command" >&2; exit 1; fi
done

# Only accept simple KEY=VALUE entries from .env (if present), never execute the file.
get_env() {
  local key="$1" fallback="$2" value=""
  if [[ -f .env ]]; then
    value="$(grep -E "^${key}=" .env | tail -n 1 | cut -d= -f2- || true)"
    value="${value%$'\r'}"
  fi
  printf '%s' "${value:-$fallback}"
}

# Isolated development configuration (completely separate from production DB and port 8080).
DEV_DB_NAME="${DEV_DB_NAME:-$(get_env DEV_DB_NAME student_ai_dev)}"
DEV_DB_USER="${DEV_DB_USER:-$(get_env DEV_DB_USER student_ai_dev)}"
DEV_DB_PASSWORD="${DEV_DB_PASSWORD:-$(get_env DEV_DB_PASSWORD student_ai_dev_password)}"
DEV_DB_PORT="${DEV_DB_PORT:-$(get_env DEV_DB_PORT 5434)}"
DEV_BACKEND_PORT="${DEV_BACKEND_PORT:-$(get_env DEV_BACKEND_PORT 8081)}"
DEV_FRONTEND_PORT="${DEV_FRONTEND_PORT:-$(get_env DEV_FRONTEND_PORT 5173)}"
DEV_START_TIMEOUT="${DEV_START_TIMEOUT:-$(get_env DEV_START_TIMEOUT 120)}"
OLLAMA_MODEL="${OLLAMA_MODEL:-$(get_env OLLAMA_MODEL llama3.1:8b)}"

if [[ "$DEV_BACKEND_PORT" == "8080" || "$DEV_FRONTEND_PORT" == "8080" ]]; then
  echo 'Port 8080 is reserved for production. Refusing to start development on port 8080.' >&2
  exit 1
fi
if [[ "$DEV_DB_PORT" == "5432" ]]; then
  echo 'Port 5432 is reserved and must not be used for the isolated development database. Refusing to start.' >&2
  exit 1
fi
if ! [[ "$DEV_START_TIMEOUT" =~ ^[0-9]+$ ]] || (( DEV_START_TIMEOUT < 5 )); then
  echo "Invalid DEV_START_TIMEOUT value '$DEV_START_TIMEOUT' (must be an integer >= 5)." >&2
  exit 1
fi

# Prevent any production DB/port variables from leaking into the development backend process.
unset DB_NAME DB_USER DB_PASSWORD DB_URL PORT

export SPRING_PROFILES_ACTIVE="dev"
export DEV_PORT="$DEV_BACKEND_PORT"
export DEV_DB_NAME DEV_DB_USER DEV_DB_PASSWORD DEV_DB_PORT
export DEV_DB_URL="jdbc:postgresql://127.0.0.1:${DEV_DB_PORT}/${DEV_DB_NAME}"
export OLLAMA_BASE_URL="http://localhost:11434"
export OLLAMA_MODEL
export VITE_API_PROXY_TARGET="http://127.0.0.1:${DEV_BACKEND_PORT}"

# Strictly match only Student AI development processes for this repository.
matches_process() {
  local role="$1" pid="$2" cmd
  [[ "$pid" =~ ^[0-9]+$ ]] || return 1
  kill -0 "$pid" 2>/dev/null || return 1
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  case "$role" in
    backend)
      [[ "$cmd" == *"$ROOT/backend"* && ( "$cmd" == *spring-boot:run* || "$cmd" == *StudentAiApplication* ) ]]
      ;;
    frontend)
      [[ "$cmd" == *"$ROOT/frontend"* && "$cmd" == *vite* ]]
      ;;
    ollama)
      [[ "$cmd" == *ollama* && "$cmd" == *serve* ]]
      ;;
    *) return 1 ;;
  esac
}

signal_tree() {
  local sig="$1" pid="$2" child
  [[ "$pid" =~ ^[0-9]+$ ]] || return 0
  if ! kill -0 "$pid" 2>/dev/null; then return 0; fi
  while read -r child; do
    [[ -z "$child" ]] || signal_tree "$sig" "$child"
  done < <(pgrep -P "$pid" 2>/dev/null || true)
  kill "-$sig" "$pid" 2>/dev/null || true
}

group_has_processes() {
  local pid="$1" is_pg_leader="$2"
  if kill -0 "$pid" 2>/dev/null; then
    return 0
  fi
  if [[ "$is_pg_leader" == "1" ]] && pgrep -g "$pid" >/dev/null 2>&1; then
    return 0
  fi
  return 1
}

stop_started_service() {
  local role="$1" pid="$2" pid_file="$STATE/$1.pid" pgid is_pg_leader=0
  [[ "$pid" =~ ^[0-9]+$ ]] || { rm -f "$pid_file"; return 0; }

  if ! kill -0 "$pid" 2>/dev/null; then
    rm -f "$pid_file"
    return 0
  fi
  if ! matches_process "$role" "$pid"; then
    rm -f "$pid_file"
    return 0
  fi

  pgid="$(ps -p "$pid" -o pgid= 2>/dev/null | tr -d '[:space:]' || true)"
  if [[ "$pgid" == "$pid" ]]; then
    is_pg_leader=1
  fi

  if [[ "$role" == "frontend" ]]; then
    kill -TERM "$pid" 2>/dev/null || true
  elif [[ "$is_pg_leader" == "1" ]]; then
    kill -TERM -- -"$pid" 2>/dev/null || true
  else
    signal_tree TERM "$pid"
  fi

  local sent_group_term=0
  for _ in {1..16}; do
    if ! group_has_processes "$pid" "$is_pg_leader"; then
      rm -f "$pid_file"
      return 0
    fi
    if [[ "$role" == "frontend" && "$is_pg_leader" == "1" && "$sent_group_term" == "0" ]] && ! kill -0 "$pid" 2>/dev/null; then
      kill -TERM -- -"$pid" 2>/dev/null || true
      sent_group_term=1
    fi
    sleep 0.5
  done

  if group_has_processes "$pid" "$is_pg_leader"; then
    if [[ "$is_pg_leader" == "1" ]]; then
      kill -KILL -- -"$pid" 2>/dev/null || true
    elif matches_process "$role" "$pid"; then
      signal_tree KILL "$pid"
    fi
    for _ in {1..4}; do
      if ! group_has_processes "$pid" "$is_pg_leader"; then
        break
      fi
      sleep 0.5
    done
  fi

  rm -f "$pid_file"
}

started_backend_pid=""
started_frontend_pid=""
started_ollama_pid=""
started_db_dev=0
cleanup_in_progress=0

cleanup_startup() {
  local reason="$1"
  if [[ "$cleanup_in_progress" == "1" ]]; then return 0; fi
  cleanup_in_progress=1

  echo "" >&2
  echo "Cleaning up development services started during this run (${reason})..." >&2

  if [[ -n "$started_frontend_pid" ]]; then
    stop_started_service frontend "$started_frontend_pid"
  fi
  if [[ -n "$started_backend_pid" ]]; then
    stop_started_service backend "$started_backend_pid"
  fi
  if [[ -n "$started_ollama_pid" ]]; then
    prod_app_running="$(docker compose -f compose.yaml ps --status running --services 2>/dev/null | grep -cx app || true)"
    if [[ "$prod_app_running" == "0" ]]; then
      stop_started_service ollama "$started_ollama_pid"
    else
      rm -f "$STATE/ollama.pid"
    fi
  fi
  if [[ "$started_db_dev" == "1" ]]; then
    docker compose -f compose.dev.yaml stop db-dev >/dev/null 2>&1 || true
  fi
  echo "Cleanup complete. Production services and ngrok were not affected." >&2
}

on_interrupt() {
  trap - INT TERM
  cleanup_startup "interrupted"
  exit 130
}

# Detect already-running tracked development processes and clean up stale PID files safely.
for role in backend frontend; do
  pid_file="$STATE/$role.pid"
  if [[ -f "$pid_file" ]]; then
    existing_pid="$(tr -d '[:space:]' < "$pid_file" || true)"
    if matches_process "$role" "$existing_pid"; then
      echo "Development $role is already running (PID $existing_pid). Stop it first with: ./scripts/dev-stop.sh" >&2
      exit 1
    else
      rm -f "$pid_file"
    fi
  fi
done
if [[ -f "$STATE/ollama.pid" ]]; then
  existing_ollama_pid="$(tr -d '[:space:]' < "$STATE/ollama.pid" || true)"
  if ! matches_process ollama "$existing_ollama_pid"; then
    rm -f "$STATE/ollama.pid"
  fi
fi

check_port_free() {
  local port="$1" label="$2" listeners
  listeners="$(lsof -nP -iTCP:"$port" -sTCP:LISTEN 2>/dev/null || true)"
  if [[ -n "$listeners" ]]; then
    echo "Port $port is already in use ($label cannot start)." >&2
    printf '%s\n' "$listeners" >&2
    echo "Stop the process using port $port (or run ./scripts/dev-stop.sh if it is a dev server) and try again." >&2
    exit 1
  fi
}

# Verify required development ports are free before launching anything.
check_port_free "$DEV_BACKEND_PORT" "development backend"
check_port_free "$DEV_FRONTEND_PORT" "development frontend"

dev_db_running="$(docker compose -f compose.dev.yaml ps --status running --services 2>/dev/null | grep -cx db-dev || true)"
if [[ "$dev_db_running" == "0" ]]; then
  check_port_free "$DEV_DB_PORT" "isolated development PostgreSQL"
fi

# Launch background service detached from the controlling terminal so it survives shell exit.
exec_detached() {
  if command -v setsid >/dev/null 2>&1; then
    exec setsid "$@"
  elif command -v perl >/dev/null 2>&1; then
    exec perl -MPOSIX -e 'POSIX::setsid() or die "setsid failed: $!"; exec @ARGV or die "exec failed: $!"' -- "$@"
  else
    exec nohup "$@"
  fi
}

# Register cleanup trap before launching any development services.
trap on_interrupt INT TERM

echo "Starting isolated development PostgreSQL (database: ${DEV_DB_NAME}, port: 127.0.0.1:${DEV_DB_PORT})..."
if [[ "$dev_db_running" == "0" ]]; then
  started_db_dev=1
fi
docker compose -f compose.dev.yaml up -d --wait db-dev

# Reuse native Ollama if already running (e.g., shared with production); only track if we launch it.
if ! curl -fsS --max-time 3 http://localhost:11434/api/tags >/dev/null 2>&1; then
  echo 'Starting native Ollama...'
  (exec_detached ollama serve) > "$STATE/ollama.log" 2>&1 < /dev/null &
  started_ollama_pid=$!
  echo "$started_ollama_pid" > "$STATE/ollama.pid"
  for _ in {1..30}; do
    if curl -fsS --max-time 2 http://localhost:11434/api/tags >/dev/null 2>&1; then break; fi
    sleep 1
  done
fi
if ! curl -fsS --max-time 3 http://localhost:11434/api/tags >/dev/null; then
  echo "Ollama didn't start. Recent log output ($STATE/ollama.log):" >&2
  tail -n 25 "$STATE/ollama.log" >&2 || true
  trap - INT TERM
  cleanup_startup "ollama startup failed"
  exit 1
fi
if ! ollama show "$OLLAMA_MODEL" >/dev/null 2>&1; then
  echo "Downloading Ollama model: $OLLAMA_MODEL"
  ollama pull "$OLLAMA_MODEL"
fi

# Match the project's Java 17 target, even if Maven defaults to a newer JDK.
if [[ -x /usr/libexec/java_home ]]; then
  JAVA17="$(/usr/libexec/java_home -v 17 2>/dev/null || true)"
  if [[ -n "$JAVA17" ]]; then export JAVA_HOME="$JAVA17"; export PATH="$JAVA_HOME/bin:$PATH"; fi
fi

echo "Starting Spring Boot development backend on port ${DEV_BACKEND_PORT}..."
(cd "$ROOT/backend" && exec_detached mvn -f "$ROOT/backend/pom.xml" -nsu spring-boot:run -Dspring-boot.run.profiles=dev) > "$STATE/backend.log" 2>&1 < /dev/null &
backend_pid=$!
started_backend_pid="$backend_pid"
echo "$backend_pid" > "$STATE/backend.pid"

if [[ ! -x "$ROOT/frontend/node_modules/.bin/vite" ]]; then
  echo 'Installing frontend dependencies...'
  (cd "$ROOT/frontend" && npm install)
fi
if [[ ! -x "$ROOT/frontend/node_modules/.bin/vite" ]]; then
  echo "Vite binary not found at $ROOT/frontend/node_modules/.bin/vite after npm install." >&2
  trap - INT TERM
  cleanup_startup "vite binary missing"
  exit 1
fi

echo "Starting React/Vite development frontend on port ${DEV_FRONTEND_PORT}..."
(cd "$ROOT/frontend" && exec_detached "$ROOT/frontend/node_modules/.bin/vite" --host 0.0.0.0 --port "$DEV_FRONTEND_PORT" --strictPort) > "$STATE/frontend.log" 2>&1 < /dev/null &
frontend_pid=$!
started_frontend_pid="$frontend_pid"
echo "$frontend_pid" > "$STATE/frontend.pid"

echo "Waiting for development backend (:${DEV_BACKEND_PORT}) and frontend (:${DEV_FRONTEND_PORT}) to be ready (timeout: ${DEV_START_TIMEOUT}s)..."
start_seconds=$SECONDS
deadline=$((start_seconds + DEV_START_TIMEOUT))
last_report=$start_seconds
backend_ready=0
frontend_ready=0

while (( SECONDS < deadline )); do
  if ! kill -0 "$backend_pid" 2>/dev/null; then
    echo "Development backend exited unexpectedly. Recent log output ($STATE/backend.log):" >&2
    tail -n 25 "$STATE/backend.log" >&2 || true
    trap - INT TERM
    cleanup_startup "backend exited unexpectedly"
    exit 1
  fi
  if ! kill -0 "$frontend_pid" 2>/dev/null; then
    echo "Development frontend exited unexpectedly. Recent log output ($STATE/frontend.log):" >&2
    tail -n 25 "$STATE/frontend.log" >&2 || true
    trap - INT TERM
    cleanup_startup "frontend exited unexpectedly"
    exit 1
  fi

  if [[ "$backend_ready" == "0" ]]; then
    health_body="$(curl -fsS --max-time 2 "http://127.0.0.1:${DEV_BACKEND_PORT}/actuator/health" 2>/dev/null || true)"
    if [[ "$health_body" == *'"status":"UP"'* ]]; then
      backend_ready=1
    fi
  fi

  if [[ "$frontend_ready" == "0" ]]; then
    if curl -fsS --max-time 2 "http://127.0.0.1:${DEV_FRONTEND_PORT}" >/dev/null 2>&1; then
      frontend_ready=1
    fi
  fi

  if [[ "$backend_ready" == "1" && "$frontend_ready" == "1" ]]; then
    break
  fi

  if (( SECONDS - last_report >= 5 )); then
    elapsed=$((SECONDS - start_seconds))
    backend_status="starting"
    frontend_status="starting"
    [[ "$backend_ready" == "1" ]] && backend_status="ready"
    [[ "$frontend_ready" == "1" ]] && frontend_status="ready"
    printf '  [%ds/%ds] backend (:%s): %s | frontend (:%s): %s\n' \
      "$elapsed" "$DEV_START_TIMEOUT" "$DEV_BACKEND_PORT" "$backend_status" "$DEV_FRONTEND_PORT" "$frontend_status"
    last_report=$SECONDS
  fi
  sleep 0.5
done

if [[ "$backend_ready" != "1" || "$frontend_ready" != "1" ]]; then
  echo "Timed out after ${DEV_START_TIMEOUT}s waiting for development services." >&2
  if [[ "$backend_ready" != "1" ]]; then
    echo "Development backend did not become healthy on http://127.0.0.1:${DEV_BACKEND_PORT}/actuator/health." >&2
    echo "--- Recent backend log ($STATE/backend.log) ---" >&2
    tail -n 25 "$STATE/backend.log" >&2 || true
  fi
  if [[ "$frontend_ready" != "1" ]]; then
    echo "Development frontend did not become reachable on http://127.0.0.1:${DEV_FRONTEND_PORT}." >&2
    echo "--- Recent frontend log ($STATE/frontend.log) ---" >&2
    tail -n 25 "$STATE/frontend.log" >&2 || true
  fi
  trap - INT TERM
  cleanup_startup "readiness timeout"
  exit 1
fi

# Startup succeeded; clear interrupt trap so detached services remain running after exit.
trap - INT TERM

elapsed=$((SECONDS - start_seconds))
printf 'Development services ready in %ds!\n\n' "$elapsed"
printf 'URLs:\n'
printf '  React (Vite):          http://localhost:%s\n' "$DEV_FRONTEND_PORT"
printf '  Spring Boot (dev):     http://localhost:%s\n' "$DEV_BACKEND_PORT"
printf '  PostgreSQL (dev DB):   127.0.0.1:%s/%s (isolated container)\n' "$DEV_DB_PORT" "$DEV_DB_NAME"
printf '  Ollama (native):       http://localhost:11434\n'
printf 'Logs: .dev-run/backend.log and .dev-run/frontend.log\n'
printf 'Stop development only with: ./scripts/dev-stop.sh\n'
