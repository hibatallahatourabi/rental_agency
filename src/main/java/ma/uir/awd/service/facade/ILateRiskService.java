package ma.uir.awd.service.facade;

import ma.uir.awd.service.ml.ModelMetrics;
import ma.uir.awd.service.ml.RiskPrediction;

/**
 * Machine-learning task: classification "will this rental end with a late return?".
 * Used by the agent at pick-up; the administrator can retrain and read the metrics.
 */
public interface ILateRiskService {
    /** Loads the saved model, or trains one if none is saved and the history is large enough. */
    void initialize();
    /** Trains on the rental history read from the database, evaluates on a held-out set and saves the model. */
    ModelMetrics retrain();
    /** Metrics of the model currently in use, or null if there is no model yet. */
    ModelMetrics getMetrics();
    RiskPrediction predict(Long reservationId);
}
