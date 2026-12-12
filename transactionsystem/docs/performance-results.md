| Threads | Time (s) | Successes | Failures | TPS | DB bottleneck |
| --- | --- | --- | --- | --- | --- |
| 1 | 1.819 | 1967 | 33 | 1099.27 | CPU/none (62.5%), Client/ClientRead (37.5%) |
| 5 | 0.585 | 1967 | 33 | 3419.33 | Client/ClientRead (100.0%) |
| 10 | 0.431 | 1967 | 33 | 4635.47 | CPU/none (27.3%), Client/ClientRead (22.7%) |
| 20 | 0.391 | 1967 | 33 | 5117.35 | CPU/none (41.2%), IPC/BufferIO (23.5%) |
