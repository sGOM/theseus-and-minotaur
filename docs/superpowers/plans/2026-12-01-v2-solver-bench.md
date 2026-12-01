# v2 탐색 알고리즘 비교 레포 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** `v2/`에 탐색 알고리즘을 한 줄로 추가할 수 있는 Java 프로젝트를 만들고, 탐색량과 시간·할당량을 재현 가능하게 측정한다.

**Architecture:** 규칙(`Rules`)은 하나를 공유하고 탐색 루프는 뼈대 종류마다 하나다(`Bfs`, `BidirectionalBfs`, `BitParallelBfs`, `BestFirst`). 모든 솔버는 등록부 `Solvers`를 거치고, 테스트와 벤치마크는 이 등록부를 순회한다.

**Tech Stack:** Java 25, Gradle 9.9.3, JUnit 5.14.1, JMH 1.37

**Spec:** `docs/superpowers/specs/2026-12-01-v2-solver-bench-design.md`

## Global Constraints

- 모든 코드는 `v2/` 아래, 패키지 `minotaur`. v1(`src/`)은 고치지 않는다. 루트 README에 링크 한 줄만 추가한다.
- 의존성은 JUnit 5와 JMH뿐. Gradle 플러그인은 `java`만 쓴다.
- 방향 번호 `R=0, L=1, D=2, U=3, 대기 S=4`. 이웃은 **항상 이 순서로** 펼친다. 반대 방향은 `dir ^ 1`.
- 칸 번호 `y*W + x`, `N = W*H ≤ 46340`, 상태 `m*N + t`.
- 전이표를 미리 만들지 않는다. `Rules.nextMinotaur`를 매번 계산한다.
- 목표 판정은 꺼낼 때(`t == X`). 목표로 꺼낸 상태는 `expanded`에 넣지 않는다. 수 = `g + 1`.
- 우선순위 동점은 나중에 들어온 것이 먼저(LIFO).
- 솔버는 설정 외의 상태를 갖지 않는다.
- 주석과 README는 한국어. 커밋 메시지는 `feat(v2): …` 형식이고 환경이 지정한 attribution 줄로 끝낸다. push하지 않는다.
- 명령은 `v2/`에서 Git Bash로 실행한다.

## Review Focus

1. 같은 솔버 인스턴스로 크기가 다른 퍼즐을 잇달아 푼다 → 새 인스턴스와 결과가 같아야 한다. (Task 3)
2. 정사각형이 아니거나 폭이 1, 64, 65인 미로 → 비트 이동과 상태 인코딩이 깨지지 않아야 한다. (Task 3, 6)
3. 출구에 닿을 수 없는 퍼즐 → 끝나고 `moves == null`. 휴리스틱의 음수에서 죽지 않아야 한다. (Task 3, 4)
4. 시작 칸이 출구 칸 → 1수로 푼다. (Task 3, 5, 6)
5. 벤치마크에 없는 이름을 준다 → 빈 결과가 아니라 쓸 수 있는 이름을 나열한 오류. (Task 3)

1~4는 `SolverContractTest`가 등록된 모든 솔버에 적용한다. 뒤 작업의 솔버는 등록하는 순간 같은 검사를 받는다.

---

### Task 1: 빌드와 core

**Files:**
- Create: `v2/settings.gradle`, `v2/build.gradle`, `v2/gradlew`, `v2/gradlew.bat`, `v2/gradle/wrapper/*`
- Create: `v2/src/main/java/minotaur/core/{Maze,Puzzle,Rules}.java`
- Test: `v2/src/test/java/minotaur/core/{PuzzleTest,RulesTest}.java`

**Interfaces — Produces:**
- `final class Maze { Maze(int w, int h, byte[] open); int w(); int h(); int n(); boolean open(int cell, int dir); int move(int cell, int dir) }` — `open[cell]`의 비트 `1<<dir`이 통로. `open(cell, S)`는 항상 true, `move(cell, S) == cell`.
- `record Puzzle(Maze maze, int theseus, int minotaur, int exit, int exitDir) { static Puzzle parse(String) }`
- `final class Rules { static final int R, L, D, U, S; static final String NAMES = "RLDUS"; static int nextMinotaur(Maze, int m, int t); static boolean replay(Puzzle, String moves); static int dirBetween(Maze, int from, int to) }`
  - `dirBetween`은 x 차이를 먼저, 그다음 y 차이를 본다. 같은 칸이면 `S`. (폭 1에서 `+1`이 R인지 D인지 헷갈리는 것을 막는다.)

