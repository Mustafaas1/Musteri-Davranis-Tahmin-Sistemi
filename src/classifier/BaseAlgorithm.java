package classifier;

import model.UserRecord;
import java.util.*;

/**
 * Tüm sınıflandırma algoritmalarının ortak metotlarını barındıran abstract sınıf.
 * Kalıtım (Inheritance): KNNClassifier ve DecisionTreeClassifier bu sınıftan türetilir.
 */
public abstract class BaseAlgorithm implements IClassifier {

    // Eğitim verisi (protected: alt sınıflar erişebilir)
    protected List<UserRecord> trainingData;

    /**
     * Doğruluk (Accuracy) hesaplama.
     * Doğru tahmin sayısı / Toplam test sayısı
     * @param testData Test veri kümesi
     * @return Doğruluk oranı [0, 1]
     */
    public double calculateAccuracy(List<UserRecord> testData) {
        if (testData == null || testData.isEmpty()) return 0.0;

        int correct = 0;
        for (UserRecord record : testData) {
            String predicted = predict(record);
            if (predicted != null && predicted.equals(record.getCategoryName1())) {
                correct++;
            }
        }
        return (double) correct / testData.size();
    }

    /**
     * Hata Matrisi (Confusion Matrix) oluşturma.
     * Satırlar: Gerçek kategoriler, Sütunlar: Tahmin edilen kategoriler
     * @param testData Test veri kümesi
     * @return Confusion matrix (Map<GerçekKategori, Map<TahminKategori, Sayı>>)
     */
    public Map<String, Map<String, Integer>> getConfusionMatrix(List<UserRecord> testData) {
        Map<String, Map<String, Integer>> matrix = new LinkedHashMap<>();

        // Benzersiz kategorileri topla
        Set<String> categories = new TreeSet<>();
        for (UserRecord record : testData) {
            categories.add(record.getCategoryName1());
        }

        // Matrisi başlat
        for (String actual : categories) {
            Map<String, Integer> row = new LinkedHashMap<>();
            for (String predicted : categories) {
                row.put(predicted, 0);
            }
            matrix.put(actual, row);
        }

        // Tahminleri doldur
        for (UserRecord record : testData) {
            String actual = record.getCategoryName1();
            String predicted = predict(record);
            if (matrix.containsKey(actual) && matrix.get(actual).containsKey(predicted)) {
                matrix.get(actual).put(predicted, matrix.get(actual).get(predicted) + 1);
            }
        }

        return matrix;
    }

    /**
     * Her kategori için precision, recall ve f1-score hesaplama.
     * @param testData Test veri kümesi
     * @return Map<Kategori, Map<Metrik, Değer>>
     */
    public Map<String, Map<String, Double>> getClassificationReport(List<UserRecord> testData) {
        Map<String, Map<String, Integer>> confMatrix = getConfusionMatrix(testData);
        Map<String, Map<String, Double>> report = new LinkedHashMap<>();

        Set<String> categories = confMatrix.keySet();

        for (String cat : categories) {
            int tp = confMatrix.get(cat).getOrDefault(cat, 0);
            int fp = 0;
            int fn = 0;

            for (String other : categories) {
                if (!other.equals(cat)) {
                    fp += confMatrix.get(other).getOrDefault(cat, 0);
                    fn += confMatrix.get(cat).getOrDefault(other, 0);
                }
            }

            double precision = (tp + fp) > 0 ? (double) tp / (tp + fp) : 0.0;
            double recall = (tp + fn) > 0 ? (double) tp / (tp + fn) : 0.0;
            double f1 = (precision + recall) > 0 ? 2 * precision * recall / (precision + recall) : 0.0;

            Map<String, Double> metrics = new LinkedHashMap<>();
            metrics.put("precision", Math.round(precision * 10000.0) / 10000.0);
            metrics.put("recall", Math.round(recall * 10000.0) / 10000.0);
            metrics.put("f1Score", Math.round(f1 * 10000.0) / 10000.0);
            report.put(cat, metrics);
        }

        return report;
    }
}
