#!/usr/bin/env bash
set -euo pipefail

export PATH="/opt/homebrew/bin:/usr/local/bin:$PATH"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
STATE="$ROOT/.dev-run"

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

# Fallback tree signal helper when a tracked process is not a detached PGID leader.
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

stop_tracked_process() {
  local name="$1" pid_file="$STATE/$1.pid" pid pgid is_pg_leader=0
  [[ -f "$pid_file" ]] || return 0

  pid="$(tr -d '[:space:]' < "$pid_file" || true)"
  if [[ ! "$pid" =~ ^[0-9]+$ ]]; then
    rm -f "$pid_file"
    return 0
  fi

  if ! kill -0 "$pid" 2>/dev/null; then
    rm -f "$pid_file"
    return 0
  fi

  if ! matches_process "$name" "$pid"; then
    echo "PID $pid does not match expected Student AI development $name process; leaving it untouched and removing stale PID file."
    rm -f "$pid_file"
    return 0
  fi

  pgid="$(ps -p "$pid" -o pgid= 2>/dev/null | tr -d '[:space:]' || true)"
  if [[ "$pgid" == "$pid" ]]; then
    is_pg_leader=1
  fi

  echo "Stopping development $name (PID $pid)..."

  # Send a single graceful SIGTERM. For Vite, signal the Vite leader first so it can cleanly
  # close its own esbuild child and watchers without racing against pre-killed children.
  if [[ "$name" == "frontend" ]]; then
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
    if [[ "$name" == "frontend" && "$is_pg_leader" == "1" && "$sent_group_term" == "0" ]] && ! kill -0 "$pid" 2>/dev/null; then
      kill -TERM -- -"$pid" 2>/dev/null || true
      sent_group_term=1
    fi
    sleep 0.5
  done

  # Escalate to SIGKILL only as a last resort if processes in the isolated group still remain.
  if group_has_processes "$pid" "$is_pg_leader"; then
    echo "Development $name (PID $pid) did not exit after SIGTERM grace period; sending SIGKILL..."
    if [[ "$is_pg_leader" == "1" ]]; then
      kill -KILL -- -"$pid" 2>/dev/null || true
    elif matches_process "$name" "$pid"; then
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

stop_tracked_process frontend
stop_tracked_process backend

# Only stop Ollama if dev-start.sh started it AND production is not currently running.
if [[ -f "$STATE/ollama.pid" ]]; then
  prod_app_running="$(docker compose -f compose.yaml ps --status running --services 2>/dev/null | grep -cx app || true)"
  if [[ "$prod_app_running" != "0" ]]; then
    echo 'Keeping native Ollama running because production Student AI is active.'
    rm -f "$STATE/ollama.pid"
  else
    stop_tracked_process ollama
  fi
fi

# Stop ONLY the isolated development PostgreSQL container (never touch production compose.yaml).
if [[ -f compose.dev.yaml ]] && docker info >/dev/null 2>&1; then
  dev_db_running="$(docker compose -f compose.dev.yaml ps --status running --services 2>/dev/null | grep -cx db-dev || true)"
  if [[ "$dev_db_running" != "0" ]]; then
    echo 'Stopping isolated development PostgreSQL container (dev database volume is kept)...'
    docker compose -f compose.dev.yaml stop db-dev
  fi
fi

printf '\nLocal development services stopped. Production services, ngrok, database volumes, and Ollama models were not affected.\n'