- [ ] **Step 1: 빌드 파일** — 루트의 `gradlew`, `gradlew.bat`, `gradle/`을 복사하고 `distributionUrl`만 `gradle-9.9.3-bin.zip`으로 바꾼다. `settings.gradle`은 `rootProject.name = 'minotaur-v2'`. `build.gradle`:

```groovy
plugins { id 'java' }
repositories { mavenCentral() }
java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }
tasks.withType(JavaCompile).configureEach { options.encoding = 'UTF-8' }
sourceSets {
    v1 { java.srcDirs = ['../src/main/java'] }   // v1을 복사하지 않고 대조군으로 쓴다
    bench {
        compileClasspath += main.output + v1.output
        runtimeClasspath += main.output + v1.output
    }
    test {
        compileClasspath += bench.output + v1.output
        runtimeClasspath += bench.output + v1.output
    }
}
dependencies {
    testImplementation platform('org.junit:junit-bom:5.14.1')
    testImplementation 'org.junit.jupiter:junit-jupiter'
    testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
    benchImplementation 'org.openjdk.jmh:jmh-core:1.37'
    benchAnnotationProcessor 'org.openjdk.jmh:jmh-generator-annprocess:1.37'
}
test { useJUnitPlatform(); maxHeapSize = '2g' }
```

- [ ] **Step 2: 실패하는 테스트** — `parse` 형식: `2H+1`줄, 칸 내용은 2글자, 세로 벽 `|`, 가로 벽 `--`, 모서리 `+`. 첫 글자가 `T`/`M`이면 시작 칸. 테두리에 뚫린 곳이 정확히 하나이며 그곳이 출구다. 줄 끝의 잘린 공백은 채워서 읽는다.

```java
// PuzzleTest
static final String LINE = """
        +--+--+--+
        |T     M
        +--+--+--+
        """;
@Test void parse() {
    Puzzle p = Puzzle.parse(LINE);
    assertEquals(3, p.maze().w()); assertEquals(1, p.maze().h());
    assertEquals(0, p.theseus()); assertEquals(2, p.minotaur());
    assertEquals(2, p.exit()); assertEquals(Rules.R, p.exitDir());
    assertTrue(p.maze().open(0, Rules.R)); assertFalse(p.maze().open(0, Rules.D));
    assertFalse(p.maze().open(2, Rules.R)); // 출구는 통로가 아니다
}
@Test void rejectsInvalid() { // 모두 IllegalArgumentException
    // 출구 없음 / 출구 둘 / T 없음 / T와 M이 같은 칸 / 한쪽만 열린 벽 / 격자 밖으로 열린 벽 / 46341칸
}

// RulesTest — 열린 3×3 미로(칸 번호 0..8)와 벽을 하나씩 막은 변형
@Test void horizontalFirst()         { assertEquals(8, Rules.nextMinotaur(open3(), 6, 8)); } // 가로 2칸
@Test void horizontalThenVertical()  { assertEquals(3, Rules.nextMinotaur(open3(), 1, 6)); } // 1→0→3
@Test void verticalWhenBlocked()     { assertEquals(4, Rules.nextMinotaur(wallBetween(0, 1), 0, 7)); } // 막혀서 0→3, 이어서 가로 3→4
@Test void stopsWhenBothBlocked()    { assertEquals(0, Rules.nextMinotaur(walls(0,1, 0,3), 0, 8)); }
@Test void sameCellStays()           { assertEquals(4, Rules.nextMinotaur(open3(), 4, 4)); }
@Test void replayEscapes() {
    Puzzle p = Puzzle.parse(PuzzleTest.LINE.replace("T     M", "M     T")); // T가 출구 칸
    assertTrue(Rules.replay(p, "R"));
    assertFalse(Rules.replay(p, ""));    // 못 나감
    assertFalse(Rules.replay(p, "U"));   // 벽
    assertFalse(Rules.replay(p, "RR"));  // 탈출 뒤에 남는 수
    assertFalse(Rules.replay(p, "X"));   // 모르는 글자
}
@Test void replayCaptured() { assertFalse(Rules.replay(Puzzle.parse(PuzzleTest.LINE), "RRR")); } // 첫 수에 1에서 잡힘
```

