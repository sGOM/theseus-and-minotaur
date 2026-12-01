package minotaur.solver;

/** @param moves R L D U S의 수열. 마지막 글자는 출구로 나가는 수다. 해가 없으면 null */
public record Result(String moves, Stats stats) {

    public boolean solved() {
        return moves != null;
    }
}
