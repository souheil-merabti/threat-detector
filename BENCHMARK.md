# Sprint 2 Benchmark Results

Measured on the build machine (Java 17). Reproduce with:

```
javac -d out $(find src -name "*.java")
java -cp out service.Benchmark
```

## Delayed checks (5 ms per check, simulated API latency)

| Rows | Threads | Time (ms) | Rows/s | Speedup vs 1 thread |
|---:|---:|---:|---:|---:|
| 100 | 1 | 519 | 193 | 1.00x |
| 100 | 2 | 259 | 385 | 2.00x |
| 100 | 4 | 130 | 769 | 3.99x |
| 100 | 8 | 68 | 1464 | 7.60x |
| 100 | 16 | 39 | 2589 | 13.44x |
| 1000 | 1 | 5128 | 195 | 1.00x |
| 1000 | 2 | 2567 | 390 | 2.00x |
| 1000 | 4 | 1284 | 779 | 3.99x |
| 1000 | 8 | 642 | 1557 | 7.98x |
| 1000 | 16 | 326 | 3067 | 15.73x |

## Real local rules, no artificial delay

| Rows | Threads | Time (ms) | Rows/s |
|---:|---:|---:|---:|
| 10000 | 1 | 215 | 46432 |
| 10000 | 4 | 254 | 39349 |
| 10000 | 16 | 195 | 51275 |
