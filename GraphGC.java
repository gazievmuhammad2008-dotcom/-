import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class GraphGC {
    static final class Node {
        final int id;
        final List<Node> edges = new ArrayList<>();

        Node(int id) {
            this.id = id;
        }
    }

    static final class Frame {
        final Node node;
        int next;

        Frame(Node node) {
            this.node = node;
        }
    }

    static List<Integer> findCycle(Node[] heap) {
        final int WHITE = 0, GRAY = 1, BLACK = 2;
        int[] color = new int[heap.length];
        ArrayDeque<Frame> path = new ArrayDeque<>();
        for (Node start : heap) {
            if (start == null || color[start.id] != WHITE) continue;
            color[start.id] = GRAY;
            path.addLast(new Frame(start));
            while (!path.isEmpty()) {
                Frame frame = path.getLast();
                if (frame.next == frame.node.edges.size()) {
                    color[frame.node.id] = BLACK;
                    path.removeLast();
                    continue;
                }
                Node to = frame.node.edges.get(frame.next++);
                if (color[to.id] == GRAY) {
                    List<Integer> cycle = new ArrayList<>();
                    for (Frame step : path) {
                        if (step.node == to || !cycle.isEmpty()) {
                            cycle.add(step.node.id);
                        }
                    }
                    cycle.add(to.id);
                    return cycle;
                }
                if (color[to.id] == WHITE) {
                    color[to.id] = GRAY;
                    path.addLast(new Frame(to));
                }
            }
        }
        return List.of();
    }

    static List<Integer> collect(Node[] heap, int[] roots) {
        boolean[] marked = new boolean[heap.length];
        ArrayDeque<Node> stack = new ArrayDeque<>();
        for (int root : roots) {
            if (!marked[root]) {
                marked[root] = true;
                stack.push(heap[root]);
            }
        }
        while (!stack.isEmpty()) {
            Node node = stack.pop();
            for (Node to : node.edges) {
                if (!marked[to.id]) {
                    marked[to.id] = true;
                    stack.push(to);
                }
            }
        }

        List<Integer> removed = new ArrayList<>();
        for (int id = 0; id < heap.length; id++) {
            if (heap[id] != null && !marked[id]) {
                removed.add(id);
                heap[id] = null;
            }
        }
        return removed;
    }

    static int readInt(Scanner input) {
        if (!input.hasNextInt()) {
            throw new IllegalArgumentException("expected an integer");
        }
        return input.nextInt();
    }

    static int readId(Scanner input, int n) {
        int id = readInt(input);
        if (id < 0 || id >= n) {
            throw new IllegalArgumentException("node id out of range");
        }
        return id;
    }

    static void line(StringBuilder out, String label,
                     List<Integer> values) {
        out.append(label);
        if (values.isEmpty()) out.append(" -");
        for (int id : values) out.append(' ').append(id);
        out.append('\n');
    }

    static String run(Scanner input) {
        int n = readInt(input);
        int m = readInt(input);
        int k = readInt(input);
        if (n < 0 || m < 0 || k < 0) {
            throw new IllegalArgumentException("negative count");
        }
        Node[] heap = new Node[n];
        for (int id = 0; id < n; id++) heap[id] = new Node(id);
        int[] roots = new int[k];
        for (int i = 0; i < k; i++) roots[i] = readId(input, n);
        for (int i = 0; i < m; i++) {
            int from = readId(input, n);
            int to = readId(input, n);
            heap[from].edges.add(heap[to]);
        }
        if (input.hasNext()) {
            throw new IllegalArgumentException("unexpected data");
        }

        StringBuilder out = new StringBuilder();
        line(out, "cycle_before:", findCycle(heap));
        line(out, "removed:", collect(heap, roots));
        List<Integer> kept = new ArrayList<>();
        for (Node node : heap) {
            if (node != null) kept.add(node.id);
        }
        line(out, "kept:", kept);
        line(out, "cycle_after:", findCycle(heap));
        line(out, "removed_again:", collect(heap, roots));
        return out.toString();
    }

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            System.out.print(run(input));
        } catch (IllegalArgumentException error) {
            System.err.println("error: " + error.getMessage());
            System.exit(1);
        }
    }
}
