import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.RuntimeMXBean;
import java.util.concurrent.atomic.AtomicLong;

public class App {

    private static final AtomicLong requestCount = new AtomicLong(0);
    private static final long startTime = System.currentTimeMillis();

    public static void main(String[] args) throws IOException {
        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", new DashboardHandler());
        server.createContext("/api/status", new StatusHandler());
        server.createContext("/api/stress", new StressHandler());
        server.createContext("/health", new HealthHandler());

        server.setExecutor(null);
        server.start();
        System.out.println("Server started on port " + port);
    }

    static class DashboardHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            requestCount.incrementAndGet();
            String html = """
<!DOCTYPE html>
<html>
<head>
    <title>Java Demo App</title>
    <meta charset="UTF-8">
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif; background: #1a1a2e; color: #eee; padding: 2rem; }
        h1 { color: #00d4ff; margin-bottom: 1.5rem; }
        .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 1.5rem; margin-bottom: 2rem; }
        .card { background: #16213e; border-radius: 12px; padding: 1.5rem; border: 1px solid #0f3460; }
        .card h3 { color: #00d4ff; margin-bottom: 1rem; font-size: 0.9rem; text-transform: uppercase; letter-spacing: 1px; }
        .metric { font-size: 2rem; font-weight: bold; color: #fff; }
        .metric-label { font-size: 0.8rem; color: #888; margin-top: 0.3rem; }
        .bar { background: #0f3460; border-radius: 6px; height: 20px; margin-top: 0.5rem; overflow: hidden; }
        .bar-fill { background: linear-gradient(90deg, #00d4ff, #0051ff); height: 100%; border-radius: 6px; transition: width 0.5s; }
        .btn { background: #00d4ff; color: #1a1a2e; border: none; padding: 0.7rem 1.5rem; border-radius: 8px; cursor: pointer; font-weight: bold; margin-right: 0.5rem; margin-bottom: 0.5rem; }
        .btn:hover { background: #00b8d4; }
        .btn-red { background: #ff4757; color: white; }
        .btn-red:hover { background: #ff6b81; }
        .log { background: #0d1b2a; border-radius: 8px; padding: 1rem; font-family: monospace; font-size: 0.85rem; max-height: 200px; overflow-y: auto; margin-top: 1rem; }
        .log-entry { padding: 0.2rem 0; border-bottom: 1px solid #1a2a3a; }
        .status-ok { color: #2ed573; }
        .status-warn { color: #ffa502; }
    </style>
</head>
<body>
    <h1>&#9752; Java Container Demo Dashboard</h1>
    <div class="grid">
        <div class="card">
            <h3>Application Status</h3>
            <div class="metric status-ok" id="status">RUNNING</div>
            <div class="metric-label">Container Health</div>
        </div>
        <div class="card">
            <h3>Request Count</h3>
            <div class="metric" id="requests">-</div>
            <div class="metric-label">Total HTTP requests served</div>
        </div>
        <div class="card">
            <h3>Uptime</h3>
            <div class="metric" id="uptime">-</div>
            <div class="metric-label">Since container start</div>
        </div>
        <div class="card">
            <h3>Memory Usage</h3>
            <div class="metric" id="memory">-</div>
            <div class="bar"><div class="bar-fill" id="membar" style="width:0%"></div></div>
            <div class="metric-label" id="mem-detail"></div>
        </div>
        <div class="card">
            <h3>JVM Info</h3>
            <div id="jvm-info" style="font-size:0.9rem; line-height:1.8;"></div>
        </div>
        <div class="card">
            <h3>Actions</h3>
            <button class="btn" onclick="stress(1)">Generate Load (1 cycle)</button>
            <button class="btn" onclick="stress(5)">Generate Load (5 cycles)</button>
            <button class="btn btn-red" onclick="stress(20)">Stress Test (20 cycles)</button>
            <div class="log" id="log"></div>
        </div>
    </div>
    <script>
        async function fetchStatus() {
            try {
                const res = await fetch('/api/status');
                const data = await res.json();
                document.getElementById('requests').textContent = data.requestCount.toLocaleString();
                document.getElementById('uptime').textContent = data.uptime;
                document.getElementById('memory').textContent = data.heapUsedMB + ' MB';
                const pct = Math.round((data.heapUsedMB / data.heapMaxMB) * 100);
                document.getElementById('membar').style.width = pct + '%';
                document.getElementById('mem-detail').textContent = data.heapUsedMB + ' / ' + data.heapMaxMB + ' MB (' + pct + '%)';
                document.getElementById('jvm-info').innerHTML =
                    'Java: ' + data.javaVersion + '<br>' +
                    'Threads: ' + data.threadCount + '<br>' +
                    'Processors: ' + data.processors + '<br>' +
                    'PID: ' + data.pid;
            } catch(e) { console.error(e); }
        }
        async function stress(cycles) {
            const log = document.getElementById('log');
            log.innerHTML = '<div class="log-entry">Starting stress test (' + cycles + ' cycles)...</div>' + log.innerHTML;
            const res = await fetch('/api/stress?cycles=' + cycles);
            const data = await res.json();
            log.innerHTML = '<div class="log-entry">' + data.message + ' | Time: ' + data.durationMs + 'ms</div>' + log.innerHTML;
            fetchStatus();
        }
        fetchStatus();
        setInterval(fetchStatus, 2000);
    </script>
</body>
</html>
            """;
            byte[] bytes = html.getBytes();
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(bytes);
            os.close();
        }
    }

    static class StatusHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            requestCount.incrementAndGet();
            MemoryMXBean memBean = ManagementFactory.getMemoryMXBean();
            RuntimeMXBean rtBean = ManagementFactory.getRuntimeMXBean();

            long heapUsed = memBean.getHeapMemoryUsage().getUsed() / (1024 * 1024);
            long heapMax = memBean.getHeapMemoryUsage().getMax() / (1024 * 1024);
            long uptimeMs = System.currentTimeMillis() - startTime;
            long seconds = uptimeMs / 1000;
            String uptime = String.format("%dh %dm %ds", seconds / 3600, (seconds % 3600) / 60, seconds % 60);
            int threads = ManagementFactory.getThreadMXBean().getThreadCount();
            long pid = ProcessHandle.current().pid();

            String json = String.format(
                "{\"requestCount\":%d,\"uptime\":\"%s\",\"heapUsedMB\":%d,\"heapMaxMB\":%d,\"javaVersion\":\"%s\",\"threadCount\":%d,\"processors\":%d,\"pid\":%d}",
                requestCount.get(), uptime, heapUsed, heapMax,
                System.getProperty("java.version"), threads,
                Runtime.getRuntime().availableProcessors(), pid
            );

            byte[] bytes = json.getBytes();
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(bytes);
            os.close();
        }
    }

    static class StressHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            requestCount.incrementAndGet();
            String query = exchange.getRequestURI().getQuery();
            int cycles = 1;
            if (query != null && query.startsWith("cycles=")) {
                cycles = Integer.parseInt(query.substring(7));
            }

            long start = System.nanoTime();
            // CPU + memory stress
            double result = 0;
            for (int c = 0; c < cycles; c++) {
                byte[] waste = new byte[1024 * 1024]; // 1MB allocation
                for (int i = 0; i < 1_000_000; i++) {
                    result += Math.sqrt(i) * Math.sin(i);
                }
            }
            long durationMs = (System.nanoTime() - start) / 1_000_000;

            String json = String.format(
                "{\"message\":\"Completed %d stress cycles\",\"durationMs\":%d,\"result\":%.2f}",
                cycles, durationMs, result
            );

            byte[] bytes = json.getBytes();
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(bytes);
            os.close();
        }
    }

    static class HealthHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            requestCount.incrementAndGet();
            byte[] bytes = "{\"status\":\"UP\"}".getBytes();
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(bytes);
            os.close();
        }
    }
}
