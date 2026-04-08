package data;

import model.UserRecord;
import java.util.*;

/**
 * Veri ön işleme sınıfı.
 * Label Encoding, Min-Max Normalizasyon ve Train/Test bölme işlemlerini yapar.
 */
public class PreProcessor {

    // Encoding haritaları
    private HashMap<String, Integer> brandCodeMap = new HashMap<>();
    private HashMap<String, Integer> clientCodeMap = new HashMap<>();

    // Min-Max normalizasyon parametreleri
    private double minAmount, maxAmount;
    private double minPrice, maxPrice;
    private double minLineNetTotal, maxLineNetTotal;
    private double minBrandCode, maxBrandCode;
    private double minClientCode, maxClientCode;

    /**
     * Tüm ön işleme adımlarını sırasıyla uygular.
     * @param data Veri seti
     */
    public void processAll(List<UserRecord> data) {
        encode(data);
        computeNormalizationParams(data);
        normalize(data);
    }

    /**
     * Label Encoding: Kategorik verileri sayısal değerlere dönüştürür.
     * - Cinsiyet: E → 1, K → 0
     * - BrandCode: Benzersiz ID ataması (HashMap)
     * - ClientCode: Benzersiz ID ataması (HashMap)
     */
    public void encode(List<UserRecord> data) {
        int brandCounter = 0;
        int clientCounter = 0;

        for (UserRecord record : data) {
            // Cinsiyet encoding
            if (record.getGender().equalsIgnoreCase("E")) {
                record.setGenderEncoded(1);
            } else {
                record.setGenderEncoded(0);
            }

            // BrandCode encoding
            String bCode = record.getBrandCodeRaw();
            if (!brandCodeMap.containsKey(bCode)) {
                brandCodeMap.put(bCode, brandCounter++);
            }
            record.setBrandCodeEncoded(brandCodeMap.get(bCode));

            // ClientCode encoding
            String cCode = record.getClientCode();
            if (!clientCodeMap.containsKey(cCode)) {
                clientCodeMap.put(cCode, clientCounter++);
            }
            record.setClientCodeEncoded(clientCodeMap.get(cCode));
        }

        System.out.println("[PreProcessor] Encoding tamamlandi.");
        System.out.println("  - Benzersiz marka sayisi: " + brandCodeMap.size());
        System.out.println("  - Benzersiz musteri sayisi: " + clientCodeMap.size());
    }

    /**
     * Normalizasyon parametrelerini hesapla (min, max değerler).
     */
    private void computeNormalizationParams(List<UserRecord> data) {
        minAmount = Double.MAX_VALUE; maxAmount = Double.MIN_VALUE;
        minPrice = Double.MAX_VALUE; maxPrice = Double.MIN_VALUE;
        minLineNetTotal = Double.MAX_VALUE; maxLineNetTotal = Double.MIN_VALUE;
        minBrandCode = Double.MAX_VALUE; maxBrandCode = Double.MIN_VALUE;
        minClientCode = Double.MAX_VALUE; maxClientCode = Double.MIN_VALUE;

        for (UserRecord r : data) {
            minAmount = Math.min(minAmount, r.getAmount());
            maxAmount = Math.max(maxAmount, r.getAmount());
            minPrice = Math.min(minPrice, r.getPrice());
            maxPrice = Math.max(maxPrice, r.getPrice());
            minLineNetTotal = Math.min(minLineNetTotal, r.getLineNetTotal());
            maxLineNetTotal = Math.max(maxLineNetTotal, r.getLineNetTotal());
            minBrandCode = Math.min(minBrandCode, r.getBrandCodeEncoded());
            maxBrandCode = Math.max(maxBrandCode, r.getBrandCodeEncoded());
            minClientCode = Math.min(minClientCode, r.getClientCodeEncoded());
            maxClientCode = Math.max(maxClientCode, r.getClientCodeEncoded());
        }
    }

