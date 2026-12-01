# v2: 탐색 알고리즘 비교

테세우스와 미노타우로스 퍼즐을 여러 탐색 알고리즘으로 풀고, **알고리즘의 비용**(탐색량)과
**구현의 비용**(시간·할당량)을 나눠 잰다. 규칙과 미로는 고정이라 누가 돌려도 같은 탐색량이 나온다.

## 규칙

- 격자 미로. 벽은 칸 사이에 있다. 출구는 가장자리 칸 하나에서 밖으로 나가는 방향 하나다.
- 한 턴에 테세우스가 상하좌우 1칸 움직이거나 기다리고, 이어서 미노타우로스가 2번 움직인다.
- 미노타우로스는 매번 가로로 가까워질 수 있으면 가로, 아니면 세로로 가까워질 수 있으면 세로, 둘 다 안 되면 멈춘다.
- 미노타우로스의 이동이 끝난 뒤 같은 칸이면 진다. 출구로 나가면 바로 이기고, 나가는 수도 1수다.

## 실행

Java 25가 필요하다. `v2/`에서 실행한다.

```bash
./gradlew test                                   # 테스트
./gradlew corpus                                 # 측정용 미로 목록을 다시 만든다 → corpus.csv
./gradlew counts                                 # 탐색량 → results/counts.csv
./gradlew jmh                                    # 시간과 할당량 → results/jmh/<솔버>.json, <솔버>.env.txt
./gradlew jmh -Psolvers=bfs-hash,v1-bfs          # 이 솔버들만 다시 잰다
./gradlew jmh -Pquick                            # 동작 확인만(짧게) → build/jmh-quick/
./gradlew counts -Psolvers=bfs-hash,astar-wall   # 일부만 → build/ (커밋된 결과를 덮어쓰지 않는다)
```

`jmh` 전체는 약 1시간 걸리고 2GB 힙의 JVM을 띄운다. 다른 작업이 없는 상태에서 돌린다.
솔버 하나가 끝날 때마다 결과를 남기므로, 중단되면 `results/jmh/`에 없는 솔버만 `-Psolvers`로 다시 재면 된다.

## 구조

| 위치 | 내용 |
|---|---|
| `core/` | 미로, 퍼즐, 규칙. 모든 솔버가 공유한다 |
| `solver/` | `Solver`와 구현들, 등록부 `Solvers` |
| `heuristic/` | `Zero`, `Manhattan`, `WallDistance` |
| `queue/` | 우선순위 큐 `HeapQueue`, `BucketQueue` |
| `store/` | 상태 표 `DenseTable`, `HashTable`, 노드 저장소 |
| `gen/` | 시드 고정 미로 생성기 |
| `src/bench/` | 미로 목록, 탐색량, JMH, v1 어댑터 |

## 등록된 솔버

| 이름 | 알고리즘 | 최단 보장 |
|---|---|---|
| `bfs-hash`, `bfs-dense` | BFS. 상태 표만 다르다 | O |
| `bidirectional` | 양방향 BFS, 작은 층 먼저 | O |
| `bidirectional-alternate` | 양방향 BFS, 앞뒤 교대 | O |
| `bit-parallel` | 테세우스의 위치 집합을 비트셋으로 옮기는 BFS | O |
| `dijkstra-bucket`, `dijkstra-heap` | Dijkstra. 큐만 다르다 | O |
| `astar-manhattan` | A\*, 맨해튼 거리 | O |
| `astar-wall`, `astar-wall-heap`, `astar-wall-dense` | A\*, 벽 거리. 큐 또는 상태 표만 다르다 | O |
| `wastar2-wall` | Weighted A\*, `g + 2h` | 2배 이내 |
| `greedy-wall` | Greedy, `h`만. v1의 '거리 계산 A\*'에 해당 | X |

이름에 없는 설정은 hash 표와 bucket 큐다.

`bidirectional`은 역방향의 시작이 "테세우스가 출구 칸에 있는 모든 상태" N-1개라서, 작은 층부터 펼치면
뒤쪽이 거의 실행되지 않고 순방향 BFS와 같아진다. 실제로 양쪽을 펼치는 것은 `bidirectional-alternate`다.

## 알고리즘 추가하는 법

등록하면 계약 테스트(풀이 가능 여부, 최단 수, 수열 재생, 재사용, 폭 1·64·65, 출구 도달 불가)와
벤치마크에 자동으로 들어간다.