- [ ] **Step 3: 실패 확인** — `./gradlew test`, 컴파일 실패.
- [ ] **Step 4: 구현** — 위 시그니처대로. `Maze` 생성자가 길이, 크기 한계, 벽의 대칭성을, `Puzzle` 생성자가 칸 범위, `T≠M`, 출구가 격자 밖을 향하는지를 검증한다.
- [ ] **Step 5: 통과 확인** — `./gradlew test`, `BUILD SUCCESSFUL`.
- [ ] **Step 6: Commit** — `feat(v2): 빌드와 퍼즐 규칙`

---

### Task 2: 미로 생성기

**Files:**
- Create: `v2/src/main/java/minotaur/gen/MazeGenerator.java`
- Test: `v2/src/test/java/minotaur/gen/MazeGeneratorTest.java`

**Interfaces — Produces:** `static Puzzle MazeGenerator.generate(int w, int h, double braid, long seed)`. `w*h ≥ 2`가 아니면 `IllegalArgumentException`.

난수를 쓰는 **순서가 곧 명세**다. `Random r = new Random(seed)`:
1. 시작 칸 `r.nextInt(N)`에서 스택 기반 깊이 우선. 맨 위 칸의 미방문 이웃을 `R, L, D, U` 순으로 모으고, 없으면 꺼내고, 있으면 `o[r.nextInt(k)]`를 뚫어 쌓는다.
2. 칸 번호 순으로, 각 칸의 `R`, `D` 순으로, 격자 안이고 막혀 있을 때만 `r.nextDouble() < braid`이면 뚫는다.
3. `s = r.nextInt(4)`, `q = r.nextInt(s < 2 ? W : H)`. `s` 0은 위(`q`, U), 1은 아래(`(H-1)*W+q`, D), 2는 왼쪽(`q*W`, L), 3은 오른쪽(`q*W+W-1`, R).
4. `T = r.nextInt(N)`, 이어서 `M = r.nextInt(N)`을 `M ≠ T`일 때까지.

- [ ] **Step 1: 실패하는 테스트**

```java
@Test void golden() { // 설계 spike와 같은 미로
    Puzzle p = MazeGenerator.generate(16, 16, 0.1, 42);
    assertEquals(98, p.theseus()); assertEquals(207, p.minotaur()); assertEquals(7, p.exit());
    long h = 0xcbf29ce484222325L; // 칸마다 열린 방향 비트(R1 L2 D4 U8), 이어서 T, M, 출구
    for (int v : bitsThenPositions(p)) h = (h ^ v) * 0x100000001b3L;
    assertEquals(0x4402ebcf06e513f8L, h);
}
@Test void connected()  { /* 시드 0~49, 크기 (1,2) (2,1) (7,5) (64,3): T에서 모든 칸에 도달 */ }
@Test void exitOutward(){ /* 시드 0~199, (7,5): exit에서 exitDir로 나가면 격자 밖 */ }
```

- [ ] **Step 2: 실패 확인** — `./gradlew test --tests '*MazeGeneratorTest'`
- [ ] **Step 3: 구현**
- [ ] **Step 4: 통과 확인** — 같은 명령. 해시가 다르면 테스트가 아니라 난수 순서를 고친다.
- [ ] **Step 5: Commit** — `feat(v2): 시드 고정 미로 생성기`

---

### Task 3: BFS, 상태 표, 등록부, 공통 계약 테스트, v1 대조

**Files:**
- Create: `v2/src/main/java/minotaur/solver/{Solver,Result,Stats,Solvers,Bfs}.java`
- Create: `v2/src/main/java/minotaur/store/{StateTable,DenseTable,HashTable,NodeStore}.java`
- Create: `v2/src/bench/java/minotaur/bench/V1Bfs.java`
- Test: `v2/src/test/java/minotaur/solver/{SolverContractTest,GoldenCountTest,SolversTest}.java`, `v2/src/test/java/minotaur/store/StateTableTest.java`

