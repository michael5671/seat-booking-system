import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

class SeatHoldBenchmark {
    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*\"([a-fA-F0-9-]{36})\"");
    private static final Pattern STATUS = Pattern.compile("\"status\"\\s*:\\s*\"([A-Z_]+)\"");
    private static final int PRICE = 10000;
    private static final int DEFAULT_POLL_MS = 200;

    enum Outcome { ACCEPTED, HELD, REJECTED, TIMEOUT, ERROR }

    record Result(Outcome outcome, long sent, long finished) {}

    record SentRequest(UUID bookingId, long epochMillis) {}

    public static void main(String[] args) throws Exception {
        if (args.length < 7 || args.length > 12) {
            System.err.println("Usage: java SeatHoldBenchmark.java <local-booking-url> <postgres-container> "
                    + "<inventory-db-user> <inventory-test-db> <requests-per-second> <seconds> <seat-count> [deadline-seconds] [poll-interval-ms] [request-timing-csv] [max-poll-interval-ms] [write-only]");
            System.exit(2);
        }

        URI base = URI.create(args[0]);
        if (!"http".equals(base.getScheme()) || !Arrays.asList("localhost", "127.0.0.1").contains(base.getHost())
                || base.getUserInfo() != null || base.getQuery() != null || base.getFragment() != null) {
            throw new IllegalArgumentException("Use a local HTTP Booking URL");
        }
        URI bookings = base.resolve("/bookings");
        int rate = Integer.parseInt(args[4]);
        int seconds = Integer.parseInt(args[5]);
        int seats = Integer.parseInt(args[6]);
        int deadlineSeconds = args.length >= 8 ? Integer.parseInt(args[7]) : 10;
        if (deadlineSeconds <= 0) {
            throw new IllegalArgumentException("Deadline must be positive");
        }
        int pollMillis = args.length >= 9 ? Integer.parseInt(args[8]) : DEFAULT_POLL_MS;
        if (pollMillis <= 0) {
            throw new IllegalArgumentException("Polling interval must be positive");
        }
        int maxPollMillis = args.length >= 11 ? Integer.parseInt(args[10]) : 0;
        if (maxPollMillis != 0 && maxPollMillis < pollMillis) {
            throw new IllegalArgumentException("Maximum polling interval must be at least the initial interval");
        }
        boolean writeOnly = args.length >= 12 && Boolean.parseBoolean(args[11]);
        Duration timeout = Duration.ofSeconds(deadlineSeconds);
        int requests = Math.multiplyExact(rate, seconds);
        if (rate <= 0 || seconds <= 0 || seats <= 0) {
            throw new IllegalArgumentException("Rate, duration, and seat count must be positive");
        }

        var sentRequests = new SentRequest[requests];
        UUID event = UUID.randomUUID();
        UUID performance = UUID.randomUUID();
        UUID customer = UUID.randomUUID();
        System.out.printf("Seeding %d seats for performance %s in %s/%s%n", seats, performance, args[1], args[3]);
        seed(args[1], args[2], args[3], event, performance, seats);

        try (var client = HttpClient.newBuilder().connectTimeout(timeout).build();
             var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var pending = new ArrayList<Future<Result>>(requests);
            long start = System.nanoTime();
            long window = TimeUnit.SECONDS.toNanos(seconds);
            for (int i = 0; i < requests; i++) {
                int requestIndex = i;
                int seat = i % seats + 1;
                long remaining = start + TimeUnit.SECONDS.toNanos(i) / rate - System.nanoTime();
                if (remaining > 0) {
                    TimeUnit.NANOSECONDS.sleep(remaining);
                }
                pending.add(workers.submit(() -> book(client, bookings, performance, customer, seat, timeout,
                        pollMillis, maxPollMillis, writeOnly, requestIndex, sentRequests)));
            }

            var results = new ArrayList<Result>(requests);
            for (var request : pending) {
                results.add(request.get());
            }
            if (args.length >= 10) {
                var lines = new ArrayList<String>(requests + 1);
                lines.add("booking_id,sent_epoch_ms");
                for (var request : sentRequests) {
                    lines.add(request.bookingId() + "," + request.epochMillis());
                }
                Files.write(Path.of(args[9]), lines);
            }
            report(results, start, window, rate, seconds, timeout, pollMillis, maxPollMillis, writeOnly);
        }
    }

    private static void seed(String container, String user, String database, UUID event, UUID performance, int seats)
            throws IOException, InterruptedException {
        String sql = """
                BEGIN;
                INSERT INTO ticket_event (id, title) VALUES ('%s', 'Seat Hold Benchmark');
                INSERT INTO performance (id, event_id, starts_at, currency)
                    VALUES ('%s', '%s', CURRENT_TIMESTAMP + interval '7 days', 'USD');
                INSERT INTO performance_seat (performance_id, code, price_minor)
                    SELECT '%s', 'A' || n, %d FROM generate_series(1, %d) AS seats(n);
                COMMIT;
                """.formatted(event, performance, event, performance, PRICE, seats);
        Process psql = new ProcessBuilder("docker", "exec", "-i", container, "psql", "-X", "-w",
                "-U", user, "-d", database, "-v", "ON_ERROR_STOP=1").redirectErrorStream(true).start();
        try (var input = psql.getOutputStream()) {
            input.write(sql.getBytes(StandardCharsets.UTF_8));
        }
        String output = new String(psql.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (psql.waitFor() != 0) {
            throw new IOException("Inventory seed failed:\n" + output);
        }
    }

    private static Result book(HttpClient client, URI bookings, UUID performance, UUID customer, int seat,
                               Duration timeout, int pollMillis, int maxPollMillis, boolean writeOnly,
                               int requestIndex, SentRequest[] sentRequests)
            throws InterruptedException {
        String payload = """
                {"customerId":"%s","performanceId":"%s","seats":["A%d"],"amountMinor":%d,"currency":"USD"}
                """.formatted(customer, performance, seat, PRICE);
        UUID bookingId = UUID.randomUUID();
        HttpRequest post = HttpRequest.newBuilder(bookings).timeout(timeout)
                .header("Content-Type", "application/json")
                .header("Idempotency-Key", bookingId.toString())
                .POST(HttpRequest.BodyPublishers.ofString(payload)).build();

        sentRequests[requestIndex] = new SentRequest(bookingId, System.currentTimeMillis());
        long sent = System.nanoTime();
        long deadline = sent + timeout.toNanos();
        try {
            var created = client.send(post, HttpResponse.BodyHandlers.ofString());
            var id = ID.matcher(created.body());
            if (created.statusCode() != 202 || !id.find()) {
                return new Result(Outcome.ERROR, sent, System.nanoTime());
            }
            if (writeOnly) {
                return new Result(Outcome.ACCEPTED, sent, System.nanoTime());
            }

            URI statusUri = URI.create(bookings + "/" + id.group(1) + "?customerId=" + customer);
            int nextPollMillis = pollMillis;
            while (true) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    break;
                }
                var get = HttpRequest.newBuilder(statusUri).timeout(Duration.ofNanos(remaining)).GET().build();
                var response = client.send(get, HttpResponse.BodyHandlers.ofString());
                long observed = System.nanoTime();
                if (observed >= deadline) {
                    break;
                }
                var status = STATUS.matcher(response.body());
                if (response.statusCode() != 200 || !status.find()) {
                    return new Result(Outcome.ERROR, sent, observed);
                }
                switch (status.group(1)) {
                    case "PENDING_PAYMENT" -> { return new Result(Outcome.HELD, sent, observed); }
                    case "PENDING_HOLD" -> { }
                    case "HOLD_REJECTED", "HOLD_EXPIRED" -> { return new Result(Outcome.REJECTED, sent, observed); }
                    default -> { return new Result(Outcome.ERROR, sent, observed); }
                }
                long sleep = Math.min(TimeUnit.MILLISECONDS.toNanos(nextPollMillis), deadline - System.nanoTime());
                if (sleep > 0) {
                    TimeUnit.NANOSECONDS.sleep(sleep);
                }
                if (maxPollMillis > 0) {
                    nextPollMillis = (int) Math.min(maxPollMillis, (long) nextPollMillis * 2);
                }
            }
        } catch (java.net.http.HttpTimeoutException failure) {
            return new Result(Outcome.TIMEOUT, sent, System.nanoTime());
        } catch (IOException error) {
            return new Result(Outcome.ERROR, sent, System.nanoTime());
        }
        return new Result(Outcome.TIMEOUT, sent, System.nanoTime());
    }

    private static void report(java.util.List<Result> results, long start, long window, int rate, int seconds,
                               Duration timeout, int pollMillis, int maxPollMillis, boolean writeOnly) {
        long sentInWindow = results.stream().filter(result -> result.sent() - start < window).count();
        long heldInWindow = results.stream().filter(result -> result.outcome() == Outcome.HELD
                && result.finished() - start < window).count();
        long[] latencies = results.stream().filter(result -> result.outcome() == Outcome.HELD)
                .mapToLong(result -> result.finished() - result.sent()).sorted().toArray();
        System.out.printf(Locale.ROOT, "Target: %d POST/s for %ds | Sent: %d/%d in window | Poll: %dms | Timeout: %ds%n",
                rate, seconds, sentInWindow, results.size(), pollMillis, timeout.toSeconds());
        if (writeOnly) {
            System.out.printf("Accepted HTTP 202: %d/%d; final seat outcomes are verified from PostgreSQL%n",
                    results.stream().filter(result -> result.outcome() == Outcome.ACCEPTED).count(), results.size());
            for (Outcome outcome : new Outcome[]{Outcome.TIMEOUT, Outcome.ERROR}) {
                System.out.printf("%s: %d%n", outcome,
                        results.stream().filter(result -> result.outcome() == outcome).count());
            }
            return;
        }
        if (maxPollMillis > 0) {
            System.out.printf("Polling doubles after each pending result, up to %dms%n", maxPollMillis);
        }
        System.out.printf(Locale.ROOT, "Successful holds/s: %.2f (%d in window, %d after window)%n",
                (double) heldInWindow / seconds, heldInWindow, latencies.length - heldInWindow);
        System.out.printf(Locale.ROOT, "Held within %ds: %d/%d (%.2f%%)%n",
                timeout.toSeconds(), latencies.length, results.size(), 100.0 * latencies.length / results.size());
        if (latencies.length == 0) {
            System.out.println("Max observed hold latency: unavailable (no successful holds)");
            System.out.println("p95 hold latency: unavailable (no successful holds)");
        } else {
            int index = (int) Math.ceil(latencies.length * 0.95) - 1;
            System.out.printf(Locale.ROOT, "p95 hold latency: %.2fms (%d successful holds)%n",
                    latencies[index] / 1_000_000.0, latencies.length);
            System.out.printf(Locale.ROOT, "Max observed hold latency: %.2fms%n",
                    latencies[latencies.length - 1] / 1_000_000.0);
        }
        for (Outcome outcome : new Outcome[]{Outcome.REJECTED, Outcome.TIMEOUT, Outcome.ERROR}) {
            System.out.printf("%s: %d%n", outcome, results.stream().filter(result -> result.outcome() == outcome).count());
        }
    }
}
