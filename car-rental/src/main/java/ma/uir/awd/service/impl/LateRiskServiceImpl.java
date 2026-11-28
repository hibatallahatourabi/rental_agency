package ma.uir.awd.service.impl;

import ma.uir.awd.dao.CategoryDao;
import ma.uir.awd.dao.RentalDao;
import ma.uir.awd.dao.ReservationDao;
import ma.uir.awd.entity.Category;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.service.exception.BusinessException;
import ma.uir.awd.service.exception.NotFoundException;
import ma.uir.awd.service.facade.ILateRiskService;
import ma.uir.awd.service.ml.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;

/**
 * ML task: binary CLASSIFICATION "will this rental end with a late return?".
 *  - data    : completed rentals read from MySQL through RentalDao (not from a CSV)
 *  - model   : logistic regression (own implementation, see ma.uir.awd.service.ml)
 *  - split   : 80 % train / 20 % test, random with a fixed seed
 *  - metrics : accuracy, precision, recall, F1, AUC on the test set, compared with a majority-class baseline
 *  - persist : the trained model is serialised to app.ml.model-path and reloaded at start-up
 */
@Service
public class LateRiskServiceImpl implements ILateRiskService {

    private static final Logger log = LoggerFactory.getLogger(LateRiskServiceImpl.class);
    private static final int MIN_SAMPLES = 100;

    private final RentalDao rentalDao;
    private final ReservationDao reservationDao;
    private final CategoryDao categoryDao;
    private final Path modelPath;

    private volatile ModelBundle bundle;

    public LateRiskServiceImpl(RentalDao rentalDao, ReservationDao reservationDao, CategoryDao categoryDao,
                               @Value("${app.ml.model-path}") String modelPath) {
        this.rentalDao = rentalDao;
        this.reservationDao = reservationDao;
        this.categoryDao = categoryDao;
        this.modelPath = Path.of(modelPath);
    }

