package minotaur.core;

/** 문제 하나. 테세우스는 {@code exit} 칸에서 {@code exitDir}로 나가면 이긴다. */
public record Puzzle(Maze maze, int theseus, int minotaur, int exit, int exitDir) {

    public Puzzle {
        for (int cell : new int[]{theseus, minotaur, exit}) {
            if (cell < 0 || cell >= maze.n()) {
                throw new IllegalArgumentException("격자 밖의 칸: " + cell);
            }
        }
        if (theseus == minotaur) {
            throw new IllegalArgumentException("테세우스와 미노타우로스가 같은 칸에 있음");
        }
        if (exitDir < 0 || exitDir >= Rules.S || maze.inside(exit, exitDir)) {
            throw new IllegalArgumentException("출구가 격자 밖을 향하지 않음");
        }
    }

    /**
     * 글자로 그린 퍼즐을 읽는다. 칸은 두 글자이고 첫 글자가 T/M이면 시작 칸이다.
     * 테두리에서 뚫린 한 곳이 출구다. 줄 끝에서 잘린 공백은 채워 읽는다.
     */
    public static Puzzle parse(String text) {
        String[] rows = text.stripTrailing().split("\n");
        int w = (rows[0].length() - 1) / 3, h = (rows.length - 1) / 2;
        if (w < 1 || h < 1) {
            throw new IllegalArgumentException("퍼즐이 너무 작음");
        }
        for (int i = 0; i < rows.length; i++) {
            rows[i] = rows[i].stripTrailing() + " ".repeat(Math.max(0, 3 * w + 1 - rows[i].stripTrailing().length()));
        }
        byte[] open = new byte[w * h];
        int theseus = -1, minotaur = -1, exit = -1, exitDir = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int cell = y * w + x;
                int top = 2 * y, left = 3 * x;
                char mark = rows[top + 1].charAt(left + 1);
                if (mark == 'T') theseus = cell;
                if (mark == 'M') minotaur = cell;
                char[] walls = { // R L D U
                        rows[top + 1].charAt(left + 3), rows[top + 1].charAt(left),
                        rows[top + 2].charAt(left + 1), rows[top].charAt(left + 1)};
                for (int dir = 0; dir < Rules.S; dir++) {
                    if (walls[dir] != ' ') continue;
                    boolean border = switch (dir) {
                        case Rules.R -> x == w - 1;
                        case Rules.L -> x == 0;
                        case Rules.D -> y == h - 1;
                        default -> y == 0;
                    };
                    if (!border) {
                        open[cell] |= 1 << dir;
                    } else if (exit >= 0) {
                        throw new IllegalArgumentException("출구가 둘 이상");
                    } else {
                        exit = cell;
                        exitDir = dir;
                    }
                }
            }
        }
        if (theseus < 0 || minotaur < 0 || exit < 0) {
            throw new IllegalArgumentException("T, M, 출구가 모두 있어야 함");
        }
        return new Puzzle(new Maze(w, h, open), theseus, minotaur, exit, exitDir);
    }
}