**Interfaces — Produces:**
- `interface Solver { Result solve(Puzzle p); }`, `record Result(String moves, Stats stats) { boolean solved() }`, `record Stats(long expanded, long generated, long peakOpen, long setup)`
- `interface StateTable { int get(int state); /* 없으면 -1 */ void put(int state, int node); }`, `DenseTable(int states)`, `HashTable(int states)` — 생성자 모양이 같아 `IntFunction<StateTable>`로 주입한다. `states = N*N`. `HashTable`은 `states`와 무관하게 작게 시작해 절반이 차면 두 배로 늘린다.
- `final class NodeStore { int add(int state, int parent, int g); int state(int i); int parent(int i); int g(int i); void update(int i, int parent, int g); int size(); String path(int node, Puzzle p) }` — `path`는 부모를 거슬러 `dirBetween`으로 글자를 만들고 `exitDir`을 덧붙인다.
- `Bfs(IntFunction<StateTable> table)` — 노드 번호가 들어간 순서이므로 `NodeStore`가 곧 큐다.
- `final class Solvers { record Entry(String name, Supplier<Solver> factory, double bound) {} static final List<Entry> ALL; static List<Entry> select(String commaSeparatedOrEmpty) }` — 빈 문자열이나 null은 전체. 없는 이름은 `IllegalArgumentException`이며 메시지에 `ALL`의 이름을 모두 넣는다.
- `V1Bfs implements Solver` — `Puzzle`을 v1의 `Labyrinth`(출구 칸의 `Path`에 `exitDir` 포함), `Coord`(출구는 격자 밖 좌표)로 바꿔 `Solution.bfsSolution()`을 부른다. `"No solution!"`이면 `moves = null`. `stats`는 null.

통계의 정의: `expanded`는 이웃을 펼친 상태 수, `generated`는 표에 새로 넣은 상태 수(시작 포함), `peakOpen`은 열린 원소 수의 최댓값, `setup`은 준비 단계의 방문 칸 수 또는 전이 계산 수(BFS는 0).

- [ ] **Step 1: 실패하는 테스트**

```java
// StateTableTest — Dense와 Hash 둘 다: 없는 키는 -1, 덮어쓰기, 무작위 10,000개(시드 1, 늘어남 포함), 키 0
// SolverContractTest — @ParameterizedTest, 원천은 Solvers.ALL. reference = new Bfs(HashTable::new)
static Stream<Puzzle> puzzles() { // 300개: 시드 0~299, 폭 5+seed%8, 높이 5+seed/8%8, braid 0.1
}
@Test void corpusHasUnsolvable() { /* 300개 중 못 푸는 것이 10개 이상 */ }
void agreesWithReference(Entry e) { // 각 퍼즐에서
    assertEquals(ref.solved(), r.solved());
    if (r.solved()) { assertTrue(Rules.replay(p, r.moves())); assertTrue(r.moves().length() <= e.bound() * ref.moves().length()); }
    // bound == 1이면 길이가 정확히 같다
}
void reusedInstance(Entry e)  { /* 하나의 인스턴스로 300개를 두 번 풀어 moves와 stats가 매번 같다 */ }
void oddShapes(Entry e)       { /* (1,2) (2,1) (1,40) (40,1) (64,3) (65,3) (3,64) (63,2), 시드 0~19: reference와 같은 조건 */ }
void unreachableExit(Entry e) { /* T와 출구 사이가 벽으로 완전히 막힌 4×1 퍼즐(직접 Maze 생성): moves == null */ }
void startOnExit(Entry e)     { /* T가 출구 칸: moves 길이 1, replay true */ }
@Test void v1AgreesWithBfs()  { /* 300개: V1Bfs와 reference의 풀이 가능 여부와 길이가 같고 v1의 수열도 replay true */ }

// GoldenCountTest — MazeGenerator.generate(size, size, 0.1, seed)
@Test void solvableCounts() { /* 시드 0~399에서 풀리는 수: 8→292, 16→367, 32→394 */ }
@ParameterizedTest @CsvSource({ // size, seed, 최단 수, bfs expanded
    "8,6,31,225", "8,19,12,122", "16,11,68,307", "16,20,115,461", "32,64,48,962", "32,70,74,2403" })
void bfsExpanded(int size, long seed, int len, int expanded) {}   // bfs-hash와 bfs-dense 모두, moves도 서로 같다

// SolversTest
@Test void selectUnknownListsNames() {
    var ex = assertThrows(IllegalArgumentException.class, () -> Solvers.select("bfs-hash,nope"));
    assertTrue(ex.getMessage().contains("nope")); for (var e : Solvers.ALL) assertTrue(ex.getMessage().contains(e.name()));
}
@Test void selectEmptyIsAll() {}
@Test void namesUnique() {}
```

