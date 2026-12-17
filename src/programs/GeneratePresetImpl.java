package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class GeneratePresetImpl implements GeneratePreset {

    /** Максимум юнитов одного типа в армии. */
    private static final int MAX_UNITS_PER_TYPE = 11;

    /** Тип лучников: их ставят в тыловую (левую) колонку. */
    private static final String ARCHER_TYPE = "Archer";

    /** Колонки поля, отведённые под армию компьютера (x = 0..2), строки y = 0..20. */
    private static final int ARMY_COLUMNS = 3;
    private static final int FIELD_HEIGHT = 21;

    /**
     * Жадный алгоритм: типы юнитов сортируются по эффективности (атака/стоимость,
     * при равенстве — здоровье/стоимость), затем армия набирается от самого
     * эффективного типа к менее эффективным: каждого типа берётся максимум
     * {@link #MAX_UNITS_PER_TYPE}, пока хватает очков.
     *
     * <p>Сложность: сортировка O(n log n) + набор O(n * m), где n — число типов
     * юнитов, m — максимальное число юнитов в армии. Итого O(n * m).
     */
    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        Army army = new Army();
        List<Unit> selected = new ArrayList<>();
        army.setUnits(selected);

        if (unitList == null || unitList.isEmpty() || maxPoints <= 0) {
            army.setPoints(0);
            return army;
        }

        List<Unit> candidates = new ArrayList<>();
        for (Unit unit : unitList) {
            if (unit != null && unit.getCost() > 0) {
                candidates.add(unit);
            }
        }
        candidates.sort(byEfficiencyDesc());

        List<List<Unit>> groups = new ArrayList<>();
        int pointsLeft = maxPoints;
        for (Unit template : candidates) {
            int cost = template.getCost();
            int count = Math.min(MAX_UNITS_PER_TYPE, pointsLeft / cost);
            if (count == 0) {
                continue;
            }
            List<Unit> group = new ArrayList<>(count);
            for (int i = 1; i <= count; i++) {
                Unit unit = copyOf(template, i);
                group.add(unit);
                selected.add(unit);
            }
            groups.add(group);
            pointsLeft -= count * cost;
        }

        placeOnField(groups);
        army.setPoints(maxPoints - pointsLeft);
        return army;
    }

    /**
     * Расставляет армию от тыла к фронту. Лучники занимают клетки с самой левой
     * (тыловой) колонки, не мешая остальным. Остальные типы занимают клетки с
     * фронтовой колонки (правой) в порядке убывания атаки, при равной атаке —
     * здоровья, чтобы самые сильные ходили первыми и не упирались в своих.
     *
     * <p>Юниты одного типа одинаковы, поэтому сортируются не юниты, а группы
     * типов: O(n log n), раскладка по клеткам — O(n * m).
     */
    private void placeOnField(List<List<Unit>> groups) {
        List<List<Unit>> archers = new ArrayList<>();
        List<List<Unit>> fighters = new ArrayList<>();
        for (List<Unit> group : groups) {
            if (isArcher(group.get(0))) {
                archers.add(group);
            } else {
                fighters.add(group);
            }
        }
        fighters.sort(byAttackThenHealthDesc());

        int backCell = 0;
        for (List<Unit> group : archers) {
            for (Unit unit : group) {
                placeInCell(unit, backCell++);
            }
        }

        int frontCell = ARMY_COLUMNS * FIELD_HEIGHT - 1;
        for (List<Unit> group : fighters) {
            for (Unit unit : group) {
                placeInCell(unit, frontCell--);
            }
        }
    }

    /**
     * Клетки нумеруются колонками: 0 — левая колонка, верхняя строка; номер растёт
     * сверху вниз, затем к следующей колонке.
     */
    private void placeInCell(Unit unit, int cell) {
        int cells = ARMY_COLUMNS * FIELD_HEIGHT;
        int normalized = Math.floorMod(cell, cells);
        unit.setxCoordinate(normalized / FIELD_HEIGHT);
        unit.setyCoordinate(normalized % FIELD_HEIGHT);
    }

    /** Группы типов: по убыванию атаки, при равенстве — по убыванию здоровья. */
    private Comparator<List<Unit>> byAttackThenHealthDesc() {
        return (a, b) -> {
            Unit first = a.get(0);
            Unit second = b.get(0);
            int byAttack = Integer.compare(second.getBaseAttack(), first.getBaseAttack());
            if (byAttack != 0) {
                return byAttack;
            }
            return Integer.compare(second.getHealth(), first.getHealth());
        };
    }

    private boolean isArcher(Unit unit) {
        return ARCHER_TYPE.equalsIgnoreCase(unit.getUnitType());
    }

    /**
     * Сравнение без деления (перекрёстным умножением, в long): сначала по
     * атака/стоимость, затем по здоровье/стоимость, оба по убыванию.
     */
    private Comparator<Unit> byEfficiencyDesc() {
        return (a, b) -> {
            long attackA = (long) a.getBaseAttack() * b.getCost();
            long attackB = (long) b.getBaseAttack() * a.getCost();
            int byAttack = Long.compare(attackB, attackA);
            if (byAttack != 0) {
                return byAttack;
            }
            long healthA = (long) a.getHealth() * b.getCost();
            long healthB = (long) b.getHealth() * a.getCost();
            return Long.compare(healthB, healthA);
        };
    }

    /** Создаёт отдельный экземпляр юнита с уникальным именем; клетка задаётся позже. */
    private Unit copyOf(Unit template, int number) {
        Unit unit = new Unit(
                template.getUnitType() + " " + number,
                template.getUnitType(),
                template.getHealth(),
                template.getBaseAttack(),
                template.getCost(),
                template.getAttackType(),
                template.getAttackBonuses(),
                template.getDefenceBonuses(),
                0,
                0);
        unit.setProgram(template.getProgram());
        return unit;
    }
}
