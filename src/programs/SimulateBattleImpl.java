package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    private PrintBattleLog printBattleLog; // Позволяет логировать. Использовать после каждой атаки юнита

    /**
     * Раунд: живые юниты каждой армии сортируются по убыванию атаки, затем ходы
     * чередуются (игрок, компьютер, игрок, ...). Когда очередь одной армии
     * заканчивается, оставшиеся юниты другой армии доходят подряд. Погибший до
     * своего хода юнит пропускается (isAlive == false), то есть фактически
     * исключается из очереди в момент смерти. Бой идёт, пока в обеих армиях есть
     * живые юниты.
     *
     * <p>Сложность: раунд — сортировка O(n log n) + O(n) ходов; при условии, что в каждом
     * раунде гибнет хотя бы один юнит (раундов не больше n), итого O(n^2 log n)
     * при O(1) на атаку.
     * Число живых в каждой армии ведётся счётчиками, проверка конца боя — O(1).
     */
    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        if (playerArmy == null || computerArmy == null) {
            return;
        }
        int playerAlive = countAlive(playerArmy);
        int computerAlive = countAlive(computerArmy);

        while (playerAlive > 0 && computerAlive > 0) {
            List<Unit> playerQueue = sortedAlive(playerArmy);
            List<Unit> computerQueue = sortedAlive(computerArmy);
            int rounds = Math.max(playerQueue.size(), computerQueue.size());

            for (int i = 0; i < rounds && playerAlive > 0 && computerAlive > 0; i++) {
                if (i < playerQueue.size()) {
                    Unit target = turn(playerQueue.get(i));
                    if (target != null && !target.isAlive()) {
                        computerAlive--;
                    }
                }
                if (computerAlive > 0 && i < computerQueue.size()) {
                    Unit target = turn(computerQueue.get(i));
                    if (target != null && !target.isAlive()) {
                        playerAlive--;
                    }
                }
            }
        }
    }

    /** Ход юнита: атака и лог. Погибший ранее юнит не ходит. Возвращает цель или null. */
    private Unit turn(Unit unit) throws InterruptedException {
        if (!unit.isAlive()) {
            return null;
        }
        Unit target = unit.getProgram().attack();
        if (target != null) {
            printBattleLog.printBattleLog(unit, target);
        }
        return target;
    }

    private int countAlive(Army army) {
        int count = 0;
        List<Unit> units = army.getUnits();
        if (units == null) {
            return 0;
        }
        for (Unit unit : units) {
            if (unit != null && unit.isAlive()) {
                count++;
            }
        }
        return count;
    }

    /** Живые юниты армии по убыванию базовой атаки. */
    private List<Unit> sortedAlive(Army army) {
        List<Unit> alive = new ArrayList<>();
        for (Unit unit : army.getUnits()) {
            if (unit != null && unit.isAlive()) {
                alive.add(unit);
            }
        }
        alive.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());
        return alive;
    }
}