- [ ] **Step 2: 실패 확인** — `./gradlew test`
- [ ] **Step 3: 구현** — `ALL`에 `bfs-hash`, `bfs-dense`(배수 1)를 등록한다.
- [ ] **Step 4: 통과 확인** — `./gradlew test`
- [ ] **Step 5: Commit** — `feat(v2): BFS와 솔버 등록부, v1 대조 테스트`

---

### Task 4: 우선순위 계열 (BestFirst)

**Files:**
- Create: `v2/src/main/java/minotaur/queue/{OpenQueue,HeapQueue,BucketQueue}.java`
- Create: `v2/src/main/java/minotaur/heuristic/{Heuristic,Zero,Manhattan,WallDistance}.java`
- Create: `v2/src/main/java/minotaur/solver/BestFirst.java`
- Modify: `v2/src/main/java/minotaur/solver/Solvers.java`
- Test: `v2/src/test/java/minotaur/queue/OpenQueueTest.java`, `v2/src/test/java/minotaur/heuristic/HeuristicTest.java`, Modify: `GoldenCountTest.java`

**Interfaces — Produces:**
- `interface OpenQueue { void add(int priority, int item); int poll(); boolean isEmpty(); int size(); }` — 우선순위는 0 이상. `HeapQueue`는 `long` 키(`priority << 32 | (Integer.MAX_VALUE - seq)`)와 `int` 항목의 배열 힙이며 `PriorityQueue`를 쓰지 않는다(박싱이 큐 비교를 가린다). `BucketQueue`는 우선순위별 `int` 스택이고, 더 작은 우선순위가 들어오면 최솟값 포인터를 되돌린다.
- `interface Heuristic { Prepared prepare(Puzzle p); interface Prepared { int estimate(int t, int m); int setup(); } }` — 출구로 나가는 수까지 포함한 하한. 음수는 "도달 불가".
  - `Zero` 0, `Manhattan` 출구 칸까지 거리 + 1, `WallDistance` 출구 칸에서 벽을 따라 잰 거리 + 1. `setup`은 앞의 둘이 0, `WallDistance`는 방문한 칸 수.
- `BestFirst(int gWeight, int hWeight, Heuristic h, IntFunction<StateTable> table, Supplier<OpenQueue> queue)`

- [ ] **Step 1: 실패하는 테스트**

```java
// OpenQueueTest — Heap과 Bucket: (5,a)(3,b)(5,c)(3,d) → d b c a. 작은 우선순위가 나중에 들어와도 먼저 나온다.
@Test void sameOrder() { /* 시드 7로 add/poll 20,000번: 두 큐의 poll 결과와 size가 항상 같다 */ }
// HeuristicTest — 시드 0~49, (7,5): 모든 칸 쌍에서 Manhattan ≤ WallDistance,
//   WallDistance는 열린 이웃 사이에서 1 이하로 차이 난다(일관성). 막힌 칸은 음수.
// GoldenCountTest에 추가 — size, seed, dijkstra, manhattan, wall, wa2, wa2 길이, greedy, greedy 길이
@ParameterizedTest @CsvSource({
    "8,6,219,145,93,98,31,106,37",      "8,19,113,21,19,19,12,21,12",
    "16,11,314,235,126,126,68,126,68",  "16,20,453,420,236,229,115,192,117",
    "32,64,962,281,127,131,48,134,48",  "32,70,2448,687,237,220,76,189,84" })
void bestFirstExpanded(/* … */) { /* dijkstra-bucket, astar-manhattan, astar-wall, wastar2-wall, greedy-wall */ }
@Test void variantsDoIdenticalWork() {
    // 시드 0~99, 12×12: dijkstra-heap ≡ dijkstra-bucket, astar-wall-heap ≡ astar-wall ≡ astar-wall-dense (moves와 stats 전부)
}
```

