package minotaur.bench;

import java.util.ArrayList;
import java.util.List;
import minotaur.core.Maze;
import minotaur.core.Puzzle;
import minotaur.core.Rules;
import minotaur.solver.Result;
import minotaur.solver.Solver;
import org.example.Solution;
import org.example.characters.Minotaur;
import org.example.characters.Theseus;
import org.example.structures.Coord;
import org.example.structures.Labyrinth;
import org.example.structures.Path;

/** v1의 BFS를 Solver로 감싼다. v1은 탐색량을 세지 않으므로 stats는 null이다. */
public final class V1Bfs implements Solver {

    @Override
    public Result solve(Puzzle p) {
        String moves = convert(p).bfsSolution();
        return new Result(moves.equals("No solution!") ? null : moves, null);
    }

    /** v1의 자료구조로 바꾼다. 풀이가 아니므로 시간을 잴 때는 준비 단계에서 한 번만 한다. */
    public static Solution convert(Puzzle p) {
        Maze maze = p.maze();
        Path[][] paths = new Path[maze.h()][maze.w()];
        for (int c = 0; c < maze.n(); c++) {
            List<String> dirs = new ArrayList<>();
            for (int dir = 0; dir < Rules.S; dir++) {
                boolean exit = c == p.exit() && dir == p.exitDir();
                if (exit || maze.open(c, dir)) dirs.add(Rules.NAMES.substring(dir, dir + 1));
            }
            paths[c / maze.w()][c % maze.w()] = new Path(dirs.toArray(String[]::new));
        }
        Coord exit = coord(maze, p.exit());
        switch (p.exitDir()) { // v1의 출구는 격자 밖 좌표다
            case Rules.R -> exit.setX(exit.getX() + 1);
            case Rules.L -> exit.setX(exit.getX() - 1);
            case Rules.D -> exit.setY(exit.getY() + 1);
            default -> exit.setY(exit.getY() - 1);
        }
        return new Solution(
                new Labyrinth(paths), exit,
                new Theseus(coord(maze, p.theseus()), "T"),
                new Minotaur(coord(maze, p.minotaur()), "M"));
    }

    private static Coord coord(Maze maze, int cell) {
        return new Coord(cell % maze.w(), cell / maze.w());
    }
}
