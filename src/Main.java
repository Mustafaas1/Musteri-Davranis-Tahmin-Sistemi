import model.UserRecord;
import data.DataLoader;
import data.PreProcessor;
import classifier.*;
import evaluation.Evaluator;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.file.*;
import java.util.*;

/**
 * Ana program sınıfı.
 * Veri yükleme, ön işleme, model eğitimi, değerlendirme ve HTTP API sunucusu.
 */
public class Main {

    // ─── Paylaşılan durum (API handler'lar için) ──────────────────
    private static DataLoader dataLoader = new DataLoader();
    private static PreProcessor preProcessor = new PreProcessor();
    private static List<UserRecord> allData;
    private static List<UserRecord> trainData;
    private static List<UserRecord> testData;
    private static KNNClassifier knnClassifier;
    private static DecisionTreeClassifier dtClassifier;
    private static Evaluator evaluator = new Evaluator();
    private static Map<String, Object> knnResult;
    private static Map<String, Object> dtResult;
    private static boolean modelsReady = false;

    public static void main(String[] args) {
        try {
            System.out.println("=================================================");
            System.out.println("  KNN & Karar Agaci - Urun Kategorisi Tahmini");
            System.out.println("  Kocaeli Universitesi - ProLab II Proje 2");
            System.out.println("=================================================\n");

            // Varsayılan parametreler
            int kValue = 5;
            int maxDepth = 10;
            double trainRatio = 0.80;
            String csvPath = "data/MarketSalesKocaeli.csv";

            // Komut satırı argümanları
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--k": kValue = Integer.parseInt(args[++i]); break;
                    case "--depth": maxDepth = Integer.parseInt(args[++i]); break;
                    case "--ratio": trainRatio = Double.parseDouble(args[++i]); break;
                    case "--data": csvPath = args[++i]; break;
                }
            }

            // ─── 1. Veri Yükleme ─────────────────────────────────
            System.out.println("--- 1. Veri Yukleme ---");
            allData = dataLoader.loadCSV(csvPath);

            if (allData.isEmpty()) {
                System.err.println("HATA: Veri kumesi bos! CSV dosyasini kontrol edin.");
                return;
            }

            // ─── 2. Veri Ön İşleme ──────────────────────────────
            System.out.println("\n--- 2. Veri On Isleme ---");
            preProcessor.processAll(allData);

            // Kategori dağılımını göster
            System.out.println("\n  Kategori dagilimi:");
            Map<String, Integer> catDist = new TreeMap<>();
            for (UserRecord r : allData) {
                catDist.put(r.getCategoryName1(),
                    catDist.getOrDefault(r.getCategoryName1(), 0) + 1);
            }
            for (Map.Entry<String, Integer> e : catDist.entrySet()) {
                System.out.printf("    %-25s : %d (%%%.1f)%n",
                    e.getKey(), e.getValue(),
                    100.0 * e.getValue() / allData.size());
            }

            // ─── 3. Train/Test Bölme ─────────────────────────────
            System.out.println("\n--- 3. Veri Bolme ---");
            List<UserRecord>[] splits = preProcessor.splitData(allData, trainRatio);
            trainData = splits[0];
            testData = splits[1];

            // ─── 4. Model Eğitimi & Değerlendirme ────────────────
            System.out.println("\n--- 4. Model Egitimi & Degerlendirme ---");

            // KNN
            System.out.println("\n[KNN] K=" + kValue + " ile egitim basladi...");
            knnClassifier = new KNNClassifier(kValue);
            knnResult = evaluator.evaluate(knnClassifier, trainData, testData);
            System.out.printf("[KNN] Dogruluk: %.2f%%%n", (double) knnResult.get("accuracy") * 100);
            System.out.printf("[KNN] Egitim suresi: %.2f ms%n", (double) knnResult.get("trainTimeMs"));
            System.out.printf("[KNN] Tahmin suresi: %.2f ms%n", (double) knnResult.get("predictTimeMs"));

            // Decision Tree
            System.out.println("\n[DT] maxDepth=" + maxDepth + " ile egitim basladi...");
            dtClassifier = new DecisionTreeClassifier(maxDepth);
            dtResult = evaluator.evaluate(dtClassifier, trainData, testData);
            System.out.printf("[DT] Dogruluk: %.2f%%%n", (double) dtResult.get("accuracy") * 100);
            System.out.printf("[DT] Egitim suresi: %.2f ms%n", (double) dtResult.get("trainTimeMs"));
            System.out.printf("[DT] Tahmin suresi: %.2f ms%n", (double) dtResult.get("predictTimeMs"));

