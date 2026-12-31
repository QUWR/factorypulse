package com.factorypulse.detector;

import java.util.ArrayDeque;

class TemperatureWindow {

    private static final int SIZE = 30;

    private final ArrayDeque<Double> values = new ArrayDeque<>();   // 앞뒤로 넣고 뺄 수 있는 줄

    void add(double value) {
        values.addLast(value);          // 줄 맨 뒤에 넣기
        if(values.size() > SIZE) {
            values.removeFirst();
        }
    }

    boolean isUnusual(double value) {
        if(values.size() < SIZE) {
            return false;
        }

        double mean = mean();
        double std = std(mean);
        return Math.abs(value - mean) > std * 3;
    }

    // 평균
    private double mean() {
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    // 표준편차: 평균에서 떨어진 거리를 제곱해 평균 내고, 다시 루트
    private double std(double mean) {
        double variance = values.stream()
                .mapToDouble(v -> (v - mean) * (v - mean))
                .average().orElse(0);
        return Math.sqrt(variance);
    }
}