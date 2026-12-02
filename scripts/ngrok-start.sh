#!/usr/bin/env bash
set -euo pipefail

export PATH="/opt/homebrew/bin:/usr/local/bin:$PATH"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
STATE="$ROOT/.dev-run"
PID_FILE="$STATE/ngrok.pid"
LOG_FILE="$STATE/ngrok.log"
DOMAIN_FILE="$STATE/ngrok-domain"
DEFAULT_DOMAIN="denatured-stingily-rimless.ngrok-free.dev"
TARGET_URL="http://127.0.0.1:8080"

mkdir -p "$STATE"

for cmd in ngrok curl; do
  if ! command -v "$cmd" >/dev/null 2>&1; then
    echo "Missing required command: $cmd" >&2
    exit 1
  fi
done

# Resolve permanent static domain (env override -> .dev-run/ngrok-domain -> verified default)
DOMAIN="${NGROK_DOMAIN:-}"
if [[ -z "$DOMAIN" && -f "$DOMAIN_FILE" ]]; then
  DOMAIN="$(tr -d '[:space:]' < "$DOMAIN_FILE")"
fi
if [[ -z "$DOMAIN" ]]; then
  DOMAIN="$DEFAULT_DOMAIN"
fi
DOMAIN="${DOMAIN#https://}"
DOMAIN="${DOMAIN#http://}"
DOMAIN="${DOMAIN%/}"

if [[ -z "$DOMAIN" ]]; then
  echo "Static ngrok domain is empty. Refusing to launch a random URL." >&2
  exit 1
fi

is_ngrok_pid() {
  local pid="$1"
  [[ "$pid" =~ ^[0-9]+$ ]] || return 1
  kill -0 "$pid" 2>/dev/null || return 1
  local comm
  comm="$(ps -p "$pid" -o comm= 2>/dev/null || true)"
  [[ "$comm" == *ngrok* ]]
}

# 1. Handle duplicate starts and stale PID files safely
if [[ -f "$PID_FILE" ]]; then
  existing_pid="$(tr -d '[:space:]' < "$PID_FILE" || true)"
  if is_ngrok_pid "$existing_pid"; then
    active_url="$(curl -fsS --max-time 2 http://127.0.0.1:4040/api/tunnels 2>/dev/null \
      | sed -n 's/.*"public_url":"\([^"]*\)".*/\1/p' | head -n 1 || true)"
    printf 'ngrok tunnel is already running (PID %s).\n' "$existing_pid"
    printf 'Public URL: %s\n' "${active_url:-https://$DOMAIN}"
    printf 'Stop with:  ./scripts/ngrok-stop.sh\n'
    exit 0
  else
    echo "Removing stale ngrok PID file (.dev-run/ngrok.pid)."
    rm -f "$PID_FILE"
  fi
fi

# Prevent duplicate untracked ngrok agent on default inspector port
if curl -fsS --max-time 1 http://127.0.0.1:4040/api/tunnels >/dev/null 2>&1; then
  echo "Another ngrok agent is already active on port 4040. Stop it before starting a new tunnel." >&2
  exit 1
fi

# 2. Validate existing ngrok configuration without printing any token
if ! ngrok config check >/dev/null 2>&1; then
  echo "ngrok configuration check failed. Run 'ngrok config check' to inspect configuration errors." >&2
  exit 1
fi

# 3. Verify the production application (both API health AND bundled React UI) is running on 127.0.0.1:8080
health_body="$(curl -fsS --max-time 3 "$TARGET_URL/actuator/health" 2>/dev/null || true)"
if [[ "$health_body" != *'"status":"UP"'* ]]; then
  echo "Student AI is not healthy on $TARGET_URL/actuator/health." >&2
  echo "Start the production application first (docker compose up -d --build)." >&2
  exit 1
fi

root_html="$(curl -fsS --max-time 3 "$TARGET_URL/" 2>/dev/null || true)"
if ! printf '%s' "$root_html" | grep -qiE '<!doctype html|<html'; then
  echo "Port 8080 is up, but $TARGET_URL/ is not serving the bundled React UI." >&2
  echo "Development Spring Boot appears to be running on 8080 instead of the Docker production build." >&2
  echo "Switch to production first: ./scripts/dev-stop.sh && docker compose up -d --build" >&2
  exit 1
fi

# 4. Launch ngrok targeting ONLY 127.0.0.1:8080 on the verified permanent static domain
echo "Starting ngrok tunnel for $TARGET_URL -> https://$DOMAIN ..."
nohup ngrok http --url="$DOMAIN" "$TARGET_URL" --log=stdout > "$LOG_FILE" 2>&1 < /dev/null &
ngrok_pid=$!
echo "$ngrok_pid" > "$PID_FILE"

# 5. Wait for ngrok to report the live public URL (handle startup failure cleanly)
public_url=""
for _ in $(seq 1 30); do
  if ! is_ngrok_pid "$ngrok_pid"; then
    rm -f "$PID_FILE"
    echo "ngrok exited unexpectedly during startup. Recent log output (tokens filtered):" >&2
    grep -vi 'authtoken' "$LOG_FILE" 2>/dev/null | tail -n 10 >&2 || true
    exit 1
  fi

  tunnels_json="$(curl -fsS --max-time 1 http://127.0.0.1:4040/api/tunnels 2>/dev/null || true)"
  if [[ "$tunnels_json" == *"https://$DOMAIN"* ]]; then
    public_url="https://$DOMAIN"
    break
  fi
  sleep 0.5
done

if [[ -z "$public_url" ]]; then
  echo "Timed out waiting for ngrok tunnel to come online. Cleaning up..." >&2
  if is_ngrok_pid "$ngrok_pid"; then
    kill -TERM "$ngrok_pid" 2>/dev/null || true
    sleep 1
    if is_ngrok_pid "$ngrok_pid"; then
      kill -KILL "$ngrok_pid" 2>/dev/null || true
    fi
  fi
  rm -f "$PID_FILE"
  grep -vi 'authtoken' "$LOG_FILE" 2>/dev/null | tail -n 10 >&2 || true
  exit 1
fi

printf '\nPublic tunnel is live!\n'
printf '  Public URL:      %s\n' "$public_url"
printf '  Local Target:    %s (production app only)\n' "$TARGET_URL"
printf '  Local Inspector: http://127.0.0.1:4040\n'
printf '  Logs:            .dev-run/ngrok.log\n'
printf '  Stop tunnel:     ./scripts/ngrok-stop.sh\n'
