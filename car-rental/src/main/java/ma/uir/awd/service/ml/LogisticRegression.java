package ma.uir.awd.service.ml;

import java.io.Serializable;

/**
 * Binary logistic regression trained by batch gradient descent with L2 regularisation.
 * Features are standardised (mean 0, std 1) inside the model, so the weights are comparable
 * and the model can explain a prediction: contribution_i = weight_i * standardised_feature_i.
 */
public class LogisticRegression implements Serializable {
    private static final long serialVersionUID = 1L;

    private double[] weights;
    private double bias;
    private double[] mean;
    private double[] std;
    private double threshold = 0.5;

    private LogisticRegression() { }

    /** Trains on (x, y) with y in {0,1}, then picks the probability threshold that maximises F1 on the training set. */
    public static LogisticRegression fit(double[][] x, int[] y, int epochs, double learningRate, double l2) {
        int n = x.length, d = x[0].length;
        LogisticRegression m = new LogisticRegression();
        m.mean = new double[d];
        m.std = new double[d];
        for (int j = 0; j < d; j++) {
            double s = 0;
            for (double[] row : x) s += row[j];
            m.mean[j] = s / n;
            double v = 0;
            for (double[] row : x) v += (row[j] - m.mean[j]) * (row[j] - m.mean[j]);
            m.std[j] = Math.sqrt(v / n);
            if (m.std[j] < 1e-9) m.std[j] = 1.0;
        }
        double[][] z = new double[n][];
        for (int i = 0; i < n; i++) z[i] = m.standardise(x[i]);

        m.weights = new double[d];
        m.bias = 0;
        double[] grad = new double[d];
        for (int e = 0; e < epochs; e++) {
            java.util.Arrays.fill(grad, 0);
            double gb = 0;
            for (int i = 0; i < n; i++) {
                double err = sigmoid(m.rawScore(z[i])) - y[i];
                for (int j = 0; j < d; j++) grad[j] += err * z[i][j];
                gb += err;
            }
            for (int j = 0; j < d; j++) m.weights[j] -= learningRate * (grad[j] / n + l2 * m.weights[j]);
            m.bias -= learningRate * gb / n;
        }

        // choose the decision threshold on the training data only
        double bestF1 = -1, bestT = 0.5;
        for (double t = 0.10; t <= 0.90001; t += 0.01) {
            int tp = 0, fp = 0, fn = 0;
            for (int i = 0; i < n; i++) {
                boolean pred = sigmoid(m.rawScore(z[i])) >= t;
                if (pred && y[i] == 1) tp++;
                else if (pred) fp++;
                else if (y[i] == 1) fn++;
            }
            double f1 = tp == 0 ? 0 : 2.0 * tp / (2.0 * tp + fp + fn);
            if (f1 > bestF1) { bestF1 = f1; bestT = t; }
        }
        m.threshold = bestT;
        return m;
    }

    public double probability(double[] x) { return sigmoid(rawScore(standardise(x))); }

    public int predict(double[] x) { return probability(x) >= threshold ? 1 : 0; }

    /** Per-feature contribution to the log-odds (positive = pushes towards "late"). */
    public double[] contributions(double[] x) {
        double[] z = standardise(x);
        double[] c = new double[z.length];
        for (int j = 0; j < z.length; j++) c[j] = weights[j] * z[j];
        return c;
    }

    public double[] getWeights() { return weights.clone(); }
    public double getThreshold() { return threshold; }

    private double[] standardise(double[] x) {
        double[] z = new double[x.length];
        for (int j = 0; j < x.length; j++) z[j] = (x[j] - mean[j]) / std[j];
        return z;
    }

    private double rawScore(double[] z) {
        double s = bias;
        for (int j = 0; j < z.length; j++) s += weights[j] * z[j];
        return s;
    }

    private static double sigmoid(double v) { return 1.0 / (1.0 + Math.exp(-v)); }
}
