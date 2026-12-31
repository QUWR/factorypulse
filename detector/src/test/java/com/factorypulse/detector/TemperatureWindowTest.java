package com.factorypulse.detector;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

class TemperatureWindowTest {

    private final TemperatureWindow window = new TemperatureWindow();

    private void fill(int count, double low, double high) {
        for (int i = 0; i < count; i++) {
            window.add(i % 2 == 0 ? low : high);
        }
    }

    @Test
    void 평소와_많이_다르면_이상하다() {
        fill(30, 69, 71);                  // 평균 70, 표준편차 1

        assertThat(window.isUnusual(72)).isFalse();
        assertThat(window.isUnusual(74)).isTrue();
        assertThat(window.isUnusual(66)).isTrue();
    }

    @Test
    void 서른_개가_모이기_전에는_판단하지_않는다() {
        fill(29, 69, 71);

        assertThat(window.isUnusual(95)).isFalse();
    }

    @Test
    void 오래된_값은_빠지고_최근_30개만_본다() {
        fill(30, 69, 71);
        fill(30, 79, 81);                  // 이제 최근 30개는 평균 80, 표준편차 1

        assertThat(window.isUnusual(80)).isFalse();
        assertThat(window.isUnusual(70)).isTrue();
    }
}
