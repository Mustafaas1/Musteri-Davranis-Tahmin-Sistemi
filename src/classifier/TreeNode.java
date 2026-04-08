package classifier;

/**
 * Karar ağacı düğümü (Tree Node).
 * Her düğüm ya bir dallanma noktası (internal node) ya da bir yaprak (leaf node) olabilir.
 */
public class TreeNode {

    // ─── Private Alanlar ──────────────────────────────────────────
    private int featureIndex;      // Hangi feature'a göre dallanma yapılıyor
    private double threshold;      // Dallanma eşik değeri
    private String label;          // Yaprak düğüm ise kategori etiketi
    private TreeNode left;         // Sol dal (feature <= threshold)
    private TreeNode right;        // Sağ dal (feature > threshold)
    private boolean isLeaf;        // Yaprak düğüm mü?

    /**
     * Yaprak düğüm oluşturucu.
     * @param label Tahmin edilecek kategori
     */
    public TreeNode(String label) {
        this.label = label;
        this.isLeaf = true;
        this.left = null;
        this.right = null;
    }

    /**
     * İç düğüm (dallanma noktası) oluşturucu.
     * @param featureIndex Dallanma yapılan özellik indeksi
     * @param threshold Dallanma eşik değeri
     * @param left Sol alt ağaç
     * @param right Sağ alt ağaç
     */
    public TreeNode(int featureIndex, double threshold, TreeNode left, TreeNode right) {
        this.featureIndex = featureIndex;
        this.threshold = threshold;
        this.left = left;
        this.right = right;
        this.isLeaf = false;
        this.label = null;
    }

    // ─── Getter Metotları ────────────────────────────────────────
    public int getFeatureIndex() { return featureIndex; }
    public double getThreshold() { return threshold; }
    public String getLabel() { return label; }
    public TreeNode getLeft() { return left; }
    public TreeNode getRight() { return right; }
    public boolean isLeaf() { return isLeaf; }

    @Override
    public String toString() {
        if (isLeaf) {
            return "Leaf{label=" + label + "}";
        }
        return "Node{feature=" + featureIndex + ", threshold=" + threshold + "}";
    }
}
