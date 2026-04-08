package classifier;

import model.UserRecord;
import java.util.*;

/**
 * K-En Yakın Komşu (KNN) Sınıflandırıcı.
 * "Benzer insanlar benzer ürünleri alır" mantığıyla çalışır.
 * Öklid mesafesi ile en yakın K komşu bulunur, çoğunluk oylaması ile tahmin yapılır.
 */
public class KNNClassifier extends BaseAlgorithm {

    private int k; // Komşu sayısı

    /**
     * KNN Sınıflandırıcı oluşturucu.
     * @param k Komşu sayısı (Örn: 5)
     */
    public KNNClassifier(int k) {
        this.k = k;
    }

    @Override
    public String getName() {
        return "KNN (K=" + k + ")";
    }

    /**
     * Eğitim aşaması: KNN'de eğitim, veriyi saklamaktan ibarettir (lazy learning).
     */
    @Override
    public void train(List<UserRecord> trainingData) {
        this.trainingData = new ArrayList<>(trainingData);
    }

    /**
     * Tek bir kayıt için kategori tahmini yapar.
     * 1. Tüm eğitim verileriyle mesafe hesaplanır.
     * 2. En yakın K komşu PriorityQueue ile bulunur.
     * 3. Çoğunluk oylaması ile kategori belirlenir.
     */
    @Override
    public String predict(UserRecord user) {
        if (trainingData == null || trainingData.isEmpty()) {
            return "UNKNOWN";
        }

        double[] userFeatures = user.getFeatures();

        // PriorityQueue: en küçük mesafeler önce gelsin
        // Her eleman: [mesafe, index]
        PriorityQueue<double[]> pq = new PriorityQueue<>(
            trainingData.size(),
            (a, b) -> Double.compare(a[0], b[0])
        );

        for (int i = 0; i < trainingData.size(); i++) {
            double distance = euclideanDistance(userFeatures, trainingData.get(i).getFeatures());
            pq.offer(new double[]{distance, i});
        }

        // En yakın K komşunun kategorilerini topla
        HashMap<String, Integer> categoryVotes = new HashMap<>();
        int count = 0;
        while (!pq.isEmpty() && count < k) {
            double[] top = pq.poll();
            int index = (int) top[1];
            String category = trainingData.get(index).getCategoryName1();
            categoryVotes.put(category, categoryVotes.getOrDefault(category, 0) + 1);
            count++;
        }

        // Çoğunluk oylaması: en çok oy alan kategori
        String bestCategory = null;
        int maxVotes = 0;
        for (Map.Entry<String, Integer> entry : categoryVotes.entrySet()) {
            if (entry.getValue() > maxVotes) {
                maxVotes = entry.getValue();
                bestCategory = entry.getKey();
            }
        }

        return bestCategory;
    }

    /**
     * Öklid Mesafesi hesaplama.
     * d(a, b) = sqrt(Σ(ai - bi)²)
     * @param a İlk feature vektörü
     * @param b İkinci feature vektörü
     * @return Öklid mesafesi
     */
    private double euclideanDistance(double[] a, double[] b) {
        double sum = 0.0;
        int len = Math.min(a.length, b.length);
        for (int i = 0; i < len; i++) {
            double diff = a[i] - b[i];
            sum += diff * diff;
        }
        return Math.sqrt(sum);
    }

    public int getK() { return k; }
    public void setK(int k) { this.k = k; }
}
