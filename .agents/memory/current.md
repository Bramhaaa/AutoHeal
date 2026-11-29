# Current Working Memory

- **Current Phase:** 15-Bug Eval Benchmarked + Azure VM Provisioned → Resume Production Deployment (`git pull` + `docker compose up` + Caddy HTTPS + Vercel)
- **Current Branch:** `main` (synced with `origin/main`)
- **Completed Work:**
  - **Weeks 1–5 (Slices 1–22):** Full backend (`130/130` tests, Spotless `166/166`, Error Prone `0` warnings, ArchUnit `4/4`, JaCoCo ≥80%), Next.js 15 Live Playground + Benchmarks UI (`2/2` Playwright E2E, `tsc --noEmit`, ESLint `0` warnings), hardened Docker sandbox, GitHub webhook, `pgvector` RAG, Draft PR wiring, Benchmarks API, Daily Demo Hygiene, Evaluation Harness CLI, portfolio `README.md`, and `./autoheal` dev launcher.
  - **15-Bug Eval Corpus & Real Benchmark Report (`f7a6518`, `PRD §7`):**
    - Built 15 deterministic Java 21 / Spring Boot eval bugs across 7 categories (`NPE`, `BOUNDARY`, `CONCURRENCY`, `JPA_SQL`, `SERIALIZATION`, `VALIDATION`, `LOGIC`) in `demo-service/src/**/eval/` + `demo-service/eval-patches/*.patch` (25/25 baseline tests green; 15/15 `eval/*` branches verified failing and pushed to `Bramhaaa/autoheal-demo-service`).
    - Ran `autoheal-eval` on `gemini-2.5-flash` (`Full` pipeline): **76.9% Fix Rate @1** (`10/13`), **84.6% Fix Rate @3** (`11/13`, Attempt-2 self-correction on `eval-concurrency-08`), **27.8s median / 47.6s p90**, **`$0.0020` mean cost**, honest failures `TEST_FAILURE` (1) & `COMPILE_ERROR` (1) before hitting the 20 req/day Google AI Studio Free-Tier cap.
    - Committed real reports (`eval-results/benchmark-report.md` & `.json`) and README benchmark table.
  - **Azure VM Provisioning & Dockerfile Fix (`cef284c`):**
    - Created **Azure for Students** Ubuntu 24.04 VM (`autoheal-vm`, user `azureuser`, SSH key `~/Downloads/autoheal-vm-key.pem`).
    - Pointed free DuckDNS domain **`autoheal-bramha.duckdns.org`** to the VM's Public IP.
    - On VM: installed Docker + Caddy, created `/var/autoheal/runs` (UID `1000:1000`), cloned `Bramhaaa/AutoHeal`, built `autoheal-maven-runner:java21`, copied `.env` via `scp`, detected `DOCKER_GID=988`, and set `HTTP_PORT=8088`.
    - Fixed `backend/Dockerfile` (`cef284c`) to `COPY .mvn ./.mvn` so Error Prone `--add-exports` flags are present during Docker build.
- **Exact Next Task (Resume Deployment):**
  1. *(If VM was stopped in Azure Portal, click **Start** first and update IP on `duckdns.org` if it changed.)*
  2. SSH in: `ssh -i ~/Downloads/autoheal-vm-key.pem azureuser@autoheal-bramha.duckdns.org`
  3. Pull fix & launch stack:
     `cd ~/AutoHeal && git pull && sudo docker compose -f docker-compose.prod.yml up -d --build`
  4. Configure & reload Caddy (`/etc/caddy/Caddyfile` reverse-proxying `autoheal-bramha.duckdns.org` → `127.0.0.1:8088` with `flush_interval -1`) and verify `curl -fsS https://autoheal-bramha.duckdns.org/actuator/health`.
  5. Deploy `frontend/` on **Vercel** (`NEXT_PUBLIC_API_BASE_URL=https://autoheal-bramha.duckdns.org`), then update `FRONTEND_ORIGIN` in VM's `.env` and restart `backend` container.
  6. *(Optional, with Tier-1 Gemini key)* Re-run `autoheal-eval` to complete ablations 2–4 (`No RAG`, `Single-Shot`, `Raw Logs`).
- **Known Minor Gaps (non-blocking):**
  - `DockerSandboxRunner.sweepExpiredContainers(Duration)` has unit coverage on `SandboxSweeperService` (mocked runner) but no dedicated Docker integration test yet.
  - Private-repo cloning via `JGitWorkspaceManager` assumes public HTTPS URLs.
- **Blockers:** None.