            modelsReady = true;

            // ─── 5. HTTP Sunucu Başlatma ─────────────────────────
            System.out.println("\n--- 5. Web Sunucu Baslatiliyor ---");
            startHTTPServer(8080);

        } catch (Exception e) {
            System.err.println("KRITIK HATA: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * HTTP sunucusu başlatır (Java dahili HttpServer).
     */
    private static void startHTTPServer(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // API endpoints
        server.createContext("/api/results", new ResultsHandler());
        server.createContext("/api/train", new TrainHandler());
        server.createContext("/api/predict", new PredictHandler());

        // Statik dosya sunucusu (web arayüzü)
        server.createContext("/", new StaticFileHandler());

        server.setExecutor(null);
        server.start();

        System.out.println("  Sunucu baslatildi: http://localhost:" + port);
        System.out.println("  Web arayuzu: http://localhost:" + port + "/index.html");
        System.out.println("\n  Durdurmak icin Ctrl+C'ye basin.\n");
    }

    // ═══════════════════════════════════════════════════════════════
    // HTTP HANDLER'LAR
    // ═══════════════════════════════════════════════════════════════

    /**
     * GET /api/results - Mevcut model sonuçlarını JSON olarak döndürür.
     */
    static class ResultsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCORSHeaders(exchange);
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!modelsReady) {
                sendJSON(exchange, 503, "{\"error\":\"Modeller henuz hazir degil\"}");
                return;
            }

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "success");
            response.put("knn", knnResult);
            response.put("decisionTree", dtResult);

            // Genel istatistikler
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("totalRecords", allData.size());
            stats.put("trainSize", trainData.size());
            stats.put("testSize", testData.size());

            // Kategori dağılımı
            Map<String, Integer> catDist = new TreeMap<>();
            for (UserRecord r : allData) {
                catDist.put(r.getCategoryName1(),
                    catDist.getOrDefault(r.getCategoryName1(), 0) + 1);
            }
            stats.put("categoryDistribution", catDist);
            response.put("dataStats", stats);

            String json = Evaluator.mapToJSON(response);
            sendJSON(exchange, 200, json);
        }
    }

    /**
     * POST /api/train - Yeni parametrelerle modelleri yeniden eğitir.
     * Body: {"k": 5, "maxDepth": 10, "trainRatio": 0.8}
     */
    static class TrainHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCORSHeaders(exchange);
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                sendJSON(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }

            try {
                // Request body'yi oku
                String body = new String(exchange.getRequestBody().readAllBytes(), "UTF-8");
                int k = extractIntParam(body, "k", 5);
                int maxDepth = extractIntParam(body, "maxDepth", 10);
                double trainRatio = extractDoubleParam(body, "trainRatio", 0.8);

                // Parametrelerin geçerliliğini kontrol et
                if (k < 1 || k > 50) k = 5;
                if (maxDepth < 1 || maxDepth > 30) maxDepth = 10;
                if (trainRatio < 0.5 || trainRatio > 0.95) trainRatio = 0.8;

                // Veriyi yeniden bol
                List<UserRecord>[] splits = preProcessor.splitData(allData, trainRatio);
                trainData = splits[0];
                testData = splits[1];

                // KNN
                knnClassifier = new KNNClassifier(k);
                knnResult = evaluator.evaluate(knnClassifier, trainData, testData);

                // Decision Tree
                dtClassifier = new DecisionTreeClassifier(maxDepth);
                dtResult = evaluator.evaluate(dtClassifier, trainData, testData);

                modelsReady = true;

                // Sonuçları döndür
                Map<String, Object> response = new LinkedHashMap<>();
                response.put("status", "success");
                response.put("knn", knnResult);
                response.put("decisionTree", dtResult);

                Map<String, Object> params = new LinkedHashMap<>();
                params.put("k", k);
                params.put("maxDepth", maxDepth);
                params.put("trainRatio", trainRatio);
                response.put("parameters", params);

                Map<String, Object> stats = new LinkedHashMap<>();
                stats.put("totalRecords", allData.size());
                stats.put("trainSize", trainData.size());
                stats.put("testSize", testData.size());
                Map<String, Integer> catDist = new TreeMap<>();
                for (UserRecord r : allData) {
                    catDist.put(r.getCategoryName1(),
                        catDist.getOrDefault(r.getCategoryName1(), 0) + 1);
                }
                stats.put("categoryDistribution", catDist);
                response.put("dataStats", stats);

                String json = Evaluator.mapToJSON(response);
                sendJSON(exchange, 200, json);

            } catch (Exception e) {
                sendJSON(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        }
    }

    /**
     * POST /api/predict - Tek bir kayıt için tahmin yapar.
     */
    static class PredictHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCORSHeaders(exchange);
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!modelsReady) {
                sendJSON(exchange, 503, "{\"error\":\"Modeller henuz hazir degil\"}");
                return;
            }

            try {
                String body = new String(exchange.getRequestBody().readAllBytes(), "UTF-8");

                String gender = extractStringParam(body, "gender", "E");
                double amount = extractDoubleParam(body, "amount", 1.0);
                double price = extractDoubleParam(body, "price", 5.0);
                double lineNetTotal = extractDoubleParam(body, "lineNetTotal", 5.0);
                String brandCode = extractStringParam(body, "brandCode", "44");
                String clientCode = extractStringParam(body, "clientCode", "100000");

                UserRecord newRecord = new UserRecord(
                    0, "", "", "", "", amount, price, lineNetTotal, lineNetTotal,
                    clientCode, brandCode, "", "", "", "", gender
                );

                preProcessor.processNewRecord(newRecord);

                String knnPrediction = knnClassifier.predict(newRecord);
                String dtPrediction = dtClassifier.predict(newRecord);

                Map<String, Object> response = new LinkedHashMap<>();
                response.put("status", "success");
                response.put("knnPrediction", knnPrediction);
                response.put("dtPrediction", dtPrediction);

                String json = Evaluator.mapToJSON(response);
                sendJSON(exchange, 200, json);

            } catch (Exception e) {
                sendJSON(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        }
    }

    /**
     * Statik dosya sunucusu - web/ klasöründen dosya servisi.
     */
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) path = "/index.html";

            File file = new File("web" + path);
            if (!file.exists() || file.isDirectory()) {
                String response = "404 Not Found";
                exchange.sendResponseHeaders(404, response.length());
                exchange.getResponseBody().write(response.getBytes());
                exchange.getResponseBody().close();
                return;
            }

            String contentType = getContentType(path);
            exchange.getResponseHeaders().set("Content-Type", contentType);

            byte[] content = Files.readAllBytes(file.toPath());
            exchange.sendResponseHeaders(200, content.length);
            exchange.getResponseBody().write(content);
            exchange.getResponseBody().close();
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // YARDIMCI METOTLAR
    // ═══════════════════════════════════════════════════════════════

    private static void addCORSHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private static void sendJSON(HttpExchange exchange, int code, String json) throws IOException {
        byte[] bytes = json.getBytes("UTF-8");
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(code, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.getResponseBody().close();
    }

    private static String getContentType(String path) {
        if (path.endsWith(".html")) return "text/html; charset=UTF-8";
        if (path.endsWith(".css")) return "text/css; charset=UTF-8";
        if (path.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (path.endsWith(".json")) return "application/json; charset=UTF-8";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }

    // Basit JSON parametre ayıklama (kütüphane kullanmadan)
    private static int extractIntParam(String json, String key, int defaultValue) {
        try {
            String pattern = "\"" + key + "\"";
            int idx = json.indexOf(pattern);
            if (idx == -1) return defaultValue;
            idx = json.indexOf(":", idx) + 1;
            StringBuilder num = new StringBuilder();
            for (int i = idx; i < json.length(); i++) {
                char c = json.charAt(i);
                if (Character.isDigit(c) || c == '-') num.append(c);
                else if (num.length() > 0) break;
            }
            return num.length() > 0 ? Integer.parseInt(num.toString()) : defaultValue;
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private static double extractDoubleParam(String json, String key, double defaultValue) {
        try {
            String pattern = "\"" + key + "\"";
            int idx = json.indexOf(pattern);
            if (idx == -1) return defaultValue;
            idx = json.indexOf(":", idx) + 1;
            StringBuilder num = new StringBuilder();
            for (int i = idx; i < json.length(); i++) {
                char c = json.charAt(i);
                if (Character.isDigit(c) || c == '.' || c == '-') num.append(c);
                else if (num.length() > 0) break;
            }
            return num.length() > 0 ? Double.parseDouble(num.toString()) : defaultValue;
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private static String extractStringParam(String json, String key, String defaultValue) {
        try {
            String pattern = "\"" + key + "\"";
            int idx = json.indexOf(pattern);
            if (idx == -1) return defaultValue;
            idx = json.indexOf(":", idx) + 1;
            int start = json.indexOf("\"", idx) + 1;
            int end = json.indexOf("\"", start);
            return (start > 0 && end > start) ? json.substring(start, end) : defaultValue;
        } catch (Exception e) {
            return defaultValue;
        }
    }
}
