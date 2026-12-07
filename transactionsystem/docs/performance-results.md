| Threads | Time (s) | Successes | Failures | TPS | DB bottleneck |
| --- | --- | --- | --- | --- | --- |
| 1 | 25.082 | 49020 | 980 | 1993.44 | CPU/none (44.3%), Client/ClientRead (33.0%) |
| 5 | 6.842 | 49020 | 980 | 7307.99 | CPU/none (50.0%), Client/ClientRead (23.8%) |
| 10 | 5.436 | 49020 | 980 | 9197.31 | CPU/none (38.4%), Client/ClientRead (33.6%) |
| 20 | 5.565 | 49020 | 980 | 8984.22 | CPU/none (40.8%), Client/ClientRead (29.9%) |

## Pool size experiment

| Pool Size | Time (s) | Successes | Failures | TPS |
| --- | --- | --- | --- | --- |
| 10 | 9.072 | 49020 | 980 | 5511.48 |
| 30 | 7.383 | 49020 | 980 | 6772.43 |
| 10 | 8.654 | 49020 | 980 | 5777.73 |
| 30 | 7.505 | 49020 | 980 | 6662.49 |
