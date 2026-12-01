package minotaur.solver;

/**
 * 알고리즘의 비용. 같은 입력이면 항상 같다.
 *
 * @param expanded  이웃을 펼친 상태 수. 목표로 꺼낸 상태는 세지 않는다
 * @param generated 새로 저장한 상태 수(시작 포함)
 * @param peakOpen  열린 원소 수의 최댓값
 * @param setup     준비 단계에서 방문한 칸 수 또는 계산한 전이 수
 */
public record Stats(long expanded, long generated, long peakOpen, long setup) {}
