package minotaur.core;

/** 벽이 칸 사이에 있는 격자. 칸 번호는 {@code y * w + x}, 방향 번호는 {@link Rules}를 따른다. */
public final class Maze {

    /** 상태 번호 {@code m * n + t}가 int에 들어가는 한계. */
    public static final int MAX_CELLS = 46340;

    private final int w;
    private final int h;
    private final byte[] open;
    private final int[] delta;

    /** @param open 칸마다 열린 방향의 비트({@code 1 << dir}) */
    public Maze(int w, int h, byte[] open) {
        if (w < 1 || h < 1 || (long) w * h > MAX_CELLS) {
            throw new IllegalArgumentException("크기가 범위를 벗어남: " + w + "x" + h);
        }
        if (open.length != w * h) {
            throw new IllegalArgumentException("칸 수가 맞지 않음: " + open.length);
        }
        this.w = w;
        this.h = h;
        this.open = open.clone();
        this.delta = new int[]{1, -1, w, -w, 0};
        for (int c = 0; c < n(); c++) {
            for (int dir = 0; dir < Rules.S; dir++) {
                if (open(c, dir) && (!inside(c, dir) || !open(move(c, dir), dir ^ 1))) {
                    throw new IllegalArgumentException("격자 밖으로 열렸거나 한쪽만 열린 벽: 칸 " + c + " 방향 " + dir);
                }
            }
        }
    }

    public int w() {
        return w;
    }

    public int h() {
        return h;
    }

    public int n() {
        return w * h;
    }

    public boolean open(int cell, int dir) {
        return dir == Rules.S || (open[cell] >> dir & 1) != 0;
    }

    public int move(int cell, int dir) {
        return cell + delta[dir];
    }

    /** {@code cell}에서 {@code dir}로 한 칸 가도 격자 안인가. 벽은 보지 않는다. */
    public boolean inside(int cell, int dir) {
        int x = cell % w, y = cell / w;
        return switch (dir) {
            case Rules.R -> x < w - 1;
            case Rules.L -> x > 0;
            case Rules.D -> y < h - 1;
            case Rules.U -> y > 0;
            default -> true;
        };
    }
}