- [ ] **Step 2: 실패 확인** — `./gradlew test`
- [ ] **Step 3: 구현** — 꺼낸 노드가 닫혀 있으면 건너뛴다. 목표면 끝낸다. 닫고 `expanded++`. 이웃마다: 잡히면 버림 → 닫혔으면 버림 → 기존 `g`가 `g+1` 이하면 버림 → `estimate`가 음수면 버림 → 저장(또는 `update`)하고 `gW*(g+1) + hW*h`로 넣는다. 시작 상태의 `estimate`가 음수면 바로 해 없음. 닫힘 표시는 노드 번호의 `BitSet`.
- [ ] **Step 4: 등록** — hash 표·bucket 큐가 기본. `dijkstra-bucket`(1,0,Zero), `dijkstra-heap`, `astar-manhattan`(1,1), `astar-wall`(1,1), `astar-wall-heap`, `astar-wall-dense`는 배수 1. `wastar2-wall`(1,2)은 2, `greedy-wall`(0,1)은 `Double.POSITIVE_INFINITY`.
- [ ] **Step 5: 통과 확인** — `./gradlew test`. 기준값이 다르면 이웃 순서나 동점 규칙이 어긋난 것이다. 기준값을 고치지 않는다.
- [ ] **Step 6: Commit** — `feat(v2): Dijkstra, A*, Weighted A*, Greedy`

---

### Task 5: 양방향 BFS

**Files:**
- Create: `v2/src/main/java/minotaur/solver/BidirectionalBfs.java`
- Modify: `Solvers.java` (`bidirectional`, 배수 1), `GoldenCountTest.java`

**Interfaces — Produces:** `BidirectionalBfs(IntFunction<StateTable> table)`

동작: 정방향 시작은 시작 상태, 역방향 시작은 `t = X, m ≠ X`인 모든 상태. 시작 칸이 `X`면 바로 1수. 매번 **작은 층(같으면 정방향)을 통째로** 확장하고, 새 층에 반대편이 본 상태가 있으면 길이 `df + db + 1`로 끝낸다. 역방향 전이 `(t, m) → (t0, m0)`: `m`에서 맨해튼 거리 2 이내이고 `nextMinotaur(m0, t) == m`인 `m0`마다, `t`와 통하는 `t0`(대기 포함) 중 `t0 ≠ m0`. 어느 층이 비면 해 없음. `expanded`는 두 방향에서 펼친 상태의 합, `peakOpen`은 두 층 크기 합의 최댓값.

- [ ] **Step 1: 실패하는 테스트** — `GoldenCountTest`에 `bidirectional`의 `expanded`: `8,6→213`, `8,19→111`, `16,11→304`, `16,20→453`, `32,64→951`, `32,70→2378`. 길이는 Task 3의 값과 같다.
- [ ] **Step 2: 실패 확인** — `./gradlew test --tests '*GoldenCountTest'`
- [ ] **Step 3: 구현과 등록** — `NodeStore` 두 개와 표 두 개. 경로는 정방향 조각과 역방향 조각(역방향의 부모는 출구 쪽)을 잇는다.
- [ ] **Step 4: 통과 확인** — `./gradlew test`
- [ ] **Step 5: Commit** — `feat(v2): 양방향 BFS`

---

### Task 6: 비트 병렬 BFS

**Files:**
- Create: `v2/src/main/java/minotaur/solver/BitParallelBfs.java`
- Modify: `Solvers.java` (`bit-parallel`, 배수 1), `GoldenCountTest.java`

**Interfaces — Produces:** `BitParallelBfs()`

