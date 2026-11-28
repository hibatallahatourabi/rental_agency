package ma.uir.awd.service.ml;

import java.util.Arrays;
import java.util.Comparator;

/** Classification metrics for the positive class (1 = late return). */
public final class Evaluation {
    private Evaluation() { }

    /** @return {accuracy, precision, recall, f1, auc} */
    public static double[] score(int[] yTrue, int[] yPred, double[] prob) {
        int tp = 0, fp = 0, fn = 0, tn = 0;
        for (int i = 0; i < yTrue.length; i++) {
            if (yPred[i] == 1 && yTrue[i] == 1) tp++;
            else if (yPred[i] == 1) fp++;
            else if (yTrue[i] == 1) fn++;
            else tn++;
        }
        double acc = (double) (tp + tn) / yTrue.length;
        double prec = tp + fp == 0 ? 0 : (double) tp / (tp + fp);
        double rec = tp + fn == 0 ? 0 : (double) tp / (tp + fn);
        double f1 = prec + rec == 0 ? 0 : 2 * prec * rec / (prec + rec);
        return new double[]{acc, prec, rec, f1, auc(yTrue, prob)};
    }

    /** Area under the ROC curve = probability that a random late rental gets a higher score than a random on-time one. */
    public static double auc(int[] y, double[] p) {
        Integer[] idx = new Integer[y.length];
        for (int i = 0; i < idx.length; i++) idx[i] = i;
        Arrays.sort(idx, Comparator.comparingDouble(i -> p[i]));
        double rankSum = 0;
        long pos = 0;
        int i = 0;
        while (i < idx.length) {                       // average ranks for ties
            int j = i;
            while (j + 1 < idx.length && p[idx[j + 1]] == p[idx[i]]) j++;
            double avgRank = (i + j) / 2.0 + 1;
            for (int k = i; k <= j; k++) if (y[idx[k]] == 1) { rankSum += avgRank; pos++; }
            i = j + 1;
        }
        long neg = y.length - pos;
        if (pos == 0 || neg == 0) return 0.5;
        return (rankSum - pos * (pos + 1) / 2.0) / ((double) pos * neg);
    }
}
