# Pet Service System

Pet grooming appointment system with Vue 3 + Vite frontend, Spring Boot backend, MySQL, and Docker Compose.

## Functionality

The system supports:

- Guest, user, and admin roles
- Customer and pet profiles
- Grooming service catalog and pricing
- Appointment booking, confirmation, completion, cancellation, and no-show tracking
- Schedule conflict checks and appointment notes
- Admin dashboard charts with ECharts
- A browser-facing web application and an HTTP API behind one reverse-proxy entry point

The database schema is initialized by Flyway in the backend and demo data is seeded by the backend startup task.

## Prerequisites

- Docker Desktop with Docker Compose v2
- Ports `8080` and `3307` available, or overridden in `.env`

## Quick Start

1. Copy `.env.example` to `.env` and replace the example passwords.

2. Start the full stack:
   
   ```powershell
   docker compose up -d --build
   ```

3. Check the gateway:
   
   ```powershell
   curl http://localhost:8080/health
   ```

4. Open `http://localhost:8080/`.

The gateway forwards:

- `/` to the frontend container
- `/api/*` to the backend container
- `/health` to a gateway health response

## Database

MySQL is exposed on `${MYSQL_PORT}` (default `3307`) and uses the database and application credentials from `.env`.

To recreate the database from scratch, including the seeded services:

```powershell
docker compose down -v
docker compose up -d
```

Use `down -v` when you want to recreate the schema and demo data from scratch.

## Ports

| Component     | Container port | Host default | Purpose                 |
| ------------- | --------------:| ------------:| ----------------------- |
| Nginx gateway | 80             | 8080         | Public entry point      |
| Backend API   | 8080           | internal     | Spring Boot API         |
| Frontend web  | 80             | internal     | Vue app served by Nginx |
| MySQL         | 3306           | 3307         | Local database access   |

## Architecture

```text
Browser
   |
   v
Nginx gateway :8080
   |-- /health       -> gateway-local health response
   |-- /api/*        -> backend:8080
   `-- /*            -> frontend:80

backend:8080  -> MySQL :3306
```

Compose owns MySQL, the backend, the frontend, and the Nginx gateway.

## Configuration

All supported local settings are listed in `.env.example`:

- Public host ports: `HTTP_PORT`, `MYSQL_PORT`
- MySQL bootstrap values: `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`
- Application runtime: `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`
- AI assistant: `DEEPSEEK_API_KEY`, `DEEPSEEK_API_URL`, `DEEPSEEK_MODEL`

The AI assistant uses the streaming chat-completions API (`stream=true`). The browser
connects to `/api/ai/chat/stream` and renders each SSE message as it arrives.

The checked-in `.env.example` contains placeholders only. `.env` is ignored by Git.
