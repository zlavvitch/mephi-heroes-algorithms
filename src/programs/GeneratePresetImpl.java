package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int LIMIT_PER_TYPE = 11;
    private static final int HEIGHT = 21;
    private static final int CAPACITY = 3 * HEIGHT;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> templates = new ArrayList<>();
        for (Unit unit : unitList) {
            if (unit.getCost() > 0) {
                templates.add(unit);
            }
        }
        templates.sort(GeneratePresetImpl::compareEfficiency);

        List<Unit> units = new ArrayList<>();
        Set<String> usedTypes = new HashSet<>();
        int remaining = Math.max(0, maxPoints);
        int back = 0;
        int front = CAPACITY - 1;

        for (Unit template : templates) {
            if (!usedTypes.add(template.getUnitType())) {
                continue;
            }
            int count = Math.min(LIMIT_PER_TYPE,
                    Math.min(remaining / template.getCost(), front - back + 1));
            boolean ranged = "Ranged combat".equalsIgnoreCase(template.getAttackType());

            for (int i = 1; i <= count; i++) {
                // Стрелки размещаются с тыла (x=0), остальные — с передней линии.
                int cell = ranged ? back++ : front--;
                int x = cell / HEIGHT;
                int y = cell % HEIGHT;
                Unit unit = new Unit(template.getUnitType() + " " + i, template.getUnitType(),
                        template.getHealth(), template.getBaseAttack(), template.getCost(),
                        template.getAttackType(), copy(template.getAttackBonuses()),
                        copy(template.getDefenceBonuses()), x, y);
                units.add(unit);
            }
            remaining -= count * template.getCost();
        }

        Army army = new Army(units);
        army.setPoints(Math.max(0, maxPoints) - remaining);
        return army;
    }

    private static int compareEfficiency(Unit a, Unit b) {
        // Сравниваем дроби перекрёстным умножением, не теряя точность.
        int byAttack = Long.compare((long) b.getBaseAttack() * a.getCost(),
                (long) a.getBaseAttack() * b.getCost());
        if (byAttack != 0) {
            return byAttack;
        }
        int byHealth = Long.compare((long) b.getHealth() * a.getCost(),
                (long) a.getHealth() * b.getCost());
        return byHealth;
    }

    private static Map<String, Double> copy(Map<String, Double> source) {
        return source == null ? new HashMap<>() : new HashMap<>(source);
    }
}
