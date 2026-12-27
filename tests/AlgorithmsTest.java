import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.army.programs.computer.ComputerArcherProgram;
import com.battle.heroes.army.programs.computer.ComputerKnightProgram;
import com.battle.heroes.army.programs.user.UserArcherProgram;
import com.battle.heroes.util.GameSpeedUtil;
import programs.*;
import java.util.*;

public class AlgorithmsTest {
    private static int passed;

    public static void main(String[] args) throws InterruptedException {
        run("generation: game budget and limit", AlgorithmsTest::generation);
        run("generation: attack ratio, health tie, small budget", AlgorithmsTest::generationPriority);
        run("targets: left, right, unsorted rows, dead and empty", AlgorithmsTest::targets);
        run("path: diagonal, endpoints, occupied cells, no route", AlgorithmsTest::paths);
        run("path: 300 random fields vs independent BFS", AlgorithmsTest::randomPaths);
        run("battle: order, alternation and dead queue entries", AlgorithmsTest::battle);
        run("battle: repeated rounds, null targets and deadlock", AlgorithmsTest::battleRounds);
        run("battle: simultaneous deaths, no survivors", AlgorithmsTest::simultaneousDeaths);
        run("battle: empty army, interruption and tie", AlgorithmsTest::battleEdges);
        run("battle: actual library programs", AlgorithmsTest::actualPrograms);
        run("battle: 2,000 units stress", AlgorithmsTest::stress);
        System.out.println("PASS: " + passed + " test groups");
    }

    private static void run(String name, Checked test) throws InterruptedException {
        test.run();
        passed++;
        System.out.println("PASS " + name);
    }

    @FunctionalInterface
    private interface Checked {
        void run() throws InterruptedException;
    }

    private static void check(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }

    private static Unit unit(String name, String type, int health, int attack, int cost, int x, int y) {
        return new Unit(name, type, health, attack, cost, type.equals("Archer") ? "Ranged combat"
                : "Close combat", new HashMap<>(), new HashMap<>(), x, y);
    }

    private static Unit unit(String name, int health, int attack, int x, int y) {
        return unit(name, name, health, attack, 10, x, y);
    }

    private static void generation() {
        List<Unit> types = List.of(unit("K","Knight",30,5,50,0,0),
                unit("S","Swordsman",20,4,40,0,0),
                unit("P","Pikeman",15,3,30,0,0),
                unit("A","Archer",10,2,20,0,0));
        Army army = new GeneratePresetImpl().generate(types, 1500);
        Set<String> names = new HashSet<>();
        Set<String> cells = new HashSet<>();
        Map<String,Integer> counts = new HashMap<>();
        int points = 0;
        for (Unit u : army.getUnits()) {
            check(u.isAlive(), "created alive");
            check(names.add(u.getName()), "unique names");
            check(cells.add(u.getxCoordinate()+":"+u.getyCoordinate()), "unique cells");
            check(u.getxCoordinate() >= 0 && u.getxCoordinate() <= 2
                    && u.getyCoordinate() >= 0 && u.getyCoordinate() < 21, "computer zone");
            counts.merge(u.getUnitType(),1,Integer::sum);
            check(!types.contains(u), "new independent object");
            points += u.getCost();
        }
        check(points == 1500 && army.getPoints() == points, "exact total");
        check(army.getUnits().size() == 42 && counts.get("Knight") == 11
                && counts.get("Swordsman") == 11 && counts.get("Pikeman") == 11
                && counts.get("Archer") == 9, "selection by efficiency");
        check(types.stream().allMatch(u -> u.getxCoordinate() == 0 && u.getyCoordinate() == 0),
                "templates not mutated");
    }

    private static void generationPriority() {
        GeneratePresetImpl g = new GeneratePresetImpl();
        Unit weak = unit("W","W",100,1,10,0,0);
        Unit strong = unit("S","S",1,5,10,0,0);
        Unit tie = unit("T","T",2,5,10,0,0);
        check(g.generate(List.of(weak,strong,tie),10).getUnits().get(0).getUnitType().equals("T"),
                "attack first, health tie-breaker");
        check(g.generate(List.of(weak),9).getUnits().isEmpty(), "unaffordable");
        check(g.generate(List.of(weak),0).getPoints() == 0, "zero");
        check(g.generate(List.of(),100).getUnits().isEmpty(), "empty types");
        check(g.generate(List.of(strong,strong),1000).getUnits().size() == 11, "type limit");
    }

    private static void targets() {
        SuitableForAttackUnitsFinderImpl f = new SuitableForAttackUnitsFinderImpl();
        Unit a = unit("a",10,1,0,5), b = unit("b",10,1,1,5),
                c = unit("c",10,1,2,5), d = unit("d",10,1,0,6);
        c.setAlive(false);
        List<Unit> result = f.getSuitableUnits(List.of(List.of(c),List.of(d,a),List.of(b)),true);
        check(result.equals(List.of(b,d)), "left army extreme +x and dead ignored");
        Unit r1 = unit("r1",10,1,24,2), r2 = unit("r2",10,1,26,2);
        check(f.getSuitableUnits(List.of(List.of(r2),List.of(),List.of(r1)),false)
                .equals(List.of(r1)), "right army extreme -x");
        check(f.getSuitableUnits(List.of(List.of(c),List.of()),true).isEmpty(), "no living");
        check(f.getSuitableUnits(List.of(),false).isEmpty(), "empty input");
    }

