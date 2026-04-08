package data;

import model.UserRecord;
import java.io.*;
import java.util.*;

/**
 * CSV veri dosyasını okuyup UserRecord nesnelerine dönüştüren sınıf.
 * Exception Handling ile hata yönetimi sağlanır.
 */
public class DataLoader {

    /**
     * CSV dosyasını okuyup UserRecord listesi döndürür.
     * @param filePath CSV dosyasının yolu
     * @return ArrayList<UserRecord> veri listesi
     * @throws IOException Dosya okunamadığında
     */
    public ArrayList<UserRecord> loadCSV(String filePath) throws IOException {
        ArrayList<UserRecord> records = new ArrayList<>();
        BufferedReader reader = null;

        try {
            reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(filePath), "UTF-8"));

            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new IOException("CSV dosyasi bos!");
            }

            System.out.println("[DataLoader] Basliklar: " + headerLine);

            String line;
            int lineNumber = 1;
            int skipped = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                try {
                    // CSV satırını parçala (virgülle ayrılmış, tırnak içinde virgül olabilir)
                    String[] parts = parseCSVLine(line);

                    // Minimum sütun kontrolü
                    if (parts.length < 18) {
                        skipped++;
                        continue;
                    }

                    // Boş/null kontrol - kritik alanlar
                    if (isNullOrEmpty(parts[0]) || isNullOrEmpty(parts[5]) ||
                        isNullOrEmpty(parts[7]) || isNullOrEmpty(parts[9]) ||
                        isNullOrEmpty(parts[10]) || isNullOrEmpty(parts[12]) ||
                        isNullOrEmpty(parts[17])) {
                        skipped++;
                        continue;
                    }

                    // Sayısal alanları parse et (hatalı veri tipi kontrolü)
                    int id = Integer.parseInt(parts[0].trim());
                    double amount = parseDouble(parts[5].trim());
                    double price = parseDouble(parts[6].trim());
                    double lineNetTotal = parseDouble(parts[7].trim());
                    double lineNet = parseDouble(parts[8].trim());

                    UserRecord record = new UserRecord(
                        id,
                        parts[1].trim(),                    // ITEMCODE
                        parts[2].trim(),                    // ITEMNAME
                        parts[3].trim(),                    // FICHENO
                        parts[4].trim(),                    // DATE_
                        amount,                             // AMOUNT
                        price,                              // PRICE
                        lineNetTotal,                       // LINENETTOTAL
                        lineNet,                            // LINENET
                        parts[9].trim(),                    // CLIENTCODE
                        parts[10].trim(),                   // BRANDCODE
                        parts[11].trim(),                   // BRAND
                        parts[12].trim(),                   // CATEGORY_NAME1 (Hedef)
                        parts.length > 13 ? parts[13].trim() : "",  // CATEGORY_NAME2
                        parts.length > 14 ? parts[14].trim() : "",  // CATEGORY_NAME3
                        parts[17].trim()                    // GENDER
                    );

                    records.add(record);

                } catch (NumberFormatException e) {
                    skipped++;
                    // Sayı formatı hatası - satır atlandı
                } catch (ArrayIndexOutOfBoundsException e) {
                    skipped++;
                    // Eksik sütun - satır atlandı
                }
            }

            System.out.println("[DataLoader] Toplam " + records.size() + " kayit yuklendi.");
            System.out.println("[DataLoader] " + skipped + " satir atlanildi (eksik/hatali veri).");

        } catch (FileNotFoundException e) {
            throw new FileNotFoundException("Dosya bulunamadi: " + filePath);
        } finally {
            if (reader != null) {
                reader.close();
            }
        }

        return records;
    }

    /**
     * CSV satırını parçalar (tırnak içindeki virgülleri dikkate alır).
     */
    private String[] parseCSVLine(String line) {
        List<String> result = new ArrayList<>();
        boolean inQuotes = false;
        StringBuilder current = new StringBuilder();

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());

        return result.toArray(new String[0]);
    }

    /**
     * String'i double'a çevirmeyi dener, hata durumunda 0.0 döndürür.
     */
    private double parseDouble(String value) {
        if (isNullOrEmpty(value)) return 0.0;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    /**
     * Null veya boş string kontrolü.
     */
    private boolean isNullOrEmpty(String value) {
        return value == null || value.trim().isEmpty() || value.trim().equalsIgnoreCase("None");
    }
}
