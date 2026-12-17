package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {

    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;

    /** Соседи по 8 направлениям: диагональное движение разрешено, шаг стоит 1. */
    private static final int[] DX = {-1, 0, 1, -1, 1, -1, 0, 1};
    private static final int[] DY = {-1, -1, -1, 0, 0, 1, 1, 1};

    /**
     * Поиск кратчайшего пути в два этапа.
     *
     * <p>1) Поиск в ширину (BFS) от цели по свободным клеткам считает для каждой клетки
     * число шагов до цели. Все шаги, включая диагональные, стоят 1, поэтому приоритетная
     * очередь не нужна. Препятствия: клетки живых юнитов, кроме самого атакующего и
     * цели (клетка цели — конечная точка маршрута, в неё входить можно).
     *
     * <p>2) Путь строится от атакующего: на каждом шаге из соседей, которые на 1 ближе к
     * цели, берётся тот, что ближе к ней по прямой. Длина пути при этом остаётся
     * кратчайшей, а среди равных по длине путей выбирается самый прямой
     *
     * <p>Сложность: O(WIDTH * HEIGHT) по времени и памяти, что лучше требуемой
     * O(WIDTH * HEIGHT * log(WIDTH * HEIGHT)).
     *
     * @return клетки пути от атакующего до цели включительно или пустой список, если пути нет
     */
    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        if (attackUnit == null || targetUnit == null) {
            return new ArrayList<>();
        }
        int startX = attackUnit.getxCoordinate();
        int startY = attackUnit.getyCoordinate();
        int targetX = targetUnit.getxCoordinate();
        int targetY = targetUnit.getyCoordinate();
        if (!isInside(startX, startY) || !isInside(targetX, targetY)) {
            return new ArrayList<>();
        }

        boolean[][] blocked = buildObstacles(attackUnit, targetUnit, existingUnitList);
        int[][] distance = distancesToTarget(blocked, targetX, targetY);
        if (distance[startX][startY] < 0) {
            return new ArrayList<>();
        }
        return walkToTarget(distance, startX, startY, targetX, targetY);
    }

    /** BFS от цели: число шагов до цели для каждой достижимой клетки, -1 для остальных. */
    private int[][] distancesToTarget(boolean[][] blocked, int targetX, int targetY) {
        int[][] distance = new int[WIDTH][HEIGHT];
        for (int[] column : distance) {
            Arrays.fill(column, -1);
        }
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] {targetX, targetY});
        distance[targetX][targetY] = 0;

        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int d = 0; d < DX.length; d++) {
                int nx = cell[0] + DX[d];
                int ny = cell[1] + DY[d];
                if (isInside(nx, ny) && distance[nx][ny] < 0 && !blocked[nx][ny]) {
                    distance[nx][ny] = distance[cell[0]][cell[1]] + 1;
                    queue.add(new int[] {nx, ny});
                }
            }
        }
        return distance;
    }

    /** Путь от старта: каждый шаг на 1 ближе к цели, из равных — ближайший к ней по прямой. */
    private List<Edge> walkToTarget(int[][] distance, int startX, int startY, int targetX, int targetY) {
        List<Edge> path = new ArrayList<>();
        int x = startX;
        int y = startY;
        path.add(new Edge(x, y));
        while (x != targetX || y != targetY) {
            int nextX = x;
            int nextY = y;
            long bestSquare = Long.MAX_VALUE;
            for (int d = 0; d < DX.length; d++) {
                int nx = x + DX[d];
                int ny = y + DY[d];
                if (!isInside(nx, ny) || distance[nx][ny] != distance[x][y] - 1) {
                    continue;
                }
                long dxToTarget = targetX - nx;
                long dyToTarget = targetY - ny;
                long square = dxToTarget * dxToTarget + dyToTarget * dyToTarget;
                if (square < bestSquare) {
                    bestSquare = square;
                    nextX = nx;
                    nextY = ny;
                }
            }
            x = nextX;
            y = nextY;
            path.add(new Edge(x, y));
        }
        return path;
    }

    /** Занятые клетки: живые юниты, кроме атакующего и цели. */
    private boolean[][] buildObstacles(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        boolean[][] blocked = new boolean[WIDTH][HEIGHT];
        if (existingUnitList == null) {
            return blocked;
        }
        for (Unit unit : existingUnitList) {
            if (unit == null || !unit.isAlive() || unit == attackUnit || unit == targetUnit) {
                continue;
            }
            int x = unit.getxCoordinate();
            int y = unit.getyCoordinate();
            if (isInside(x, y)) {
                blocked[x][y] = true;
            }
        }
        return blocked;
    }

    private boolean isInside(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }
}
