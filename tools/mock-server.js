// Serves made-up telemetry so the dashboard can run without the real Aero Engine DT server.
// Usage: node mock-server.js   (listens on http://localhost:8000)
const http = require('http');

const runs = [
  { run_id: 'sample-1', session_name: 'Sample: ground run (simulated)', row_count: 600, t_start: 0, t_end: 600 },
  { run_id: 'sample-2', session_name: 'Sample: short climb (simulated)', row_count: 300, t_start: 0, t_end: 300 },
];

// Idle, ramp up, hold, ramp down. Returns 0..1.
function throttle(x) {
  if (x < 0.15) return 0.05;
  if (x < 0.35) return 0.05 + ((x - 0.15) / 0.2) * 0.95;
  if (x < 0.75) return 1;
  if (x < 0.9) return 1 - ((x - 0.75) / 0.15) * 0.9;
  return 0.1;
}

function channelValues(name, times, duration) {
  const cyl = Number((name.match(/_([1-4])$/) || [])[1] || 0);
  const base = name.replace(/_[1-4]$/, '');
  let warm = 0; // temperatures lag behind the throttle
  return times.map((t, i) => {
    const load = throttle(t / duration);
    warm += (load - warm) * 0.08;
    const wobble = Math.sin(i * 0.7 + cyl * 1.9) * 0.5 + Math.sin(i * 0.23 + cyl) * 0.5;
    const value = {
      rpm: 900 + 4700 * load + 40 * wobble,
      map_kpa: 35 + 62 * load + 1.5 * wobble,
      oil_press_kpa: 220 + 200 * load + 6 * wobble,
      oil_c: 55 + 45 * warm + wobble,
      bus_v: 13.8 - 0.25 * load + 0.05 * wobble,
      egt_c: 420 + 330 * warm + cyl * 9 + 7 * wobble,
      cht_c: 80 + 95 * warm + cyl * 4 + 2 * wobble,
      lambda: 1.02 - 0.16 * load + cyl * 0.006 + 0.012 * wobble,
    }[base];
    return value === undefined ? 0 : Math.round(value * 1000) / 1000;
  });
}

function send(res, status, body) {
  res.writeHead(status, { 'Content-Type': 'application/json' });
  res.end(JSON.stringify(body));
}

http
  .createServer((req, res) => {
    const url = new URL(req.url, 'http://localhost');
    if (url.pathname === '/runs/') return send(res, 200, runs);

    const match = url.pathname.match(/^\/runs\/([^/]+)\/telemetry$/);
    const run = match && runs.find((r) => r.run_id === match[1]);
    if (!run) return send(res, 404, { detail: 'Not found' });

    const count = Math.min(1000, Math.max(2, Number(url.searchParams.get('target_buckets')) || 100));
    const step = (run.t_end - run.t_start) / (count - 1);
    const times = Array.from({ length: count }, (_, i) => run.t_start + i * step);
    const channels = {};
    for (const name of (url.searchParams.get('channels') || 'rpm').split(',')) {
      channels[name] = channelValues(name, times, run.t_end);
    }
    send(res, 200, {
      metadata: { time_range_served: { start: run.t_start, step }, resolution: { point_count: count } },
      data: { channels },
    });
  })
  .listen(8000, '127.0.0.1', () => console.log('Mock telemetry server on http://localhost:8000 (Ctrl+C to stop)'));
