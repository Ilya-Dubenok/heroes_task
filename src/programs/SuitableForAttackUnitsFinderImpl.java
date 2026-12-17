package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    /**
     * Юнит доступен для атаки, если клетка между ним и атакующим свободна, то есть в
     * соседней по оси x клетке той же строки (та же y) нет другого живого юнита его армии.
     *
     * <p>Левая армия (x = 0..2) атакуется справа, значит, закрывать её юнита может только
     * юнит в клетке x + 1. Правая армия (x = 24..26) атакуется слева, закрывающий юнит
     * стоит в клетке x - 1. Юниты на переднем крае (x = 2 или x = 24) никем не закрыты.
     *
     * <p>Сложность: один проход для занятых клеток и один для отбора, O(n) при трёх
     * слоях (хеш-множество с O(1) на операцию).
     */
    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        List<Unit> suitable = new ArrayList<>();
        if (unitsByRow == null) {
            return suitable;
        }

        Set<Long> occupied = new HashSet<>();
        for (List<Unit> row : unitsByRow) {
            if (row == null) {
                continue;
            }
            for (Unit unit : row) {
                if (isTarget(unit)) {
                    occupied.add(cellKey(unit.getxCoordinate(), unit.getyCoordinate()));
                }
            }
        }

        int blockerOffset = isLeftArmyTarget ? 1 : -1;
        for (List<Unit> row : unitsByRow) {
            if (row == null) {
                continue;
            }
            for (Unit unit : row) {
                if (!isTarget(unit)) {
                    continue;
                }
                long blockerCell = cellKey(unit.getxCoordinate() + blockerOffset, unit.getyCoordinate());
                if (!occupied.contains(blockerCell)) {
                    suitable.add(unit);
                }
            }
        }
        return suitable;
    }

    private boolean isTarget(Unit unit) {
        return unit != null && unit.isAlive();
    }

  /**
   * Приведение двух координат к одному числу для хранения в Set
   */
    private long cellKey(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }
}
