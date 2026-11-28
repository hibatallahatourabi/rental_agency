package ma.uir.awd.ws.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record MlMetricsDto(
        String task, String model, LocalDateTime trainedAt,
        int trainSize, int testSize, double lateRateTest, double threshold,
        double accuracy, double precision, double recall, double f1, double auc,
        String baseline, double baselineAccuracy, double baselineF1, double baselineAuc,
        Map<String, Double> featureWeights) { }