    private static void paths() {
        UnitTargetPathFinderImpl f = new UnitTargetPathFinderImpl();
        Unit start = unit("s",10,1,1,2), end = unit("e",10,1,0,0);
        List<Edge> path = f.getTargetPath(start,end,List.of(start,end));
        check(path.size() == 3, "diagonal shortest");
        verifyPath(path,start,end,List.of());
        check(f.getTargetPath(start,start,List.of(start)).size() == 1, "same cell");
        Unit obstacle = unit("o",10,1,0,1);
        path = f.getTargetPath(start,end,List.of(start,end,obstacle));
        check(path.size() == 3, "alternate shortest");
        verifyPath(path,start,end,List.of(obstacle));
        Unit o2 = unit("o2",10,1,1,0), o3 = unit("o3",10,1,1,1);
        check(f.getTargetPath(start,end,List.of(obstacle,o2,o3)).isEmpty(), "target isolated");
        obstacle.setAlive(false);
        check(f.getTargetPath(start,end,List.of(obstacle,o2,o3)).size() == 3, "dead not blocking");
        Unit invalid = unit("bad",10,1,-1,0);
        check(f.getTargetPath(start,invalid,List.of()).isEmpty(), "bounds");
    }

    private static void randomPaths() {
        Random random = new Random(42);
        UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();
        for (int trial=0; trial<300; trial++) {
            Unit a = unit("s",10,1,random.nextInt(27),random.nextInt(21));
            Unit b = unit("t",10,1,random.nextInt(27),random.nextInt(21));
            List<Unit> obstacles = new ArrayList<>();
            for (int x=0;x<27;x++) for (int y=0;y<21;y++) {
                if ((x==a.getxCoordinate() && y==a.getyCoordinate())
                        || (x==b.getxCoordinate() && y==b.getyCoordinate())) continue;
                if (random.nextDouble()<0.37) obstacles.add(unit("o",10,1,x,y));
            }
            List<Edge> path = finder.getTargetPath(a,b,obstacles);
            int expected = referenceDistance(a,b,obstacles);
            check(path.size() == (expected == -1 ? 0 : expected+1), "shortest trial "+trial);
            if (!path.isEmpty()) verifyPath(path,a,b,obstacles);
        }
    }

    private static int referenceDistance(Unit a, Unit b, List<Unit> obstacles) {
        int[][] distances = new int[27][21];
        for (int[] row:distances) Arrays.fill(row,-1);
        for (Unit u:obstacles) distances[u.getxCoordinate()][u.getyCoordinate()]=-2;
        Queue<int[]> q = new ArrayDeque<>();
        q.add(new int[]{a.getxCoordinate(),a.getyCoordinate()});
        distances[a.getxCoordinate()][a.getyCoordinate()]=0;
        while (!q.isEmpty()) {
            int[] p=q.remove();
            if (p[0]==b.getxCoordinate() && p[1]==b.getyCoordinate()) return distances[p[0]][p[1]];
            for (int x=Math.max(0,p[0]-1);x<=Math.min(26,p[0]+1);x++)
                for (int y=Math.max(0,p[1]-1);y<=Math.min(20,p[1]+1);y++)
                    if (distances[x][y]==-1) {
                        distances[x][y]=distances[p[0]][p[1]]+1;
                        q.add(new int[]{x,y});
                    }
        }
        return -1;
    }

    private static void verifyPath(List<Edge> path,Unit a,Unit b,List<Unit> obstacles) {
        Edge first=path.get(0),last=path.get(path.size()-1);
        check(first.getX()==a.getxCoordinate() && first.getY()==a.getyCoordinate(),"start");
        check(last.getX()==b.getxCoordinate() && last.getY()==b.getyCoordinate(),"end");
        Set<String> blocked=new HashSet<>();
        for(Unit u:obstacles) if(u.isAlive()) blocked.add(u.getxCoordinate()+":"+u.getyCoordinate());
        for(int i=0;i<path.size();i++) {
            Edge p=path.get(i);
            check(p.getX()>=0 && p.getX()<27 && p.getY()>=0 && p.getY()<21,"inside");
            check(!blocked.contains(p.getX()+":"+p.getY()),"no living obstacles");
            if(i>0) {
                Edge prev=path.get(i-1);
                int dx=Math.abs(p.getX()-prev.getX()),dy=Math.abs(p.getY()-prev.getY());
                check(Math.max(dx,dy)==1,"one step");
            }
        }
    }

