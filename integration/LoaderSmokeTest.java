import com.battle.heroes.loader.ClassLoader;
import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import java.util.*;

public class LoaderSmokeTest {
    public static void main(String[] args) throws Exception {
        var generator = ClassLoader.getGeneratePreset();
        var simulator = ClassLoader.getSimulateBattle();
        var suitable = ClassLoader.getSuitableForAttackUnitsFinder();
        var path = ClassLoader.getUnitTargetPathFinder();
        for (Object impl : List.of(generator, simulator, suitable, path)) {
            if (!impl.getClass().getName().startsWith("programs.")) throw new AssertionError(impl);
            System.out.println("LOADED " + impl.getClass().getName());
        }
        // Verify the exact entry point used by the game to inject the battle logger.
        var logger = simulator.getClass().getDeclaredField("printBattleLog");
        logger.setAccessible(true);
        logger.set(simulator, (com.battle.heroes.army.programs.PrintBattleLog) (a,b)->{});
        Unit template = new Unit("Archer","Archer",10,2,20,"Ranged combat",new HashMap<>(),new HashMap<>(),0,0);
        Army generated = generator.generate(List.of(template), 100);
        if (generated.getUnits().size()!=5 || generated.getPoints()!=100) throw new AssertionError("generate");
        simulator.simulate(new Army(),generated);
        if (suitable.getSuitableUnits(List.of(generated.getUnits()),true).size()!=5) throw new AssertionError("target");
        if (path.getTargetPath(generated.getUnits().get(0),generated.getUnits().get(1),generated.getUnits()).size()!=2) throw new AssertionError("path");
        System.out.println("PASS game loader + four interface calls + logger injection");
    }
}
