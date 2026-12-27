package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int SIZE = WIDTH * HEIGHT;
    private static final int[] DX = {-1, -1, -1, 0, 0, 1, 1, 1};
    private static final int[] DY = {-1, 0, 1, -1, 1, -1, 0, 1};

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int sx = attackUnit.getxCoordinate();
        int sy = attackUnit.getyCoordinate();
        int tx = targetUnit.getxCoordinate();
        int ty = targetUnit.getyCoordinate();
        if (!inside(sx, sy) || !inside(tx, ty)) {
            return new ArrayList<>();
        }

        int start = index(sx, sy);
        int target = index(tx, ty);
        boolean[] blocked = new boolean[SIZE];
        for (Unit unit : existingUnitList) {
            int x = unit.getxCoordinate();
            int y = unit.getyCoordinate();
            if (unit.isAlive() && inside(x, y)) {
                blocked[index(x, y)] = true;
            }
        }
        blocked[start] = false;
        blocked[target] = false;

        // Кратчайший путь без обхода: диагональ, затем прямые шаги.
        // Если он свободен, его длина равна нижней оценке max(|dx|, |dy|).
        List<Edge> direct = directPath(sx, sy, tx, ty, blocked);
        if (!direct.isEmpty()) {
            return direct;
        }

        // BFS: каждая клетка добавляется в очередь максимум один раз.
        int[] parent = new int[SIZE];
        Arrays.fill(parent, -1);
        int[] queue = new int[SIZE];
        int head = 0;
        int tail = 0;
        parent[start] = start;
        queue[tail++] = start;
        while (head < tail) {
            int current = queue[head++];
            int x = current / HEIGHT;
            int y = current % HEIGHT;
            for (int direction = 0; direction < DX.length; direction++) {
                int nx = x + DX[direction];
                int ny = y + DY[direction];
                if (!inside(nx, ny)) {
                    continue;
                }
                int next = index(nx, ny);
                if (blocked[next] || parent[next] != -1) {
                    continue;
                }
                parent[next] = current;
                if (next == target) {
                    return restore(parent, start, target);
                }
                queue[tail++] = next;
            }
        }
        return new ArrayList<>();
    }

    private static List<Edge> directPath(int x, int y, int tx, int ty, boolean[] blocked) {
        List<Edge> result = new ArrayList<>();
        result.add(new Edge(x, y));
        while (x != tx || y != ty) {
            x += Integer.compare(tx, x);
            y += Integer.compare(ty, y);
            if (blocked[index(x, y)]) {
                return Collections.emptyList();
            }
            result.add(new Edge(x, y));
        }
        return result;
    }

    private static List<Edge> restore(int[] parent, int start, int target) {
        List<Edge> result = new ArrayList<>();
        for (int cell = target; ; cell = parent[cell]) {
            result.add(new Edge(cell / HEIGHT, cell % HEIGHT));
            if (cell == start) {
                break;
            }
        }
        Collections.reverse(result);
        return result;
    }

    private static int index(int x, int y) {
        return x * HEIGHT + y;
    }

    private static boolean inside(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }
}
