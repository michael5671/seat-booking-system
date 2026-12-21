[CmdletBinding()]
param(
    [ValidateRange(1, 1000)][int]$Rate = 20,
    [ValidateRange(1, 20000)][int]$Seconds = 60,
    [ValidateRange(1, 1000000)][int]$Seats = 2000,
    [string]$JdkHome = 'C:\Program Files\Java\jdk-27.0.1.0.3',
    [ValidateRange(1, 3600)][int]$DeadlineSeconds = 15,
    [ValidateRange(5, 20000)][int]$DrainTimeoutSeconds = 600,
    [ValidateRange(1, 86400)][int]$HoldSeconds = 600,
    [ValidateRange(1, 60000)][int]$BookingOutboxDelayMs = 1000,
    [ValidateRange(1, 60000)][int]$PollIntervalMs = 200,
    [ValidateRange(0, 60000)][int]$MaxPollIntervalMs = 0,
    [ValidateRange(0, 1000)][int]$BookingJdbcBatchSize = 0,
    [ValidateRange(1, 48)][int]$KafkaPartitions = 3,
    [ValidateRange(1, 48)][int]$ConsumerConcurrency = 3,
    [switch]$EnableOutboxCdc,
    [switch]$EnableBookingStatusCache,
    [switch]$AllowSeatContention,
    [switch]$WriteOnly,
    [switch]$QuietProducerLogs,
    [switch]$KeepEnvironment
)

$ErrorActionPreference = 'Stop'
if ($Seats -lt $Rate * $Seconds -and !$AllowSeatContention) {
    throw 'Provide at least one seat per request.'
}
if ($AllowSeatContention -and !$WriteOnly) {
    throw 'Use -WriteOnly with seat contention; final outcomes are checked in PostgreSQL.'
}
if ($AllowSeatContention -and $HoldSeconds -le $Seconds + $DrainTimeoutSeconds) {
    throw 'HoldSeconds must exceed Seconds plus DrainTimeoutSeconds so holds do not expire during verification.'
}
if ($MaxPollIntervalMs -gt 0 -and $MaxPollIntervalMs -lt $PollIntervalMs) {
    throw 'MaxPollIntervalMs must be at least PollIntervalMs.'
}

$java = Join-Path $JdkHome 'bin\java.exe'
if (!(Test-Path -LiteralPath $java -PathType Leaf)) {
    throw 'JDK not found. Pass the Java 27 directory with -JdkHome.'
}
foreach ($port in @(48191, 48192, 45433, 45882, 42181, 19092, 29092, 39092, 49000)) {
    if (Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue) {
        throw "Port $port is already in use. Stop the previous benchmark environment first."
    }
}

$runId = (Get-Date -Format 'yyyyMMddHHmmss') + '-' + [guid]::NewGuid().ToString('N').Substring(0, 8)
$project = "seat-hold-bench-$runId"
$composeDirectory = Join-Path (Split-Path -Parent $PSScriptRoot) 'infrastructure/docker-compose'
$composeEnv = Join-Path $composeDirectory '.env'
$composeFiles = @('common.yml', 'zookeeper.yml', 'kafka_cluster.yml', 'init-kafka.yml') |
    ForEach-Object { Join-Path $composeDirectory $_ }
