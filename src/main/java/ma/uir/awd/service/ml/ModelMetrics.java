package ma.uir.awd.service.ml;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/** Evaluation of the late-return model on the held-out test set, next to the baseline. */
public record ModelMetrics(
        String task, String model, LocalDateTime trainedAt,
        int trainSize, int testSize, double lateRateTest, double threshold,
        double accuracy, double precision, double recall, double f1, double auc,
        String baseline, double baselineAccuracy, double baselineF1, double baselineAuc,
        Map<String, Double> featureWeights) implements Serializable {
}
