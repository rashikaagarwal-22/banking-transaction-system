| Threads | Time (s) | Successes | Failures | TPS | DB bottleneck |
| --- | --- | --- | --- | --- | --- |
| 1 | 1.753 | 1967 | 33 | 1140.71 | Client/ClientRead (62.5%), CPU/none (37.5%) |
| 5 | 0.565 | 1967 | 33 | 3538.92 | CPU/none (50.0%), Client/ClientRead (28.6%) |
| 10 | 0.406 | 1967 | 33 | 4930.14 | Client/ClientRead (70.0%), CPU/none (20.0%) |
| 20 | 0.393 | 1967 | 33 | 5084.84 | CPU/none (41.7%), LWLock/WALWrite (33.3%) |