    private static void install(Unit u, java.util.function.Supplier<Unit> action) {
        u.setProgram(new Program(u,null,null,null) {
            @Override public Unit attack() { return action.get(); }
        });
    }

    private static Unit hit(Unit target,int damage) {
        target.setHealth(target.getHealth()-damage);
        if(target.getHealth()<=0) target.setAlive(false);
        return target;
    }

    private static Army army(Unit... units) {
        return new Army(new ArrayList<>(Arrays.asList(units)));
    }

    private static void battle() throws InterruptedException {
        Unit p1=unit("p1",10,8,24,0),p2=unit("p2",10,5,24,1);
        Unit c1=unit("c1",5,7,2,0),c2=unit("c2",10,4,2,1);
        install(p1,()->hit(c1,8));
        install(p2,()->hit(c2,10));
        install(c1,()->{throw new AssertionError("dead unit acted");});
        install(c2,()->hit(p1,1));
        List<String> order=new ArrayList<>();
        new SimulateBattleImpl((a,b)->order.add(a.getName())).simulate(army(p2,p1),army(c2,c1));
        check(order.equals(List.of("p1","c2","p2")), "ordered alternating turns "+order);
        check(!c1.isAlive() && !c2.isAlive(), "battle finished");
    }

    private static void battleRounds() throws InterruptedException {
        Unit p=unit("p",10,3,24,0),c=unit("c",7,1,2,0);
        install(p,()->hit(c,3));
        install(c,()->null);
        List<String> log=new ArrayList<>();
        new SimulateBattleImpl((a,b)->log.add(a.getName()+":"+(b==null?"null":"hit")))
                .simulate(army(p),army(c));
        check(log.equals(List.of("p:hit","c:null","p:hit","c:null","p:hit")), "rounds");
        Unit x=unit("x",10,1,0,0),y=unit("y",10,1,1,0);
        install(x,()->null);install(y,()->null);
        List<String> blocked=new ArrayList<>();
        new SimulateBattleImpl((a,b)->blocked.add(a.getName())).simulate(army(x),army(y));
        check(blocked.size()==2 && x.isAlive() && y.isAlive(),"stalemate");
    }

    private static void simultaneousDeaths() throws InterruptedException {
        Unit p=unit("p",10,3,24,0),c=unit("c",10,1,2,0);
        install(p,()->{p.setAlive(false);c.setAlive(false);return c;});
        install(c,()->{throw new AssertionError("dead counterattack");});
        new SimulateBattleImpl().simulate(army(p),army(c));
        check(!p.isAlive()&&!c.isAlive(),"simultaneous");
    }

    private static void battleEdges() throws InterruptedException {
        Unit p=unit("p",10,5,24,0),p2=unit("p2",10,4,24,1),c=unit("c",10,5,2,0);
        List<String> order=new ArrayList<>();
        install(p,()->null);install(p2,()->null);install(c,()->null);
        SimulateBattleImpl simulator=new SimulateBattleImpl((a,b)->order.add(a.getName()));
        simulator.simulate(army(p,p2),army());
        check(order.isEmpty(),"empty enemy");
        simulator.simulate(army(p2,p),army(c));
        check(order.equals(List.of("p","c","p2")),"same attack player tie, extra units");
        Thread.currentThread().interrupt();
        try {
            simulator.simulate(army(p),army(c));
            throw new AssertionError("interruption ignored");
        } catch (InterruptedException expected) {
            Thread.interrupted();
        }
    }

    private static void actualPrograms() throws InterruptedException {
        Unit p=unit("p","Archer",6,2,20,24,0),c=unit("c","Knight",9,4,50,2,0);
        Army pa=army(p),ca=army(c);
        GameSpeedUtil speed=new GameSpeedUtil(0);
        p.setProgram(new UserArcherProgram(p,pa,ca,speed));
        c.setProgram(new ComputerKnightProgram(c,ca,pa,speed,
                new SuitableForAttackUnitsFinderImpl(),new UnitTargetPathFinderImpl()));
        new SimulateBattleImpl().simulate(pa,ca);
        check(!p.isAlive() || !c.isAlive(),"actual attack implementation ends");
        check(c.getxCoordinate()==2 && c.getyCoordinate()==0,"movement returns");
    }

    private static void stress() throws InterruptedException {
        Army p=new Army(),c=new Army();
        for(int i=0;i<1000;i++) {
            Unit a=unit("p"+i,1,2,24,0),b=unit("c"+i,1,1,2,0);
            p.getUnits().add(a);c.getUnits().add(b);
            install(a,()->{for(Unit enemy:c.getUnits()) if(enemy.isAlive()) return hit(enemy,2);return null;});
            install(b,()->{for(Unit enemy:p.getUnits()) if(enemy.isAlive()) return hit(enemy,1);return null;});
        }
        new SimulateBattleImpl().simulate(p,c);
        check(p.getUnits().stream().noneMatch(Unit::isAlive) || c.getUnits().stream().noneMatch(Unit::isAlive),
                "large battle ends");
    }
}
