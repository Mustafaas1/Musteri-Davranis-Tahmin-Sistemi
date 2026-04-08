package classifier;

import model.UserRecord;
import java.util.*;

/**
 * Karar Ağacı (Decision Tree) Sınıflandırıcı.
 * Veriden otomatik olarak kurallar hiyerarşisi çıkararak çalışır.
 * Information Gain (Entropy tabanlı) ile en iyi dallanma noktaları belirlenir.
 * Recursive yapı ve maxDepth ile overfitting kontrolü sağlanır.
 */
public class DecisionTreeClassifier extends BaseAlgorithm {

    private TreeNode root;     // Ağacın kök düğümü
    private int maxDepth;      // Maksimum ağaç derinliği (overfitting önleme)
    private int minSamples;    // Dallanma için minimum örnek sayısı

    // Feature isimleri (görselleştirme için)
    private static final String[] FEATURE_NAMES = {
        "Gender", "Amount", "Price", "LineNetTotal", "BrandCode", "ClientCode"
    };

    /**
     * Karar Ağacı oluşturucu.
     * @param maxDepth Maksimum derinlik
     */
    public DecisionTreeClassifier(int maxDepth) {
        this.maxDepth = maxDepth;
        this.minSamples = 5; // Varsayılan minimum örnek
    }

    @Override
    public String getName() {
        return "Decision Tree (depth=" + maxDepth + ")";
    }

    /**
     * Eğitim aşaması: Ağacı recursive olarak inşa eder.
     */
    @Override
    public void train(List<UserRecord> trainingData) {
        this.trainingData = new ArrayList<>(trainingData);
        this.root = buildTree(this.trainingData, 0);
    }

    /**
     * Tek bir kayıt için ağacı traverse ederek tahmin yapar.
     */
    @Override
    public String predict(UserRecord user) {
        if (root == null) return "UNKNOWN";
        return traverseTree(root, user);
    }

    /**
     * Ağacı recursive olarak traverse eder.
     */
    private String traverseTree(TreeNode node, UserRecord user) {
        if (node.isLeaf()) {
            return node.getLabel();
        }

        double[] features = user.getFeatures();
        if (features[node.getFeatureIndex()] <= node.getThreshold()) {
            return traverseTree(node.getLeft(), user);
        } else {
            return traverseTree(node.getRight(), user);
        }
    }

    /**
     * Recursive ağaç oluşturma (ID3/C4.5 benzeri).
     * @param data Mevcut düğümdeki veri alt kümesi
     * @param depth Mevcut derinlik
     * @return Oluşturulan ağaç düğümü
     */
    private TreeNode buildTree(List<UserRecord> data, int depth) {
        // Durma koşulları
        if (data.isEmpty()) {
            return new TreeNode("UNKNOWN");
        }

        // Tüm kayıtlar aynı kategoride mi?
        String firstCategory = data.get(0).getCategoryName1();
        boolean allSame = true;
        for (UserRecord record : data) {
            if (!record.getCategoryName1().equals(firstCategory)) {
                allSame = false;
                break;
            }
        }
        if (allSame) {
            return new TreeNode(firstCategory);
        }

        // Maksimum derinliğe ulaşıldı mı veya minimum örnek sayısının altında mı?
        if (depth >= maxDepth || data.size() < minSamples) {
            return new TreeNode(majorityClass(data));
        }

        // En iyi bölme noktasını bul
        int bestFeature = -1;
        double bestThreshold = 0;
        double bestGain = -1;

        int numFeatures = data.get(0).getFeatures().length;

        for (int f = 0; f < numFeatures; f++) {
            // Bu feature'ın benzersiz değerlerini topla
            Set<Double> uniqueValues = new TreeSet<>();
            for (UserRecord record : data) {
                uniqueValues.add(record.getFeatures()[f]);
            }

            // Eşik adaylarını oluştur (ardışık değerlerin ortası)
            List<Double> sortedValues = new ArrayList<>(uniqueValues);
            for (int i = 0; i < sortedValues.size() - 1; i++) {
                double threshold = (sortedValues.get(i) + sortedValues.get(i + 1)) / 2.0;
                double gain = informationGain(data, f, threshold);
                if (gain > bestGain) {
                    bestGain = gain;
                    bestFeature = f;
                    bestThreshold = threshold;
                }
            }
        }

        // Anlamlı bir dallanma bulunamadıysa yaprak düğüm oluştur
        if (bestFeature == -1 || bestGain <= 0.001) {
            return new TreeNode(majorityClass(data));
        }

        // Veriyi böl
        List<UserRecord> leftData = new ArrayList<>();
        List<UserRecord> rightData = new ArrayList<>();

        for (UserRecord record : data) {
            if (record.getFeatures()[bestFeature] <= bestThreshold) {
                leftData.add(record);
            } else {
                rightData.add(record);
            }
        }

        // Bölme anlamsızsa (bir taraf boş) yaprak düğüm
        if (leftData.isEmpty() || rightData.isEmpty()) {
            return new TreeNode(majorityClass(data));
        }

        // Recursive olarak alt ağaçları oluştur
        TreeNode left = buildTree(leftData, depth + 1);
        TreeNode right = buildTree(rightData, depth + 1);

        return new TreeNode(bestFeature, bestThreshold, left, right);
    }