    @Override
    @Transactional(readOnly = true)
    public void initialize() {
        if (Files.exists(modelPath)) {
            try (ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(Files.newInputStream(modelPath)))) {
                bundle = (ModelBundle) in.readObject();
                log.info("Late-return model loaded from {}", modelPath.toAbsolutePath());
                return;
            } catch (Exception e) {
                log.warn("Could not load saved model ({}), retraining", e.toString());
            }
        }
        if (rentalDao.count() >= MIN_SAMPLES) retrain();
        else log.info("No saved model and not enough rental history to train one yet");
    }

    @Override
    @Transactional(readOnly = true)
    public ModelMetrics retrain() {
        List<Rental> rentals = rentalDao.findCompletedForTraining();        // oldest first
        int n = rentals.size();
        if (n < MIN_SAMPLES) throw new BusinessException("Not enough history to train: " + n + " completed rentals, at least " + MIN_SAMPLES + " needed");

        List<String> categories = new ArrayList<>(categoryDao.findAll().stream().map(Category::getName).sorted().toList());
        List<String> featureNames = LateRiskFeatures.names(categories);

        // 1) build features chronologically; customer history only counts rentals BEFORE the current one
        double[][] x = new double[n][];
        int[] y = new int[n];
        Map<Long, int[]> history = new HashMap<>();                        // customerId -> {count, late}
        for (int i = 0; i < n; i++) {
            Rental rental = rentals.get(i);
            Reservation res = rental.getReservation();
            int[] h = history.computeIfAbsent(res.getCustomer().getId(), k -> new int[2]);
            x[i] = LateRiskFeatures.extract(res, h[0], h[1], categories);
            y[i] = rental.getReturnDate().isAfter(res.getEndDate()) ? 1 : 0;
            h[0]++;
            h[1] += y[i];
        }

        // 2) train / test split (80 / 20)
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < n; i++) idx.add(i);
        Collections.shuffle(idx, new Random(42));
        int nTrain = (int) (n * 0.8), nTest = n - nTrain;
        double[][] xTr = new double[nTrain][], xTe = new double[nTest][];
        int[] yTr = new int[nTrain], yTe = new int[nTest];
        for (int i = 0; i < n; i++) {
            int k = idx.get(i);
            if (i < nTrain) { xTr[i] = x[k]; yTr[i] = y[k]; } else { xTe[i - nTrain] = x[k]; yTe[i - nTrain] = y[k]; }
        }

        // 3) train
        LogisticRegression model = LogisticRegression.fit(xTr, yTr, 1500, 0.2, 0.01);

        // 4) evaluate on unseen data and compare with the baseline "always predict the majority class of the training set"
        int[] pred = new int[nTest];
        double[] prob = new double[nTest];
        int lateTest = 0;
        for (int i = 0; i < nTest; i++) {
            prob[i] = model.probability(xTe[i]);
            pred[i] = model.predict(xTe[i]);
            lateTest += yTe[i];
        }
        double[] s = Evaluation.score(yTe, pred, prob);
        int lateTrain = Arrays.stream(yTr).sum();
        int majority = lateTrain * 2 >= nTrain ? 1 : 0;
        int[] basePred = new int[nTest];
        Arrays.fill(basePred, majority);
        double[] b = Evaluation.score(yTe, basePred, new double[nTest]);    // constant score => AUC 0.5

        Map<String, Double> weights = new LinkedHashMap<>();
        double[] w = model.getWeights();
        for (int j = 0; j < w.length; j++) weights.put(featureNames.get(j), w[j]);

        ModelMetrics metrics = new ModelMetrics(
                "Classification: late return (1) vs on time (0)", "Logistic regression", LocalDateTime.now(),
                nTrain, nTest, (double) lateTest / nTest, model.getThreshold(),
                s[0], s[1], s[2], s[3], s[4],
                majority == 1 ? "Always predict 'late'" : "Always predict 'on time'", b[0], b[3], b[4],
                weights);

        ModelBundle newBundle = new ModelBundle(model, metrics, categories);
        save(newBundle);
        this.bundle = newBundle;
        log.info("Late-return model trained: accuracy={} f1={} auc={} (baseline accuracy={})",
                String.format("%.3f", s[0]), String.format("%.3f", s[3]), String.format("%.3f", s[4]), String.format("%.3f", b[0]));
        return metrics;
    }

    @Override
    public ModelMetrics getMetrics() {
        ModelBundle b = bundle;
        return b == null ? null : b.metrics();
    }

    @Override
    @Transactional(readOnly = true)
    public RiskPrediction predict(Long reservationId) {
        ModelBundle b = bundle;
        if (b == null) throw new BusinessException("The late-return model is not trained yet. Ask the administrator to train it.");
        Reservation res = reservationDao.findById(reservationId)
                .orElseThrow(() -> new NotFoundException("Reservation " + reservationId + " not found"));

        Long customerId = res.getCustomer().getId();
        int past = (int) rentalDao.countCompletedByCustomer(customerId);
        int late = (int) rentalDao.countLateByCustomer(customerId);
        double[] x = LateRiskFeatures.extract(res, past, late, b.categories());

        double p = b.model().probability(x);
        String level = p < 0.30 ? "LOW" : p < 0.55 ? "MEDIUM" : "HIGH";

        // explain: the three features that move the score the most
        List<String> names = LateRiskFeatures.names(b.categories());
        double[] contrib = b.model().contributions(x);
        Integer[] order = new Integer[contrib.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        Arrays.sort(order, (i, j) -> Double.compare(Math.abs(contrib[j]), Math.abs(contrib[i])));
        List<String> reasons = new ArrayList<>();
        for (int i = 0; i < Math.min(3, order.length); i++) {
            int j = order[i];
            if (Math.abs(contrib[j]) < 0.05) break;
            reasons.add(LateRiskFeatures.label(names.get(j)) + (contrib[j] > 0 ? " raises the risk" : " lowers the risk"));
        }
        return new RiskPrediction(reservationId, p, level, b.model().getThreshold(), reasons);
    }

    private void save(ModelBundle toSave) {
        try {
            Path abs = modelPath.toAbsolutePath();
            if (abs.getParent() != null) Files.createDirectories(abs.getParent());
            try (ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(Files.newOutputStream(abs)))) {
                out.writeObject(toSave);
            }
        } catch (IOException e) {
            throw new BusinessException("Model trained but could not be saved: " + e.getMessage());
        }
    }
}
