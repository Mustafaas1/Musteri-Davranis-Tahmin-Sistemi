# Market Sales ML Classifier

Kocaeli Üniversitesi Bilgisayar Mühendisliği - ProLab 2-2 Projesi

Sıfırdan (kütüphane kullanmadan) Java ile ML sınıflandırma algoritmaları implementasyonu. Market satış verileri üzerinden ürün kategorisi tahmini yapılır.

## Özellikler

- **KNN (K-Nearest Neighbors)** sınıflandırıcı
- **Decision Tree** sınıflandırıcı
- **Veri ön işleme**: Label encoding, Min-Max normalizasyon
- **Model değerlendirme**: Accuracy, Confusion Matrix, çalışma süresi
- **Web Dashboard**: REST API + interaktif web arayüzü

## Proje Yapısı

```
src/
├── Main.java                          # Ana sınıf + REST API (HttpServer)
├── classifier/
│   ├── IClassifier.java               # Sınıflandırıcı arayüzü
│   ├── BaseAlgorithm.java             # Soyut temel sınıf
│   ├── KNNClassifier.java             # KNN implementasyonu
│   ├── DecisionTreeClassifier.java    # Decision Tree implementasyonu
│   └── TreeNode.java                  # Karar ağacı düğümü
├── data/
│   ├── DataLoader.java                # CSV veri yükleme
│   └── PreProcessor.java             # Veri ön işleme
├── evaluation/
│   └── Evaluator.java                 # Model değerlendirme
└── model/
    └── UserRecord.java                # Veri modeli

web/
├── index.html                         # Dashboard arayüzü
├── style.css                          # Stil dosyası
└── app.js                            # Frontend mantığı

data/
└── MarketSalesKocaeli.csv             # Veri seti
```

## Çalıştırma

### Derleme
```bash
javac -d bin src/**/*.java src/Main.java
```

### Çalıştırma
```bash
java -cp bin Main
```

Uygulama `http://localhost:8080` adresinde çalışacaktır.

## Teknolojiler

- **Backend**: Java (JDK 8+), com.sun.net.httpserver
- **Frontend**: HTML5, CSS3, JavaScript (Vanilla)
- **Veri Seti**: MarketSalesKocaeli.csv