$composeFiles = @($composeFiles) + (Join-Path $PSScriptRoot 'seat-hold-benchmark.compose.yml')
$composeArgs = @('compose', '--env-file', $composeEnv, '-p', $project)
foreach ($file in $composeFiles) { $composeArgs += @('-f', $file) }
$quotedFiles = ($composeFiles | ForEach-Object { '-f "' + $_ + '"' }) -join ' '
$cleanupCommand = "docker compose --env-file `"$composeEnv`" -p $project $quotedFiles down --volumes"
$logs = Join-Path ([IO.Path]::GetTempPath()) $project
$result = Join-Path $logs 'result.txt'
$samples = Join-Path $logs 'backlog.csv'
$requestTiming = Join-Path $logs 'request-timing.csv'
$stopSampling = Join-Path $logs 'stop-sampling'
$sampler = $null
$processes = @()
$previousEnv = @{}
$stackAttempted = $false

Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    New-Item -ItemType Directory -Path $logs | Out-Null
    Write-Host "Results and logs: $logs"
    $revision = git rev-parse HEAD
    if ($LASTEXITCODE) { throw 'Could not read the Git revision.' }
    @(
        "Run: $runId"
        "Git HEAD: $revision"
        "POST/s: $Rate | Duration: ${Seconds}s | Available seats: $Seats"
        "Seat contention: $AllowSeatContention | Write-only client: $WriteOnly | Hold duration: ${HoldSeconds}s"
        "Outbox fixed delay: Booking ${BookingOutboxDelayMs}ms, Inventory 1000ms | Kafka: 3 brokers, $KafkaPartitions partitions, replication factor 3"
        "Kafka consumer concurrency: $ConsumerConcurrency"
        "Booking Hibernate JDBC batch size: $BookingJdbcBatchSize"
        "Outbox CDC: $EnableOutboxCdc | Booking status cache: $EnableBookingStatusCache"
        "Polling: ${PollIntervalMs}ms, max ${MaxPollIntervalMs}ms (0 means fixed) | Per-request deadline: ${DeadlineSeconds}s | Drain timeout after driver exit: ${DrainTimeoutSeconds}s"
        'Git status at build time:'
        (git status --short --untracked-files=all)
    ) | Set-Content -LiteralPath $result -Encoding utf8

    $settings = @{
        JAVA_HOME = $JdkHome
        BOOKING_DB_URL = 'jdbc:postgresql://127.0.0.1:45433/booking_bench'
        INVENTORY_DB_URL = 'jdbc:postgresql://127.0.0.1:45433/inventory_bench'
        BOOKING_DB_USERNAME = 'postgres'
        INVENTORY_DB_USERNAME = 'postgres'
        BOOKING_DB_PASSWORD = 'local-benchmark'
        INVENTORY_DB_PASSWORD = 'local-benchmark'
        TICKET_KAFKA_SERVERS = 'localhost:19092,localhost:29092,localhost:39092'
        TICKET_SCHEMA_REGISTRY_URL = 'http://127.0.0.1:45882'
        TICKET_KAFKA_REPLICAS = '3'
        TICKET_KAFKA_PARTITIONS = [string]$KafkaPartitions
        TICKET_BIND_ADDRESS = '127.0.0.1'
    }
    foreach ($key in $settings.Keys) {
        $previousEnv[$key] = [Environment]::GetEnvironmentVariable($key)
        [Environment]::SetEnvironmentVariable($key, $settings[$key])
    }

    $modules = @{'booking-service/booking-container' = 48191; 'seat-inventory-service/seat-inventory-container' = 48192}
    mvn -pl ($modules.Keys -join ',') -am '-DskipTests' package
    if ($LASTEXITCODE) { throw 'Maven build failed.' }

    $stackAttempted = $true
    docker @composeArgs up -d --wait --wait-timeout 180 postgres zookeeper kafka-broker-1 kafka-broker-2 kafka-broker-3 schema-registry kafka-manager
    if ($LASTEXITCODE) { throw 'Benchmark stack did not become ready.' }

    docker @composeArgs run --rm -T init-kafka
    if ($LASTEXITCODE) { throw 'Project Kafka topic initialization failed.' }
    $databaseContainer = docker @composeArgs ps -q postgres
    if ($LASTEXITCODE -or !$databaseContainer) { throw 'Could not find the benchmark PostgreSQL container.' }
    docker exec $databaseContainer createdb -U postgres booking_bench
    if ($LASTEXITCODE) { throw 'Could not create the Booking test database.' }

    foreach ($module in $modules.Keys) {
        $name = Split-Path $module -Leaf
        $outboxDelay = if ($name -eq 'booking-container') { $BookingOutboxDelayMs } else { 1000 }
        $serviceArgs = "-jar $module/target/$name-1.0-SNAPSHOT.jar --server.port=$($modules[$module]) --ticket.outbox.poll-ms=$outboxDelay --kafka-consumer-config.concurrency-level=$ConsumerConcurrency"
        if ($name -eq 'booking-container' -and $BookingJdbcBatchSize -gt 0) {
            $serviceArgs += " --spring.jpa.properties.hibernate.jdbc.batch_size=$BookingJdbcBatchSize"
        }
        if ($EnableOutboxCdc) {
            $serviceArgs += ' --ticket.outbox.cdc.enabled=true'
        }
        if ($QuietProducerLogs) {
            $serviceArgs += ' --logging.level.com.seat.booking.system.kafka.producer.service.impl.KafkaProducerImpl=WARN'
        }
        if ($name -eq 'seat-inventory-container') {
            $serviceArgs += " --ticket.hold-seconds=$HoldSeconds"
        }
        if ($name -eq 'booking-container' -and !$WriteOnly) {
            $serviceArgs += ' --logging.level.com.seat.booking.system.booking.service.messaging.listener.kafka.SeatHoldResponseKafkaListener=DEBUG'
        }
        if ($EnableBookingStatusCache -and $name -eq 'booking-container') {
            $serviceArgs += ' --ticket.booking.status-cache.enabled=true'
        }
        $processes += Start-Process -FilePath $java -PassThru -WindowStyle Hidden `
            -ArgumentList $serviceArgs `
            -RedirectStandardOutput (Join-Path $logs "$name.log") `
            -RedirectStandardError (Join-Path $logs "$name.err")
    }

    $deadline = (Get-Date).AddSeconds(90)
    do {
        if (($processes | Where-Object HasExited) -or (Get-Date) -gt $deadline) {
            throw "Services did not become ready. Check $logs."
        }
        Start-Sleep -Seconds 1
        $ready = @(Select-String -Path (Join-Path $logs '*.log') -Pattern 'Adding newly assigned partitions' -List)
    } until ($ready.Count -eq $modules.Count)

    if ($EnableOutboxCdc) {
        $outboxes = @{
            booking_bench = @('seat_hold_request_outbox (id), payment_request_outbox (id)', 'ticket_booking_outbox')
            inventory_bench = @('seat_hold_response_outbox', 'ticket_inventory_outbox')
        }
        foreach ($database in $outboxes.Keys) {
            $table, $slot = $outboxes[$database]
            docker exec $databaseContainer psql -X -U postgres -d $database -v ON_ERROR_STOP=1 `
                -c "CREATE PUBLICATION ticket_outbox_inserts FOR TABLE $table WITH (publish = 'insert')" `
                -c "SELECT * FROM pg_create_logical_replication_slot('$slot', 'pgoutput')"
            if ($LASTEXITCODE) { throw "Could not provision CDC for $database." }
        }
        $deadline = (Get-Date).AddSeconds(45)
        do {
            if (($processes | Where-Object HasExited) -or (Get-Date) -gt $deadline) {
                throw "Outbox CDC did not connect. Check $logs."
            }
            Start-Sleep -Seconds 1
            $cdcReady = @(Select-String -Path (Join-Path $logs '*-container.log') -Pattern 'Outbox CDC connected to slot' -List)
        } until ($cdcReady.Count -eq $modules.Count)
    }

    $kafkaContainer = docker @composeArgs ps -q kafka-broker-1
    if ($LASTEXITCODE -or !$kafkaContainer) { throw 'Could not find the benchmark Kafka container.' }
    foreach ($topic in @('ticket-seat-hold-commands', 'ticket-seat-hold-results')) {
        $description = docker exec $kafkaContainer kafka-topics --bootstrap-server kafka-broker-1:9092 --describe --topic $topic
        if ($LASTEXITCODE -or !($description -match "PartitionCount:\s*$KafkaPartitions\s+ReplicationFactor:\s*3\b")) {
            throw "Topic $topic does not match the project partition and replication settings."
        }
        $description | ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_; Write-Output $_ }
    }
    $sampler = Start-Job -ArgumentList $databaseContainer, $kafkaContainer, $samples, $stopSampling, (Get-Date), $KafkaPartitions -ScriptBlock {
        param($postgres, $kafka, $file, $stopFile, $started, $partitions)

        'elapsed_s,utc,booking_pending_hold,booking_outbox_started,inventory_outbox_started,inventory_command_lag,booking_result_lag' |
            Set-Content -LiteralPath $file -Encoding utf8

        function Read-Count($database, $query) {
            $value = docker exec $postgres psql -X -U postgres -d $database -At -v ON_ERROR_STOP=1 -c $query
            if ($LASTEXITCODE -ne 0 -or $value -notmatch '^\d+$') { return 'NA' }
            return $value
        }

        function Read-Lag($offsets, $group, $topic) {
            $rows = @($offsets | Where-Object { $_ -match "^$group\s+$topic\s+" })
            if ($rows.Count -ne $partitions) { return 'NA' }
            $total = 0L
            foreach ($row in $rows) {
                $columns = $row.Trim() -split '\s+'
                if ($columns.Count -lt 6 -or $columns[5] -notmatch '^\d+$') { return 'NA' }
                $total += [long]$columns[5]
            }
            return $total
        }

        while (!(Test-Path -LiteralPath $stopFile)) {
            $sampleAt = Get-Date
            $elapsed = [int][Math]::Floor(($sampleAt - $started).TotalSeconds)
            $pending = Read-Count 'booking_bench' "SELECT count(*) FROM booking WHERE status = 'PENDING_HOLD'"
            $requestOutbox = Read-Count 'booking_bench' "SELECT count(*) FROM seat_hold_request_outbox WHERE outbox_status = 'STARTED'"
            $responseOutbox = Read-Count 'inventory_bench' "SELECT count(*) FROM seat_hold_response_outbox WHERE outbox_status = 'STARTED'"
            $offsets = docker exec $kafka kafka-consumer-groups --bootstrap-server kafka-broker-1:9092 --describe --all-groups --timeout 3000
            $commandLag, $resultLag = 'NA', 'NA'
            if ($LASTEXITCODE -eq 0) {
                $commandLag = Read-Lag $offsets 'inventory-seat-commands' 'ticket-seat-hold-commands'
                $resultLag = Read-Lag $offsets 'booking-seat-results' 'ticket-seat-hold-results'
            }
            $row = @($elapsed, $sampleAt.ToUniversalTime().ToString('o'), $pending, $requestOutbox, $responseOutbox, $commandLag, $resultLag)
            Add-Content -LiteralPath $file -Encoding utf8 -Value ($row -join ',')

            $next = $sampleAt.AddSeconds(5)
            while ((Get-Date) -lt $next -and !(Test-Path -LiteralPath $stopFile)) {
                Start-Sleep -Milliseconds 200
            }
        }
    }
    & $java scripts/SeatHoldBenchmark.java http://localhost:48191 $databaseContainer postgres inventory_bench $Rate $Seconds $Seats $DeadlineSeconds $PollIntervalMs $requestTiming $MaxPollIntervalMs $WriteOnly.IsPresent |
        ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_; Write-Output $_ }
    if ($LASTEXITCODE) { throw 'Benchmark failed.' }

    $expected = $Rate * $Seconds
    $drainClock = [Diagnostics.Stopwatch]::StartNew()
    $drained = $false
    Write-Host "Waiting for $expected bookings to reach a hold outcome (up to ${DrainTimeoutSeconds}s after driver exit)."
    do {
        $progress = docker exec $databaseContainer psql -X -U postgres -d booking_bench -At -v ON_ERROR_STOP=1 `
            -c "SELECT count(*), count(*) FILTER (WHERE status = 'PENDING_HOLD'), count(*) FILTER (WHERE status = 'PENDING_PAYMENT'), count(*) FILTER (WHERE status = 'HOLD_REJECTED'), count(*) FILTER (WHERE status = 'HOLD_EXPIRED') FROM booking"
        if ($LASTEXITCODE -or $progress -notmatch '^\d+(\|\d+){4}$') { throw 'Could not read booking progress.' }
        $recorded, $pending, $held, $rejected, $expired = ($progress -split '\|' | ForEach-Object { [int]$_ })
        $missing = [Math]::Max(0, $expected - $recorded)
        $elapsed = [int][Math]::Floor($drainClock.Elapsed.TotalSeconds)
        "Drain +${elapsed}s: recorded=$recorded/$expected held=$held rejected=$rejected expired=$expired pending=$pending missing=$missing" |
            ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_; Write-Output $_ }
        if ($recorded -eq $expected -and $pending -eq 0) {
            $drained = $true
            break
        }
        if ($drainClock.Elapsed.TotalSeconds -ge $DrainTimeoutSeconds) { break }
        Start-Sleep -Seconds 5
    } while ($true)

    $drainSummary = "Drain completed=$drained | seconds after driver exit=$($drainClock.Elapsed.TotalSeconds.ToString('F1', [Globalization.CultureInfo]::InvariantCulture)) | held=$held | rejected=$rejected | expired=$expired | pending=$pending | missing=$missing"
    Add-Content -LiteralPath $result -Encoding utf8 -Value $drainSummary
    Write-Host $drainSummary
    New-Item -ItemType File -Path $stopSampling -Force | Out-Null
    if (!(Wait-Job -Job $sampler -Timeout 15)) {
        Write-Warning 'Backlog sampler did not finish; retaining the samples already saved.'
        Stop-Job -Job $sampler
    }
    if ($sampler.State -eq 'Failed') { Write-Warning 'Backlog sampler failed; check the saved samples.' }
    if (Test-Path -LiteralPath $samples) {
        Add-Content -LiteralPath $result -Encoding utf8 -Value 'Backlog samples (CSV; NA means unavailable):'
        Get-Content -LiteralPath $samples -Encoding UTF8 | Add-Content -LiteralPath $result -Encoding utf8
    }
    Write-Host "Backlog samples: $samples"
    'Booking database snapshot:' | ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_; Write-Output $_ }
    docker exec $databaseContainer psql -X -U postgres -d booking_bench -v ON_ERROR_STOP=1 `
        -c 'SELECT status, count(*) FROM booking GROUP BY status ORDER BY status' `
        -c 'SELECT outbox_status, count(*) FROM seat_hold_request_outbox GROUP BY outbox_status ORDER BY outbox_status' |
        ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_; Write-Output $_ }
    if ($LASTEXITCODE) { throw 'Could not read Booking state.' }

    'Inventory database snapshot:' | ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_; Write-Output $_ }
    docker exec $databaseContainer psql -X -U postgres -d inventory_bench -v ON_ERROR_STOP=1 `
        -c 'SELECT outbox_status, count(*) FROM seat_hold_response_outbox GROUP BY outbox_status ORDER BY outbox_status' |
        ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_; Write-Output $_ }
    if ($LASTEXITCODE) { throw 'Could not read Inventory state.' }
    if ($EnableOutboxCdc) {
        $dispatched = @(Select-String -Path (Join-Path $logs '*-container.log') -Pattern 'Outbox CDC dispatched after WAL insert' -List)
        $dispatched | ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_.Line }
        if ($dispatched.Count -ne $modules.Count) { throw 'CDC did not dispatch on both services. Check application logs.' }
    }
    if ($EnableBookingStatusCache) {
        $lastCacheStats = Select-String -Path (Join-Path $logs 'booking-container.log') -Pattern 'Booking status cache hits=' | Select-Object -Last 1
        if ($lastCacheStats) {
            $lastCacheStats.Line | ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_; Write-Output $_ }
        }
    }
    if ($WriteOnly) {
        $acceptedLine = Select-String -Path $result -Pattern '^Accepted HTTP 202: \d+/\d+' | Select-Object -Last 1
        if (!$acceptedLine) {
            throw 'Accepted POST count is missing; see result.txt.'
        }
        if ($acceptedLine.Line -notmatch '^Accepted HTTP 202: (\d+)/(\d+)') {
            throw 'Accepted POST count is malformed; see result.txt.'
        }
        if ([int]$Matches[1] -ne $expected -or [int]$Matches[2] -ne $expected) {
            Write-Warning 'Some clients did not receive HTTP 202. The final PostgreSQL state is checked separately.'
        }
    }
    if ($AllowSeatContention -and $drained) {
        $integrity = docker exec $databaseContainer psql -X -U postgres -d inventory_bench -At -v ON_ERROR_STOP=1 `
            -c "SELECT (SELECT count(*) FROM seat_hold WHERE state = 'ACTIVE'),
                       (SELECT count(*) FROM seat_hold WHERE state = 'REJECTED'),
                       (SELECT count(*) FROM performance_seat WHERE state = 'HELD'),
                       (SELECT count(*) FROM (SELECT seat_codes FROM seat_hold WHERE state = 'ACTIVE' GROUP BY seat_codes HAVING count(*) > 1) duplicates),
                       (SELECT count(*) FROM seat_hold h LEFT JOIN performance_seat s ON s.performance_id = h.performance_id AND s.code = h.seat_codes WHERE h.state = 'ACTIVE' AND (s.booking_id IS DISTINCT FROM h.booking_id OR s.state IS DISTINCT FROM 'HELD')),
                       (SELECT count(*) FROM processed_seat_command)"
        if ($LASTEXITCODE -or $integrity -notmatch '^\d+(\|\d+){5}$') {
            throw 'Could not read Seat Inventory consistency counters.'
        }
        $activeHolds, $rejectedHolds, $heldSeats, $duplicateSeats, $wrongOwners, $processedCommands =
            ($integrity -split '\|' | ForEach-Object { [int]$_ })
        $consistency = "Consistency: activeHolds=$activeHolds rejectedHolds=$rejectedHolds heldSeats=$heldSeats duplicateActiveSeats=$duplicateSeats wrongSeatOwners=$wrongOwners processedCommands=$processedCommands"
        $consistency | ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_; Write-Output $_ }
        if ($activeHolds -ne $Seats -or $rejectedHolds -ne $expected - $Seats -or
                $heldSeats -ne $Seats -or $duplicateSeats -ne 0 -or $wrongOwners -ne 0 -or
                $processedCommands -ne $expected -or $held -ne $Seats -or $rejected -ne $expected - $Seats -or
                $expired -ne 0) {
            throw 'Seat consistency assertion failed; see result.txt.'
        }
        'Seat consistency assertion passed.' |
            ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_; Write-Output $_ }
    }
    if (!$WriteOnly) {
    $sentById = @{}
    Import-Csv -LiteralPath $requestTiming | ForEach-Object { $sentById[$_.booking_id] = [long]$_.sent_epoch_ms }
    $elapsedById = @{}
    foreach ($line in (Get-Content -LiteralPath (Join-Path $logs 'booking-container.log'))) {
        if ($line -match '^(\S+).*Booking result transaction bookingId=([a-f0-9-]+) elapsedMicros=\d+ outcome=HELD\b') {
            $id = $Matches[2]
            if ($sentById.ContainsKey($id) -and !$elapsedById.ContainsKey($id)) {
                $committed = [DateTimeOffset]::Parse($Matches[1], [Globalization.CultureInfo]::InvariantCulture)
                $elapsedById[$id] = $committed.ToUnixTimeMilliseconds() - $sentById[$id]
            }
        }
    }
    $sorted = @($elapsedById.Values | Sort-Object)
    if ($sorted.Count -gt 0) {
        $p95 = [int][Math]::Ceiling($sorted.Count * 0.95) - 1
        $p99 = [int][Math]::Ceiling($sorted.Count * 0.99) - 1
        $summary = "POST to Booking hold commit: samples=$($sorted.Count)/$expected p95=$($sorted[$p95])ms p99=$($sorted[$p99])ms max=$($sorted[-1])ms"
        $summary | ForEach-Object { Add-Content -LiteralPath $result -Encoding utf8 -Value $_; Write-Output $_ }
    }
    if ($drained -and $held -eq $expected -and $sorted.Count -ne $expected) {
        throw 'Missing timing samples for held bookings.'
    }
    }
    if (!$drained) { throw 'Drain deadline reached. See result.txt for pending and missing bookings.' }
} finally {
    try {
        if ($null -ne $sampler) {
            Remove-Job -Job $sampler -Force -ErrorAction SilentlyContinue
        }
        foreach ($process in $processes) {
            if (!$process.HasExited) { Stop-Process -InputObject $process -ErrorAction SilentlyContinue }
        }
        if ($stackAttempted) {
            docker @composeArgs logs --no-color | Set-Content -LiteralPath (Join-Path $logs 'docker.log') -Encoding utf8
            if ($KeepEnvironment) {
                Write-Host "Docker environment retained. Remove it with: $cleanupCommand"
            } else {
                docker @composeArgs down --volumes
                if ($LASTEXITCODE) { Write-Warning "Docker cleanup failed. Retry with: $cleanupCommand" }
            }
        }
    } finally {
        foreach ($key in $previousEnv.Keys) {
            [Environment]::SetEnvironmentVariable($key, $previousEnv[$key])
        }
        Pop-Location
    }
}