동작: `Z = (N+63)/64`개의 `long`이 테세우스 칸 집합이다. `m`마다 `visited`, 현재 층, 다음 층을 필요할 때 할당한다. 층의 활성 `m` 중 하나라도 `X` 비트가 있으면 끝. 아니면 활성 `m`마다 ① 집합을 네 방향 통로 마스크로 걸러 `±1`, `±W` 비트 이동해 원래 집합(대기)과 OR ② `m`을 처음 만나면 모든 `t`의 `nextMinotaur(m, t)`를 계산해 다음 위치 `k ≠ t`별 마스크(최대 13개)를 만들고 `setup += N` ③ `k`마다 AND해 `visited`를 뺀 새 비트를 다음 층에 OR. 비트 이동은 워드 경계를 넘는다(`W ≥ 64` 포함, 이동량 `W & 63 == 0`일 때 `>>> 64` 금지).
경로: 층마다 (m, 워드 번호, 새 비트)를 늘어나는 배열에 남기고, 끝난 뒤 마지막 층의 `(X, m)`에서 앞 층의 선행 상태(Task 5의 역방향 전이와 같은 규칙)를 찾아 거슬러 간다. `m`이 여럿이면 번호가 작은 것을 고른다.
통계: `expanded`는 목표 층 이전 모든 층의 상태 수, `generated`는 새로 켠 비트 수(시작 포함), `peakOpen`은 가장 큰 층의 상태 수.

- [ ] **Step 1: 실패하는 테스트** — `GoldenCountTest`에 추가:

```java
@Test void bitParallelCoversSameStates() {
    // 시드 0~299 (SolverContractTest의 퍼즐): 못 푸는 퍼즐은 bit-parallel.expanded == bfs-hash.expanded,
    // 푸는 퍼즐은 bit-parallel.expanded <= bfs-hash.expanded, setup은 N의 배수
}
@Test void wordBoundaryWidths() { /* W = 63, 64, 65, 128, H = 4, 시드 0~29: bfs-hash와 길이가 같다 */ }
```

- [ ] **Step 2: 실패 확인** — `./gradlew test --tests '*GoldenCountTest'`
- [ ] **Step 3: 구현과 등록**
- [ ] **Step 4: 통과 확인** — `./gradlew test`. 이 시점에 `Solvers.ALL`은 스펙의 12개다.
- [ ] **Step 5: Commit** — `feat(v2): 비트 병렬 BFS`

---

### Task 7: 측정용 미로 목록과 탐색량

**Files:**
- Create: `v2/src/bench/java/minotaur/bench/{Corpus,CountRunner}.java`, `v2/corpus.csv`, `v2/results/counts.csv`
- Modify: `v2/build.gradle`
- Test: `v2/src/test/java/minotaur/bench/CorpusTest.java`

**Interfaces — Produces:**
- `final class Corpus { record Case(String group, int size, long seed) { Puzzle puzzle() } static List<Case> build(int[] sizes, int perGroup, long seedCap); static void write(Path, List<Case>); static List<Case> read(Path); static void main(String[]) }`
- `corpus.csv` 헤더 `group,size,seed`, 크기·무리(`hard`, `easy`, `unsolvable`)·시드 순, 줄바꿈 `\n`.
- `counts.csv` 헤더 `solver,group,size,seed,moves,expanded,generated,peakOpen,setup`. `moves`는 수의 개수, 해가 없으면 빈칸.
- Gradle 작업 `corpus`, `counts`(`-Psolvers=이름,이름`으로 일부만). 작업 디렉터리는 `v2/`, 힙 4g.

분류(`W`는 크기, `d`는 `WallDistance`, `len`은 최단 수): `unsolvable`은 해 없음. `hard`는 `d ≥ W/2`이고 `2*len ≥ 3*d`. `easy`는 `d ≥ W/2`이고 `len == d`. 나머지는 버린다. braid 0.1, 시드 0부터 훑어 앞에서부터 채운다.

- [ ] **Step 1: 실패하는 테스트**

```java
@Test void firstHardSeeds() { // spike와 같은 시드
    var hard = Corpus.build(new int[]{8, 16, 32}, 2, 50_000).stream().filter(c -> c.group().equals("hard")).toList();
    assertEquals(List.of(6L, 19L, 11L, 20L, 64L, 70L), hard.stream().map(Corpus.Case::seed).toList());
}
@Test void failsLoudlyWhenCapReached() { assertThrows(IllegalStateException.class, () -> Corpus.build(new int[]{16}, 10, 20)); } // 메시지에 크기와 부족한 무리
@Test void roundTrip(@TempDir Path dir) { /* write 후 read가 같다 */ }
@Test void committedCorpusIsComplete() { /* corpus.csv: 크기 8, 16, 32, 64 × 세 무리 × 10개 = 120줄, 무리 조건을 다시 검사 */ }
```

