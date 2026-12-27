package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.HashSet;
import java.util.Set;

public class SimulateBattleImpl implements SimulateBattle {
    // Имя поля сохранено: игра внедряет свой логгер через рефлексию.
    private PrintBattleLog printBattleLog = (attacker, target) -> {};

    public SimulateBattleImpl() {
    }

    public SimulateBattleImpl(PrintBattleLog printBattleLog) {
        this.printBattleLog = Objects.requireNonNull(printBattleLog);
    }

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        List<Unit> playerUnits = playerArmy.getUnits();
        List<Unit> computerUnits = computerArmy.getUnits();

        while (true) {
            List<Unit> player = livingSorted(playerUnits);
            List<Unit> computer = livingSorted(computerUnits);
            if (player.isEmpty() || computer.isEmpty()) {
                return;
            }

            // При равенстве атаки первым ходит игрок; далее армии чередуются.
            boolean playerTurn = player.get(0).getBaseAttack() >= computer.get(0).getBaseAttack();
            int p = 0;
            int c = 0;
            long healthBefore = totalHealth(player) + totalHealth(computer);
            Set<Unit> playerAlive = new HashSet<>(player);
            Set<Unit> computerAlive = new HashSet<>(computer);
            int aliveBefore = playerAlive.size() + computerAlive.size();

            while (true) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException("Battle interrupted");
                }
                // Погибшие не ходят: пропускаем их, не пересортировывая оставшуюся очередь.
                while (p < player.size() && !player.get(p).isAlive()) {
                    p++;
                }
                while (c < computer.size() && !computer.get(c).isAlive()) {
                    c++;
                }
                if (p == player.size() && c == computer.size()) {
                    break;
                }
                if (playerAlive.isEmpty() || computerAlive.isEmpty()) {
                    return;
                }

                boolean usePlayer = p < player.size() && (playerTurn || c == computer.size());
                Unit unit = usePlayer ? player.get(p++) : computer.get(c++);
                Unit target = unit.getProgram() == null ? null : unit.getProgram().attack();
                printBattleLog.printBattleLog(unit, target);
                removeIfDead(unit, playerAlive, computerAlive);
                removeIfDead(target, playerAlive, computerAlive);
                if (playerAlive.isEmpty() || computerAlive.isEmpty()) {
                    return;
                }
                playerTurn = !usePlayer;
            }

            // Полный раунд без изменения здоровья/числа живых: тупик (нет полезных ходов).
            if (aliveBefore == countLiving(playerUnits) + countLiving(computerUnits)
                    && healthBefore == totalHealth(playerUnits) + totalHealth(computerUnits)) {
                return;
            }
        }
    }

    private static List<Unit> livingSorted(List<Unit> units) {
        List<Unit> result = new ArrayList<>();
        for (Unit unit : units) {
            if (unit.isAlive()) {
                result.add(unit);
            }
        }
        result.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());
        return result;
    }

    private static void removeIfDead(Unit unit, Set<Unit> playerAlive, Set<Unit> computerAlive) {
        if (unit != null && !unit.isAlive()) {
            playerAlive.remove(unit);
            computerAlive.remove(unit);
        }
    }

    private static int countLiving(List<Unit> units) {
        int count = 0;
        for (Unit unit : units) {
            if (unit.isAlive()) {
                count++;
            }
        }
        return count;
    }

    private static long totalHealth(List<Unit> units) {
        long sum = 0;
        for (Unit unit : units) {
            if (unit.isAlive()) {
                sum += unit.getHealth();
            }
        }
        return sum;
    }
}
