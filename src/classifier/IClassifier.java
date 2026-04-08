package classifier;

import model.UserRecord;
import java.util.List;

/**
 * Sınıflandırma algoritmaları için ortak arayüz (Interface).
 * Soyutlama (Abstraction): Tüm algoritmalar bu arayüzü implemente eder.
 * Çok Biçimlilik (Polymorphism): Farklı algoritmalar aynı metot imzasıyla çağrılabilir.
 */
public interface IClassifier {

    /**
     * Algoritmanın öğrenme aşaması.
     * Eğitim verisi ile model parametreleri oluşturulur.
     * @param trainingData Eğitim veri kümesi
     */
    void train(List<UserRecord> trainingData);

    /**
     * Tek bir kullanıcı/satış kaydı için kategori tahmini.
     * @param user Tahmin yapılacak kayıt
     * @return Tahmin edilen kategori adı (CATEGORY_NAME1)
     */
    String predict(UserRecord user);

    /**
     * Algoritmanın adını döndürür.
     * @return Algoritma adı
     */
    String getName();
}