**새 휴리스틱** — `Heuristic`을 구현하고 등록한다. 출구로 나가는 수까지 포함한 하한을 돌려준다.
`g`는 `BestFirst`가 더하므로 휴리스틱에 넣지 않는다.

```java
public final class MyHeuristic implements Heuristic {
    @Override public Prepared prepare(Puzzle p) {
        return (t, m) -> /* t에서 출구로 나가기까지의 하한. 나갈 수 없으면 음수 */;
    }
}
// Solvers.ALL에 한 줄
optimal("astar-mine", () -> bestFirst(1, 1, new MyHeuristic())),
```

하한이 아니거나 일관적이지 않으면 최단을 보장하지 않으므로 `optimal` 대신 `new Entry(이름, 생성, 배수)`로 등록한다.

**새 뼈대** — `Solver`를 구현하고 등록한다. 설정 외의 상태를 필드에 두지 않는다.

```java
public final class MySearch implements Solver {
    @Override public Result solve(Puzzle p) {
        // 이웃은 Rules.R, L, D, U, S 순으로 펼치고 Rules.nextMinotaur로 전이한다
        return new Result(moves, new Stats(expanded, generated, peakOpen, setup));
    }
}
optimal("mine", MySearch::new),
```

## 미로 무리

8, 16, 32, 64칸마다 무리별로 10개씩, 시드 0부터 훑어 앞에서부터 골랐다(`corpus.csv`). `d`는 출구까지의 벽 거리다.

| 무리 | 조건 |
|---|---|
| hard | `d ≥ W/2`이고 최단 수 ≥ `1.5d` |
| easy | `d ≥ W/2`이고 최단 수 = `d` |
| unsolvable | 해가 없고 도달 상태가 칸 수 이상. 64×64에서는 시드 6,000개 안에 없어 8, 16, 32만 있다 |

**무리는 일반적인 난이도가 아니라 벽 거리 휴리스틱이 얼마나 맞는가로 나뉜다.** easy는 휴리스틱이 정확해
벽 거리 A\*에 가장 유리하고, hard는 1.5배 이상 빗나가 불리하다. 그 사이의 미로는 넣지 않았다.
hard는 드물다(64×64에서 10개를 모으는 데 시드 3,337개가 필요했다). "보통 미로에서 몇 배"라고 말할 근거가 아니다.

## 결과를 읽을 때

- 탐색량(`counts.csv`)과 시간(`results/jmh/`)은 다른 주장이다. 한 문장에 섞지 않는다.
- 시간은 한 무리의 미로 10개를 모두 푼 시간을 10으로 나눈 **평균**이라 큰 미로 하나가 좌우할 수 있다.
  탐색량과 견줄 때는 중앙값이 아니라 10개의 합을 쓴다.
- JMH 오차 구간이 겹치면 차이가 있다고 하지 않는다.
- `expanded`는 목표 층을 세는 범위가 다르다. 한 상태씩 꺼내는 솔버는 목표를 꺼내기 전까지의 목표 층 일부를 세고,
  층 단위인 `bit-parallel`과 `bidirectional`은 목표 층을 세지 않는다. 이 몇 %의 차이는 알고리즘의 우열이 아니다.
  양방향의 `generated`와 `peakOpen`에는 역방향의 시작 상태 N-1개가 들어 있다.
- 시간에는 휴리스틱 표와 비트 마스크를 만드는 비용이 들어 있다. 탐색량의 `setup`이 그 양이다.
- `dense` 표는 64×64에서 풀이마다 약 67MB를 할당한다. 그것도 측정 대상이다.
- `bidirectional-alternate`는 8, 16칸만, `v1-bfs`는 8, 16, 32칸만 시간을 잰다. 더 크면 한 연산이 반복 시간 1초를 넘는다.
- 양방향 탐색이 일반적으로 나쁘다는 결과가 아니다. 이 문제는 목표가 상태 N-1개의 집합이라 뒤쪽이 커진다.
- 수치는 `<솔버>.env.txt`의 환경에서만 성립한다.

## v1과의 차이

v1(`../src`)은 그대로 두고 대조군으로 쓴다. 테스트는 v1의 BFS와 v2의 최단 수가 같은지 확인하고,
벤치마크는 v1의 BFS도 잰다. v1 자료구조로 바꾸는 비용은 풀이가 아니므로 준비 단계에서 끝낸다.
