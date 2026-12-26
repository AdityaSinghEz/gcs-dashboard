# GCS Dashboard

[![Build](https://github.com/AdityaSinghEz/gcs-dashboard/actions/workflows/build.yml/badge.svg)](https://github.com/AdityaSinghEz/gcs-dashboard/actions/workflows/build.yml)
![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-21-1F6FEB)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A JavaFX ground control station for the **Aero Engine DT** project, a digital twin of a 4-cylinder aero engine. It loads recorded test runs from a telemetry server and plots them as live-style charts.

![RPM, pressure, temperature and per-cylinder charts](docs/dashboard-engine.png)
![Lambda, battery and average temperature charts](docs/dashboard-lambda.png)

*Screenshots use simulated data. To try it without the real server, run `node tools/mock-server.js`, then start the app.*

## What it shows

Pick a run from the dropdown and the dashboard draws 10 charts:

| Group | Charts |
|---|---|
| Engine | RPM, manifold pressure (MAP) |
| Oil and electrical | Oil pressure, oil temperature, bus voltage |
| Per cylinder (1 to 4) | EGT, CHT, lambda |
| Overall | Average EGT, average CHT |

Connection problems, missing channels and malformed responses are reported on screen instead of failing silently.

## Run it

You need JDK 21 or newer and Maven, plus a running telemetry server.

```bash
git clone https://github.com/AdityaSinghEz/gcs-dashboard.git
cd gcs-dashboard
mvn javafx:run
```

The server address defaults to `http://localhost:8000`. To point it elsewhere:

```bash
# macOS / Linux
GCS_API_URL=http://192.168.1.20:8000 mvn javafx:run

# Windows PowerShell
$env:GCS_API_URL = "http://192.168.1.20:8000"; mvn javafx:run
```

## Server API it expects

| Endpoint | Returns |
|---|---|
| `GET /runs/` | JSON array of runs: `run_id`, `session_name`, `row_count`, `t_start`, `t_end` |
| `GET /runs/{runId}/telemetry` | Channel arrays plus `metadata.time_range_served` (`start`, `step`). Query: `start`, `end`, `target_buckets`, `channels` |

The dashboard asks for about 100 buckets per request, so the server downsamples long runs.

## Project layout

```
src/main/java/com/aerodt/gcs/
├── GcsApplication.java                  # window, chart grid, run selector
├── AppConfig.java                       # server address from GCS_API_URL
├── RunsClient.java                      # GET /runs/
├── TelemetryClient.java                 # GET /runs/{id}/telemetry
├── RunInfo.java, TelemetryResult.java   # data records
├── TelemetryChartPanel.java             # one-channel chart
└── MultiSeriesTelemetryChartPanel.java  # four-cylinder chart
```

## License

MIT