    /**
     * Information Gain hesaplama.
     * IG(S, A) = H(S) - Σ (|Sv|/|S|) * H(Sv)
     * @param data Veri kümesi
     * @param featureIndex Dallanma yapılacak feature
     * @param threshold Eşik değeri
     * @return Information gain değeri
     */
    private double informationGain(List<UserRecord> data, int featureIndex, double threshold) {
        // Ana kümenin entropy'si
        double parentEntropy = entropy(data);

        // Veriyi böl
        List<UserRecord> leftData = new ArrayList<>();
        List<UserRecord> rightData = new ArrayList<>();

        for (UserRecord record : data) {
            if (record.getFeatures()[featureIndex] <= threshold) {
                leftData.add(record);
            } else {
                rightData.add(record);
            }
        }

        if (leftData.isEmpty() || rightData.isEmpty()) {
            return 0.0;
        }

        // Ağırlıklı entropy
        double leftWeight = (double) leftData.size() / data.size();
        double rightWeight = (double) rightData.size() / data.size();

        double childrenEntropy = leftWeight * entropy(leftData) + rightWeight * entropy(rightData);

        return parentEntropy - childrenEntropy;
    }

    /**
     * Entropy (Bilgi Entropisi) hesaplama.
     * H(S) = -Σ p(c) * log2(p(c))
     * @param data Veri kümesi
     * @return Entropy değeri
     */
    private double entropy(List<UserRecord> data) {
        if (data.isEmpty()) return 0.0;

        // Kategori sayılarını hesapla
        HashMap<String, Integer> counts = new HashMap<>();
        for (UserRecord record : data) {
            String cat = record.getCategoryName1();
            counts.put(cat, counts.getOrDefault(cat, 0) + 1);
        }

        double entropy = 0.0;
        int total = data.size();

        for (int count : counts.values()) {
            if (count > 0) {
                double p = (double) count / total;
                entropy -= p * (Math.log(p) / Math.log(2));
            }
        }

        return entropy;
    }

    /**
     * Çoğunluk sınıfını bulma (majority voting).
     * @param data Veri kümesi
     * @return En çok tekrar eden kategori
     */
    private String majorityClass(List<UserRecord> data) {
        HashMap<String, Integer> counts = new HashMap<>();
        for (UserRecord record : data) {
            String cat = record.getCategoryName1();
            counts.put(cat, counts.getOrDefault(cat, 0) + 1);
        }

        String best = null;
        int maxCount = 0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > maxCount) {
                maxCount = entry.getValue();
                best = entry.getKey();
            }
        }
        return best;
    }

    public int getMaxDepth() { return maxDepth; }
    public void setMaxDepth(int maxDepth) { this.maxDepth = maxDepth; }
    public TreeNode getRoot() { return root; }
}
