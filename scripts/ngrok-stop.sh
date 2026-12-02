#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
STATE="$ROOT/.dev-run"
PID_FILE="$STATE/ngrok.pid"

if [[ ! -f "$PID_FILE" ]]; then
  echo "No tracked ngrok tunnel is running (.dev-run/ngrok.pid not found)."
  exit 0
fi

pid="$(tr -d '[:space:]' < "$PID_FILE" || true)"

if [[ ! "$pid" =~ ^[0-9]+$ ]]; then
  echo "Removing invalid ngrok PID file."
  rm -f "$PID_FILE"
  exit 0
fi

if ! kill -0 "$pid" 2>/dev/null; then
  echo "Removing stale ngrok PID file (PID $pid is not running)."
  rm -f "$PID_FILE"
  exit 0
fi

# Strictly verify the PID belongs to ngrok before sending any signal
comm="$(ps -p "$pid" -o comm= 2>/dev/null || true)"
if [[ "$comm" != *ngrok* ]]; then
  echo "PID $pid belongs to '$comm' (not ngrok). Refusing to terminate it and removing stale PID file."
  rm -f "$PID_FILE"
  exit 0
fi

echo "Stopping ngrok tunnel (PID $pid)..."
kill -TERM "$pid" 2>/dev/null || true

for _ in $(seq 1 10); do
  if ! kill -0 "$pid" 2>/dev/null; then
    break
  fi
  sleep 0.5
done

if kill -0 "$pid" 2>/dev/null; then
  comm_after="$(ps -p "$pid" -o comm= 2>/dev/null || true)"
  if [[ "$comm_after" == *ngrok* ]]; then
    echo "ngrok did not exit after SIGTERM; sending SIGKILL..."
    kill -KILL "$pid" 2>/dev/null || true
  fi
fi

rm -f "$PID_FILE"
echo "Public ngrok tunnel stopped. Local Student AI app, PostgreSQL, and Ollama were not affected."