- [ ] **Step 2: 실패 확인** — `./gradlew test --tests '*CorpusTest'`
- [ ] **Step 3: 구현**
- [ ] **Step 4: 생성** — `./gradlew corpus`가 `corpus.csv`를 쓴다(크기 8, 16, 32, 64, 무리당 10개, 한도 50,000). 이어서 `./gradlew counts`.
- [ ] **Step 5: 통과와 재현 확인** — `./gradlew test`. `cp results/counts.csv /tmp/c && ./gradlew counts && cmp /tmp/c results/counts.csv`가 차이 없음. `counts.csv`는 1,441줄(헤더 + 12 × 120).
- [ ] **Step 6: Commit** — `feat(v2): 측정용 미로 목록과 탐색량`

---

### Task 8: 시간·할당량 측정과 README

**Files:**
- Create: `v2/src/bench/java/minotaur/bench/{SolveBenchmark,BenchMain}.java`, `v2/README.md`, `v2/results/{jmh.json,jmh-v1.json,env.txt}`
- Modify: `v2/build.gradle`, 루트 `README.md`(`## v2` 제목과 `v2/README.md` 링크 한 줄)

**Interfaces — Consumes:** `Solvers.select`, `Corpus.read`, `V1Bfs`

- `SolveBenchmark`: `@Param solver, group, size`. `@Setup(Level.Trial)`에서 `corpus.csv`의 해당 10개를 만든다. 해당하는 미로가 10개가 아니면 예외. `@Benchmark @OperationsPerInvocation(10)`이 10개를 모두 풀어 `Blackhole`에 넣는다. `solver`가 `v1-bfs`면 `V1Bfs`.
- `BenchMain`: `AverageTime`, 마이크로초, fork 3, 워밍업 3×1초, 측정 5×1초, `GCProfiler`, `jvmArgs("-Xms4g", "-Xmx4g")`. `Solvers.select(solvers)` × 크기 8, 16, 32, 64 → `results/jmh.json`. `v1-bfs` × 8, 16, 32 → `results/jmh-v1.json`. 먼저 `env.txt`에 JVM(`java.vm.version`), OS, CPU(`PROCESSOR_IDENTIFIER`, 없으면 `unknown`), 논리 코어 수를 쓴다.
- Gradle 작업 `jmh`: `-Psolvers=`(일부만, v1 생략), `-Pquick`(fork 1, 워밍업·측정 1×100ms, 결과는 `build/jmh-quick.json`, `results/`를 건드리지 않음).

- [ ] **Step 1: 구현**
- [ ] **Step 2: 빠른 확인** — `./gradlew jmh -Pquick -Psolvers=bfs-hash,astar-wall`이 끝나고 `build/jmh-quick.json`에 24개 조합과 `gc.alloc.rate.norm`이 있다. `./gradlew jmh -Pquick -Psolvers=nope`는 이름 목록과 함께 실패한다.
- [ ] **Step 3: README** — 무엇을 재는지, `test`/`corpus`/`counts`/`jmh` 실행법, **알고리즘 추가하는 법**(새 휴리스틱과 새 뼈대 각각 예제), 12개 설정 표, 스펙 8절의 해석 규칙, v1과의 차이. 측정하지 않은 성능 주장은 쓰지 않는다.
- [ ] **Step 4: 전체 측정** — 다른 작업이 없는 상태에서 `./gradlew jmh`(약 70분, 백그라운드 실행). 끝나면 `jmh.json` 144개, `jmh-v1.json` 9개 조합 확인.
- [ ] **Step 5: 전체 확인** — `./gradlew clean test` 통과, `git status`에 v1 변경이 루트 `README.md`뿐인지 확인.
- [ ] **Step 6: Commit** — `feat(v2): JMH 측정과 README`. 측정 결과의 해석은 이 계획의 범위가 아니다. 블로그 글을 시작할 때 다룬다.