    /**
     * Min-Max Normalizasyon: Tüm sayısal özellikleri [0, 1] arasına çeker.
     * Formül: x_norm = (x - min) / (max - min)
     */
    public void normalize(List<UserRecord> data) {
        for (UserRecord r : data) {
            r.setGenderNorm(r.getGenderEncoded()); // Zaten 0 veya 1
            r.setAmountNorm(minMaxNormalize(r.getAmount(), minAmount, maxAmount));
            r.setPriceNorm(minMaxNormalize(r.getPrice(), minPrice, maxPrice));
            r.setLineNetTotalNorm(minMaxNormalize(r.getLineNetTotal(), minLineNetTotal, maxLineNetTotal));
            r.setBrandCodeNorm(minMaxNormalize(r.getBrandCodeEncoded(), minBrandCode, maxBrandCode));
            r.setClientCodeNorm(minMaxNormalize(r.getClientCodeEncoded(), minClientCode, maxClientCode));
        }

        System.out.println("[PreProcessor] Normalizasyon tamamlandi [0, 1].");
    }

    /**
     * Min-Max normalizasyon formülü.
     */
    private double minMaxNormalize(double value, double min, double max) {
        if (max - min == 0) return 0.0;
        return (value - min) / (max - min);
    }

    /**
     * Veri kümesini eğitim ve test olarak rastgele böler.
     * @param data Tam veri kümesi
     * @param trainRatio Eğitim oranı (Örn: 0.8)
     * @return [0] = eğitim verisi, [1] = test verisi
     */
    @SuppressWarnings("unchecked")
    public List<UserRecord>[] splitData(List<UserRecord> data, double trainRatio) {
        // Veriyi rastgele karıştır
        List<UserRecord> shuffled = new ArrayList<>(data);
        Collections.shuffle(shuffled, new Random(42)); // Tekrarlanabilirlik için seed

        int trainSize = (int) (shuffled.size() * trainRatio);

        List<UserRecord> trainData = new ArrayList<>(shuffled.subList(0, trainSize));
        List<UserRecord> testData = new ArrayList<>(shuffled.subList(trainSize, shuffled.size()));

        System.out.println("[PreProcessor] Veri bolme tamamlandi:");
        System.out.println("  - Egitim seti: " + trainData.size() + " kayit (%"
            + Math.round(trainRatio * 100) + ")");
        System.out.println("  - Test seti: " + testData.size() + " kayit (%"
            + Math.round((1 - trainRatio) * 100) + ")");

        return new List[]{trainData, testData};
    }

    /**
     * Yeni bir kaydı mevcut parametrelerle encode ve normalize eder.
     * (Web arayüzünden gelen tahmin istekleri için)
     */
    public void processNewRecord(UserRecord record) {
        // Gender encoding
        if (record.getGender().equalsIgnoreCase("E")) {
            record.setGenderEncoded(1);
        } else {
            record.setGenderEncoded(0);
        }

        // BrandCode encoding
        String bCode = record.getBrandCodeRaw();
        if (brandCodeMap.containsKey(bCode)) {
            record.setBrandCodeEncoded(brandCodeMap.get(bCode));
        } else {
            record.setBrandCodeEncoded(brandCodeMap.size()); // Yeni kod
        }

        // ClientCode encoding
        String cCode = record.getClientCode();
        if (clientCodeMap.containsKey(cCode)) {
            record.setClientCodeEncoded(clientCodeMap.get(cCode));
        } else {
            record.setClientCodeEncoded(clientCodeMap.size());
        }

        // Normalize
        record.setGenderNorm(record.getGenderEncoded());
        record.setAmountNorm(minMaxNormalize(record.getAmount(), minAmount, maxAmount));
        record.setPriceNorm(minMaxNormalize(record.getPrice(), minPrice, maxPrice));
        record.setLineNetTotalNorm(minMaxNormalize(record.getLineNetTotal(), minLineNetTotal, maxLineNetTotal));
        record.setBrandCodeNorm(minMaxNormalize(record.getBrandCodeEncoded(), minBrandCode, maxBrandCode));
        record.setClientCodeNorm(minMaxNormalize(record.getClientCodeEncoded(), minClientCode, maxClientCode));
    }

    // Getter metotları (API için)
    public HashMap<String, Integer> getBrandCodeMap() { return brandCodeMap; }
    public HashMap<String, Integer> getClientCodeMap() { return clientCodeMap; }
}
