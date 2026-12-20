import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

public class GraphGCTest {
    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    static String run(String text) {
        try (Scanner input = new Scanner(text)) {
            return GraphGC.run(input);
        }
    }

    static List<Integer> values(String line, String label) {
        check(line.startsWith(label + " "), line);
        String data = line.substring(label.length() + 1);
        if (data.equals("-")) return List.of();
        return Arrays.stream(data.split(" ")).map(Integer::valueOf).toList();
    }

    static void checkCycle(List<Integer> path, boolean expected,
                           boolean[][] edges, boolean[] allowed) {
        check(!path.isEmpty() == expected, "cycle existence");
        if (path.isEmpty()) return;
        check(path.size() >= 2 && path.getFirst().equals(path.getLast()), "open path");
        for (int i = 1; i < path.size(); i++) {
            int from = path.get(i - 1), to = path.get(i);
            check(allowed[from] && allowed[to] && edges[from][to], "invalid edge");
        }
    }

    static void randomCase(Random rng) {
        int n = 1 + rng.nextInt(10);
        boolean[][] edge = new boolean[n][n];
        boolean[][] reach = new boolean[n][n];
        StringBuilder pairs = new StringBuilder();
        int m = 0;
        for (int u = 0; u < n; u++) {
            for (int v = 0; v < n; v++) {
                if (rng.nextDouble() < 0.17) {
                    edge[u][v] = reach[u][v] = true;
                    pairs.append(u).append(' ').append(v).append('\n');
                    m++;
                }
            }
        }
        List<Integer> roots = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (rng.nextDouble() < 0.25) roots.add(i);
        }
        StringBuilder input = new StringBuilder();
        input.append(n).append(' ').append(m).append(' ').append(roots.size()).append('\n');
        for (int id : roots) input.append(id).append(' ');
        input.append('\n').append(pairs);

        // Независимый эталон: пути положительной длины между всеми парами.
        for (int k = 0; k < n; k++)
            for (int u = 0; u < n; u++)
                for (int v = 0; v < n; v++)
                    reach[u][v] |= reach[u][k] && reach[k][v];

        boolean[] live = new boolean[n], all = new boolean[n];
        Arrays.fill(all, true);
        for (int root : roots) {
            live[root] = true;
            for (int v = 0; v < n; v++) live[v] |= reach[root][v];
        }
        List<Integer> kept = new ArrayList<>(), removed = new ArrayList<>();
        boolean before = false, after = false;
        for (int i = 0; i < n; i++) {
            if (live[i]) kept.add(i);
            else removed.add(i);
            before |= reach[i][i];
            after |= live[i] && reach[i][i];
        }
        String[] result = run(input.toString()).lines().toArray(String[]::new);
        check(result.length == 5, "output format");
        checkCycle(values(result[0], "cycle_before:"), before, edge, all);
        check(values(result[1], "removed:").equals(removed), "removed");
        check(values(result[2], "kept:").equals(kept), "kept");
        checkCycle(values(result[3], "cycle_after:"), after, edge, live);
        check(values(result[4], "removed_again:").isEmpty(), "second collection");
    }

    static void changingRoots() {
        GraphGC.Node[] heap = new GraphGC.Node[6];
        for (int i = 0; i < heap.length; i++) heap[i] = new GraphGC.Node(i);
        int[][] edges = {{0,1},{1,2},{2,1},{3,4},{4,3},{4,5}};
        for (int[] pair : edges) heap[pair[0]].edges.add(heap[pair[1]]);
        check(GraphGC.collect(heap, new int[]{0,3}).isEmpty(), "both roots");
        check(GraphGC.collect(heap, new int[]{0}).equals(List.of(3,4,5)), "root 0");
        check(heap[3] == null && heap[4] == null && heap[5] == null, "empty slots");
        check(GraphGC.collect(heap, new int[]{}).equals(List.of(0,1,2)), "no roots");
        check(Arrays.stream(heap).allMatch(node -> node == null), "empty heap");
    }

    static void longChain() {
        int n = 20_000;
        StringBuilder data = new StringBuilder(n + " " + (n - 1) + " 1\n0\n");
        for (int i = 1; i < n; i++) data.append(i - 1).append(' ').append(i).append('\n');
        String[] lines = run(data.toString()).lines().toArray(String[]::new);
        check(lines.length == 5, "long chain output");
        List<Integer> kept = values(lines[2], "kept:");
        check(kept.size() == n, "chain size");
        for (int i = 0; i < n; i++) check(kept.get(i) == i, "chain member");
        check(lines[0].equals("cycle_before: -") && lines[3].equals("cycle_after: -"), "chain cycle");
        check(lines[1].equals("removed: -") && lines[4].equals("removed_again: -"), "chain removed");
    }

    public static void main(String[] args) throws Exception {
        try (var files = Files.list(Path.of("examples"))) {
            var inputs = files.filter(p -> p.toString().endsWith(".in")).sorted().toList();
            check(inputs.size() == 9, "expected nine fixtures");
            for (Path file : inputs) {
                Path expected = Path.of(file.toString().replace(".in", ".out"));
                check(run(Files.readString(file)).lines().toList()
                        .equals(Files.readAllLines(expected)), file.toString());
            }
        }
        Random rng = new Random(42);
        for (int i = 0; i < 100; i++) randomCase(rng);
        changingRoots();
        longChain();
        String[][] invalid = {
            {"2 1 1 0 0 2", "node id out of range"}, {"1 1 0 0", "expected an integer"},
            {"-1 0 0", "negative count"}, {"1 0 0 1", "unexpected data"}
        };
        for (String[] test : invalid) {
            try {
                run(test[0]);
                throw new AssertionError("invalid input accepted");
            } catch (IllegalArgumentException ex) {
                check(ex.getMessage().equals(test[1]), "error message");
            }
        }
        System.out.println("OK: 9 examples, 100 random graphs, changing roots, 20000 nodes, 4 errors");
    }
}
