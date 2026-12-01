package minotaur.bench;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import minotaur.solver.Solvers;

/** 무엇을 어떤 조건에서 재는가. JMH에 의존하지 않아 테스트할 수 있다. */
public final class BenchPlan {

    public static final String V1 = "v1-bfs";
    public static final String HEAP = "2g";

    /** 한 연산(미로 10개)이 반복 시간 1초를 넘지 않게 하는 크기 한도. 탐색량은 counts.csv에 모두 있다. */
    private static final Map<String, Integer> MAX_SIZE = Map.of(V1, 32, "bidirectional-alternate", 16);

    /** 솔버 하나를 재서 {@code file}에 결과를 쓴다. */
    public interface Measurement {
        void run(String solver, List<String> mazes, Path file) throws Exception;
    }

    private BenchPlan() {}

    /** 솔버 → 잴 미로 무리. 이름이 비면 등록된 모든 솔버와 v1. */
    public static Map<String, List<String>> of(String names, List<Corpus.Case> corpus) {
        List<String> known = new ArrayList<>(Solvers.ALL.stream().map(Solvers.Entry::name).toList());
        known.add(V1);
        Map<String, List<String>> plan = new LinkedHashMap<>();
        for (String name : names == null || names.isBlank() ? known : List.of(names.split(",", -1))) {
            String solver = name.strip();
            if (!known.contains(solver)) {
                throw new IllegalArgumentException("없는 솔버: " + solver + ". 쓸 수 있는 이름: " + known);
            }
            int limit = MAX_SIZE.getOrDefault(solver, Integer.MAX_VALUE);
            plan.put(solver, corpus.stream().filter(c -> c.size() <= limit).map(BenchPlan::key).distinct().toList());
        }
        return plan;
    }

    /** 무리와 크기. 예: hard-64 */
    public static String key(Corpus.Case c) {
        return c.group() + "-" + c.size();
    }

    /** 솔버마다 {@code tmp}에 쓰고 끝난 것만 {@code out}으로 옮긴다. 중간에 멈춰도 끝난 결과는 남는다. */
    public static void run(Map<String, List<String>> plan, Path tmp, Path out, Measurement m) throws Exception {
        Files.createDirectories(tmp);
        Files.createDirectories(out);
        for (var e : plan.entrySet()) {
            Path file = tmp.resolve(e.getKey() + ".json");
            String env = environment();
            m.run(e.getKey(), e.getValue(), file);
            Files.move(file, out.resolve(e.getKey() + ".json"), StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(out.resolve(e.getKey() + ".env.txt"), env);
        }
    }

    public static String[] jvmArgs() {
        return new String[]{"-Xms" + HEAP, "-Xmx" + HEAP, "-XX:+UseG1GC"};
    }

    public static String environment() {
        var os = (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        String dirty = exec("git", "status", "--porcelain", "-uno").isEmpty() ? "" : " (수정됨)";
        return String.join("\n",
                "jvm: " + System.getProperty("java.vm.name") + " " + System.getProperty("java.vm.version"),
                "os: " + System.getProperty("os.name") + " " + System.getProperty("os.version"),
                "cpu: " + cpu(),
                "cores: " + Runtime.getRuntime().availableProcessors(),
                "ram: " + (os.getTotalMemorySize() >> 30) + "GB",
                "gc: G1",
                "heap: " + HEAP,
                "commit: " + exec("git", "rev-parse", "--short", "HEAD") + dirty,
                "jmh: fork 3, warmup 3x1s, measurement 5x1s", "");
    }

    private static String cpu() {
        String reg = exec("reg", "query", "HKLM\\HARDWARE\\DESCRIPTION\\System\\CentralProcessor\\0",
                "/v", "ProcessorNameString");
        int at = reg.indexOf("REG_SZ");
        if (at >= 0) return reg.substring(at + 6).strip();
        return System.getenv().getOrDefault("PROCESSOR_IDENTIFIER", "unknown");
    }

    /** 명령의 표준 출력. 실행할 수 없으면 빈 문자열. */
    private static String exec(String... command) {
        try {
            Process p = new ProcessBuilder(command).redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes());
            return p.waitFor() == 0 ? out.strip() : "";
        } catch (IOException e) {
            return "";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "";
        }
    }
}
