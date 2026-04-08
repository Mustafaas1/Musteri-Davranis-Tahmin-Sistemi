package evaluation;

import classifier.IClassifier;
import classifier.BaseAlgorithm;
import model.UserRecord;
import java.util.*;

/**
 * Model değerlendirme sınıfı.
 * İki algoritmanın sonuçlarını karşılaştırıp performans raporu hazırlar.
 * Doğruluk, çalışma süresi, hata matrisi ve sınıflandırma raporu üretir.
 */
public class Evaluator {

    /**
     * Tek bir sınıflandırıcıyı değerlendirir.
     * @param classifier Değerlendirilecek sınıflandırıcı
     * @param trainData Eğitim verisi
     * @param testData Test verisi
     * @return Sonuç haritası (JSON uyumlu)
     */
    public Map<String, Object> evaluate(IClassifier classifier, List<UserRecord> trainData,
                                         List<UserRecord> testData) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("algorithmName", classifier.getName());

        // ─── Eğitim süresi ölçümü ────────────────────────────────
        long trainStart = System.nanoTime();
        classifier.train(trainData);
        long trainEnd = System.nanoTime();
        double trainTimeMs = (trainEnd - trainStart) / 1_000_000.0;
        result.put("trainTimeMs", Math.round(trainTimeMs * 100.0) / 100.0);

        // ─── Tahmin süresi ölçümü ─────────────────────────────────
        long predictStart = System.nanoTime();
        List<String> predictions = new ArrayList<>();
        for (UserRecord record : testData) {
            predictions.add(classifier.predict(record));
        }
        long predictEnd = System.nanoTime();
        double predictTimeMs = (predictEnd - predictStart) / 1_000_000.0;
        result.put("predictTimeMs", Math.round(predictTimeMs * 100.0) / 100.0);
        result.put("totalTimeMs", Math.round((trainTimeMs + predictTimeMs) * 100.0) / 100.0);

        // ─── Doğruluk hesaplama ──────────────────────────────────
        if (classifier instanceof BaseAlgorithm) {
            BaseAlgorithm base = (BaseAlgorithm) classifier;
            double accuracy = base.calculateAccuracy(testData);
            result.put("accuracy", Math.round(accuracy * 10000.0) / 10000.0);
            result.put("errorRate", Math.round((1 - accuracy) * 10000.0) / 10000.0);

            // ─── Hata Matrisi ────────────────────────────────────
            Map<String, Map<String, Integer>> confMatrix = base.getConfusionMatrix(testData);
            result.put("confusionMatrix", confMatrix);

            // ─── Sınıflandırma Raporu ────────────────────────────
            Map<String, Map<String, Double>> report = base.getClassificationReport(testData);
            result.put("classificationReport", report);
        }

        // ─── Kategori dağılımı ───────────────────────────────────
        Map<String, Integer> actualDist = new LinkedHashMap<>();
        Map<String, Integer> predictedDist = new LinkedHashMap<>();

        for (int i = 0; i < testData.size(); i++) {
            String actual = testData.get(i).getCategoryName1();
            String predicted = predictions.get(i);
            actualDist.put(actual, actualDist.getOrDefault(actual, 0) + 1);
            predictedDist.put(predicted, predictedDist.getOrDefault(predicted, 0) + 1);
        }
        result.put("actualDistribution", actualDist);
        result.put("predictedDistribution", predictedDist);

        // ─── Test bilgileri ──────────────────────────────────────
        result.put("trainSize", trainData.size());
        result.put("testSize", testData.size());

        return result;
    }

    /**
     * İki modelin sonuçlarını karşılaştırarak JSON string üretir.
     */
    public String compareModelsJSON(Map<String, Object> knnResult, Map<String, Object> dtResult) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"comparison\": {\n");
        sb.append("    \"knn\": ").append(mapToJSON(knnResult)).append(",\n");
        sb.append("    \"decisionTree\": ").append(mapToJSON(dtResult)).append("\n");
        sb.append("  }\n");
        sb.append("}");
        return sb.toString();
    }

    /**
     * Map'i JSON formatına dönüştürür (basit implementasyon).
     */
    @SuppressWarnings("unchecked")
    public static String mapToJSON(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        boolean first = true;

        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escapeJSON(entry.getKey())).append("\":");
            sb.append(valueToJSON(entry.getValue()));
        }

        sb.append("}");
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static String valueToJSON(Object value) {
        if (value == null) {
            return "null";
        } else if (value instanceof String) {
            return "\"" + escapeJSON((String) value) + "\"";
        } else if (value instanceof Number) {
            return value.toString();
        } else if (value instanceof Boolean) {
            return value.toString();
        } else if (value instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) value;
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<String, Object> e : map.entrySet()) {
                if (!first) sb.append(",");
                first = false;
                sb.append("\"").append(escapeJSON(e.getKey())).append("\":");
                sb.append(valueToJSON(e.getValue()));
            }
            sb.append("}");
            return sb.toString();
        } else if (value instanceof List) {
            List<?> list = (List<?>) value;
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : list) {
                if (!first) sb.append(",");
                first = false;
                sb.append(valueToJSON(item));
            }
            sb.append("]");
            return sb.toString();
        }
        return "\"" + escapeJSON(value.toString()) + "\"";
    }

    private static String escapeJSON(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
