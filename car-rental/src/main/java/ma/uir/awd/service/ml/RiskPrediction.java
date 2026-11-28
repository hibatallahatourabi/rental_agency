package ma.uir.awd.service.ml;

import java.util.List;

/** Output of the late-return model for one reservation. This is a prediction, not a fact. */
public record RiskPrediction(Long reservationId, double probability, String level,
                             double threshold, List<String> reasons) {
}
