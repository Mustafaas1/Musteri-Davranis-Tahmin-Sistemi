package model;

/**
 * Veri kümesindeki her bir satış işlemini temsil eden sınıf.
 * Kapsülleme (Encapsulation): Tüm alanlar private, erişim getter ile sağlanır.
 */
public class UserRecord {

    // ─── Private Alanlar ──────────────────────────────────────────
    private int id;
    private String itemCode;
    private String itemName;
    private String ficheNo;
    private String date;
    private double amount;
    private double price;
    private double lineNetTotal;
    private double lineNet;
    private String clientCode;
    private String brandCodeRaw;   // Ham marka kodu (metin)
    private String brand;
    private String categoryName1;  // Hedef (Target) alan
    private String categoryName2;
    private String categoryName3;
    private String gender;         // "E" veya "K"

    // ─── Encode edilmiş / normalize edilmiş alanlar ───────────────
    private int genderEncoded;      // E → 1, K → 0
    private int brandCodeEncoded;   // Label encoding ile sayısal
    private int clientCodeEncoded;  // Label encoding ile sayısal

    // Normalize edilmiş feature değerleri
    private double amountNorm;
    private double priceNorm;
    private double lineNetTotalNorm;
    private double genderNorm;
    private double brandCodeNorm;
    private double clientCodeNorm;

    // ─── Yapıcı Metot (Constructor) ──────────────────────────────
    public UserRecord(int id, String itemCode, String itemName, String ficheNo,
                      String date, double amount, double price, double lineNetTotal,
                      double lineNet, String clientCode, String brandCodeRaw,
                      String brand, String categoryName1, String categoryName2,
                      String categoryName3, String gender) {
        this.id = id;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.ficheNo = ficheNo;
        this.date = date;
        this.amount = amount;
        this.price = price;
        this.lineNetTotal = lineNetTotal;
        this.lineNet = lineNet;
        this.clientCode = clientCode;
        this.brandCodeRaw = brandCodeRaw;
        this.brand = brand;
        this.categoryName1 = categoryName1;
        this.categoryName2 = categoryName2;
        this.categoryName3 = categoryName3;
        this.gender = gender;
    }

    // ─── Getter Metotları ────────────────────────────────────────
    public int getId() { return id; }
    public String getItemCode() { return itemCode; }
    public String getItemName() { return itemName; }
    public String getFicheNo() { return ficheNo; }
    public String getDate() { return date; }
    public double getAmount() { return amount; }
    public double getPrice() { return price; }
    public double getLineNetTotal() { return lineNetTotal; }
    public double getLineNet() { return lineNet; }
    public String getClientCode() { return clientCode; }
    public String getBrandCodeRaw() { return brandCodeRaw; }
    public String getBrand() { return brand; }
    public String getCategoryName1() { return categoryName1; }
    public String getCategoryName2() { return categoryName2; }
    public String getCategoryName3() { return categoryName3; }
    public String getGender() { return gender; }

    public int getGenderEncoded() { return genderEncoded; }
    public int getBrandCodeEncoded() { return brandCodeEncoded; }
    public int getClientCodeEncoded() { return clientCodeEncoded; }

    public double getAmountNorm() { return amountNorm; }
    public double getPriceNorm() { return priceNorm; }
    public double getLineNetTotalNorm() { return lineNetTotalNorm; }
    public double getGenderNorm() { return genderNorm; }
    public double getBrandCodeNorm() { return brandCodeNorm; }
    public double getClientCodeNorm() { return clientCodeNorm; }

    // ─── Setter Metotları (encode/normalize için) ────────────────
    public void setGenderEncoded(int val) { this.genderEncoded = val; }
    public void setBrandCodeEncoded(int val) { this.brandCodeEncoded = val; }
    public void setClientCodeEncoded(int val) { this.clientCodeEncoded = val; }

    public void setAmountNorm(double val) { this.amountNorm = val; }
    public void setPriceNorm(double val) { this.priceNorm = val; }
    public void setLineNetTotalNorm(double val) { this.lineNetTotalNorm = val; }
    public void setGenderNorm(double val) { this.genderNorm = val; }
    public void setBrandCodeNorm(double val) { this.brandCodeNorm = val; }
    public void setClientCodeNorm(double val) { this.clientCodeNorm = val; }

    /**
     * Normalize edilmiş feature vektörünü döndürür.
     * KNN mesafe hesaplaması ve Decision Tree dallanması için kullanılır.
     * Features: [genderNorm, amountNorm, priceNorm, lineNetTotalNorm, brandCodeNorm, clientCodeNorm]
     */
    public double[] getFeatures() {
        return new double[] {
            genderNorm,
            amountNorm,
            priceNorm,
            lineNetTotalNorm,
            brandCodeNorm,
            clientCodeNorm
        };
    }

    /**
     * Encode edilmiş (normalize edilmemiş) feature vektörünü döndürür.
     * Decision Tree dallanma kriteri için kullanılabilir.
     */
    public double[] getRawEncodedFeatures() {
        return new double[] {
            genderEncoded,
            amount,
            price,
            lineNetTotal,
            brandCodeEncoded,
            clientCodeEncoded
        };
    }

    @Override
    public String toString() {
        return "UserRecord{id=" + id + ", client=" + clientCode +
               ", gender=" + gender + ", brand=" + brand +
               ", category=" + categoryName1 +
               ", lineNetTotal=" + lineNetTotal + "}";
    }
}
