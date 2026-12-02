# Student AI Project

A role-reversal AI classroom simulator where students learn by teaching AI students.

Currently in **Phase 0 — Project Setup**.

## Tech Stack

- **Frontend:** React 19, Vite 6
- **Backend:** Java 17, Spring Boot 3.5.16, Spring AI 1.1.8, Lombok, Maven
- **Database:** PostgreSQL 17, Spring Data JPA, Flyway
- **AI:** Ollama with Llama 3.1 8B (running locally)
- **Containerization:** Docker and Docker Compose

## Prerequisites

Make sure the following are installed:

- Java 17 and Maven
- Node.js and npm
- Docker Desktop
- Ollama

Download the AI model:

```bash
ollama pull llama3.1:8b
```

## Local Development

### 1. Initial Setup (First Time Only)

Clone the repository and navigate to the project root.

Make the development scripts executable:

```bash
chmod +x scripts/dev-start.sh scripts/dev-stop.sh
```

**Note:** If executable permissions are already committed to Git, you can skip the `chmod` command.

### 2. Start the Application

Make sure Docker Desktop is running.

From the project root:

```bash
./scripts/dev-start.sh
```

This automatically starts:

- Isolated development PostgreSQL in Docker (`student-ai-project-dev`, database `student_ai_dev` on `127.0.0.1:5434`)
- Native Ollama and Llama locally (or reuses the running Ollama instance)
- Spring Boot development backend on port `8081` (`dev` profile)
- React frontend with Vite on port `5173` (proxying `/api` to `http://127.0.0.1:8081`)

Local development can run simultaneously alongside the Docker production app (`http://localhost:8080`) and the public ngrok tunnel without interrupting production or touching the production database.

### 3. Access the Application

| Service | URL |
|---|---|
| React Frontend (Dev) | http://localhost:5173 |
| Spring Boot Backend (Dev) | http://localhost:8081 |
| Backend Status (Dev) | http://localhost:8081/api/system/status |

### 4. Stop the Application

```bash
./scripts/dev-stop.sh
```

This stops only the development services (Vite, dev Spring Boot, and the isolated dev PostgreSQL container) without affecting production containers, ngrok, PostgreSQL volumes, or downloaded AI models.

## Running Student AI in Production

Production mode runs the bundled React frontend and Spring Boot backend together in Docker on port `8080`, paired with its own production PostgreSQL container in Docker and Ollama running natively on your Mac.

### 1. Prerequisites

- **Docker Desktop** running
- **Ollama** installed and running natively on your Mac with the required model downloaded (`ollama pull llama3.1:8b`)
- A local `.env` file in the project root (copied from `.env.example` with `DB_PASSWORD` set)

### 2. Start the Production Application

From the project root:

```bash
docker compose up -d --build
```

This builds the React frontend into the Spring Boot JAR and starts:

- `student-ai-project-db-1` (PostgreSQL 17, internal to Docker only — port `5432` is not exposed on the host)
- `student-ai-project-app-1` (Spring Boot + bundled React UI bound to `127.0.0.1:8080`)

### 3. Access Student AI Locally

Open the application in your browser at:

- **Application UI & API:** http://localhost:8080

### 4. Verify the Application Is Running

Check that both Docker containers are up and healthy:

```bash
docker compose ps
```

Verify the Spring Boot health endpoint returns `{"status":"UP"}`:

```bash
curl http://localhost:8080/actuator/health
```

Verify native Ollama is running and has `llama3.1:8b` available:

```bash
curl http://localhost:11434/api/tags
```

If you need to inspect startup logs:

```bash
docker compose logs --tail=50 app
```

## Public Access Using ngrok

You can share the running production application externally through an ngrok Free static development domain without exposing PostgreSQL (`5432`) or Ollama (`11434`).

### 1. Configure Your ngrok Domain

1. Sign in to the ngrok dashboard and claim a free static domain (for example, `<your-ngrok-domain>.ngrok-free.dev`).
2. Install `ngrok` locally, authenticate it with your personal token, and verify the configuration:

   ```bash
   ngrok config add-authtoken <YOUR_NGROK_AUTHTOKEN>
   ngrok config check
   ```

