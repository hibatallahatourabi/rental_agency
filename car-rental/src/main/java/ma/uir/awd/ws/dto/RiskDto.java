package ma.uir.awd.ws.dto;

import java.util.List;

/** A PREDICTION from the machine-learning model, not a certainty. */
public record RiskDto(Long reservationId, double probability, String level, double threshold, List<String> reasons) { }
