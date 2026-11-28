package ma.uir.awd.ws.converter;

import ma.uir.awd.service.ml.ModelMetrics;
import ma.uir.awd.service.ml.RiskPrediction;
import ma.uir.awd.ws.dto.MlMetricsDto;
import ma.uir.awd.ws.dto.RiskDto;
import org.springframework.stereotype.Component;

@Component
public class MlConverter {

    public MlMetricsDto toDto(ModelMetrics m) {
        return new MlMetricsDto(m.task(), m.model(), m.trainedAt(), m.trainSize(), m.testSize(), m.lateRateTest(),
                m.threshold(), m.accuracy(), m.precision(), m.recall(), m.f1(), m.auc(),
                m.baseline(), m.baselineAccuracy(), m.baselineF1(), m.baselineAuc(), m.featureWeights());
    }

    public RiskDto toDto(RiskPrediction p) {
        return new RiskDto(p.reservationId(), p.probability(), p.level(), p.threshold(), p.reasons());
    }
}
