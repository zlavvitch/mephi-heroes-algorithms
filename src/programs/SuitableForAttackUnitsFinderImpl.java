package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;
import java.util.ArrayList;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    private static final int HEIGHT = 21;

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        // При одинаковом y атаковать можно только крайнего живого юнита со стороны врага.
        Unit[] front = new Unit[HEIGHT];
        for (List<Unit> row : unitsByRow) {
            for (Unit unit : row) {
                if (!unit.isAlive()) {
                    continue;
                }
                int y = unit.getyCoordinate();
                if (y < 0 || y >= HEIGHT) {
                    continue;
                }
                Unit current = front[y];
                int x = unit.getxCoordinate();
                if (current == null || (isLeftArmyTarget
                        ? x > current.getxCoordinate() : x < current.getxCoordinate())) {
                    front[y] = unit;
                }
            }
        }
        List<Unit> result = new ArrayList<>();
        for (Unit unit : front) {
            if (unit != null) {
                result.add(unit);
            }
        }
        return result;
    }
}
