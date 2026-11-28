package ma.uir.awd.service.ml;

import java.io.Serializable;
import java.util.List;

/** What is saved on disk: the trained model, its metrics and the category list used for one-hot encoding. */
public record ModelBundle(LogisticRegression model, ModelMetrics metrics, List<String> categories)
        implements Serializable {
}