3. Make sure the Docker production application is already running and healthy on `http://127.0.0.1:8080`.

### 2. Start Public Access

```bash
ngrok http --url=<your-ngrok-domain>.ngrok-free.dev http://127.0.0.1:8080
```

Your production app will be reachable at `https://<your-ngrok-domain>.ngrok-free.dev`, and the local ngrok inspector will be available at `http://127.0.0.1:4040`.

### 3. Stop Public Access

Press `Ctrl+C` in the terminal running `ngrok`.

- Stopping ngrok terminates **only** the ngrok tunnel process — it does **not** stop Student AI, PostgreSQL, or Ollama. Local access at `http://localhost:8080` continues working uninterrupted.
- Restarting the tunnel later with the same `--url=<your-ngrok-domain>.ngrok-free.dev` flag brings back the **exact same URL** (`https://<your-ngrok-domain>.ngrok-free.dev`).

### Security & ngrok Free Limitations

- **Open link access:** Anyone who has the URL can access Student AI while the tunnel is running. Stop the tunnel (`Ctrl+C`) when you are not sharing it.
- **Browser warning screen:** On the ngrok Free plan, first-time visitors in a browser see a one-click ngrok **"Visit Site"** interstitial warning page once per browser session before loading the app.
- **Free-tier limits:** ngrok Free enforces monthly usage caps (including bandwidth, request volume, single active endpoint, and rate limits) suitable for testing and demos.

## Running Development and Production Simultaneously

Development and production use separate ports, separate Docker Compose projects, and separate PostgreSQL containers/volumes, so both can stay online at the same time:

| Component | Production | Development |
|---|---|---|
| Frontend | Bundled React in Docker (`http://localhost:8080` / ngrok) | Vite (`http://localhost:5173`) |
| Backend | Docker app (`127.0.0.1:8080`) | Spring Boot `dev` profile (`http://localhost:8081`) |
| Database | `student-ai-project-db-1` (`student_ai`, internal only, volume `student-ai-project_db_data`) | `student-ai-project-dev-db-dev-1` (`student_ai_dev`, `127.0.0.1:5434`, volume `student-ai-project-dev_db_dev_data`) |
| Ollama | Native macOS (`11434`) | Native macOS (`11434`) |

- Start or stop development independently with `./scripts/dev-start.sh` and `./scripts/dev-stop.sh` — production (`http://localhost:8080`) and any active ngrok tunnel (`https://<your-ngrok-domain>.ngrok-free.dev`) keep running uninterrupted.
- If you ever need to stop production containers safely (preserving the production PostgreSQL volume), run `docker compose stop`. Never run `docker compose down -v`.

## Project Structure

```text
student-ai-project/
├── frontend/              # React application
├── backend/               # Spring Boot application
├── scripts/
│   ├── dev-start.sh       # Start local development
│   └── dev-stop.sh        # Stop local development
├── compose.yaml
├── compose.dev.yaml
├── Dockerfile
└── .env.example
```

## Operational Notes

- **Ports by mode:** Development mode runs React/Vite on port `5173`, Spring Boot (`dev` profile) on port `8081`, and an isolated dev PostgreSQL instance on `127.0.0.1:5434`. Production mode bundles React into Spring Boot and serves both together on `127.0.0.1:8080` (production PostgreSQL stays internal to Docker).
- **Native Ollama:** Ollama runs natively on your Mac (`http://localhost:11434`) for GPU acceleration; the production Docker container connects to it at `http://host.docker.internal:11434`.
- **Availability for public access:** Docker Desktop, native Ollama, your Mac (awake and powered on), and an active internet connection must all remain available while sharing the public ngrok URL.
- **Database isolation & persistence:** Production uses Compose project `student-ai-project` (`student-ai-project_db_data`), while development uses Compose project `student-ai-project-dev` (`student-ai-project-dev_db_dev_data`). Development migrations and test records never touch the production database.
- **Credentials safety:** Never commit `.env`, ngrok authentication tokens, or local credentials to Git.
