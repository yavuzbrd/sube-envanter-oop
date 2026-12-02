package app;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import db.Baglanti;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.ElektronikUrun;
import model.GidaUrun;
import model.Sube;
import model.Urun;

public class SunucuApp {
    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        server.createContext("/", SunucuApp::statikDosyaSun);
        server.createContext("/api/subeler", SunucuApp::subeleriGetir);
        server.createContext("/api/urunler", SunucuApp::urunleriYonet);
        server.createContext("/api/satis", SunucuApp::satisYap);
        server.createContext("/api/satislar", SunucuApp::satislariGetir);

        server.setExecutor(null);
        server.start();
        System.out.println("Sunucu calisiyor: http://localhost:" + PORT);
    }

    private static void statikDosyaSun(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) {
            path = "/index.html";
        }
        Path dosyaYolu = Path.of("web" + path).normalize();
        if (!dosyaYolu.startsWith(Path.of("web")) || !Files.exists(dosyaYolu) || Files.isDirectory(dosyaYolu)) {
            cevapGonder(exchange, 404, "text/plain; charset=utf-8", "Dosya bulunamadi");
            return;
        }

        String contentType = "text/plain; charset=utf-8";
        if (path.endsWith(".html")) contentType = "text/html; charset=utf-8";
        else if (path.endsWith(".css")) contentType = "text/css; charset=utf-8";
        else if (path.endsWith(".js")) contentType = "application/javascript; charset=utf-8";

        byte[] icerik = Files.readAllBytes(dosyaYolu);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, icerik.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(icerik);
        }
    }

    private static void subeleriGetir(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            cevapGonder(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
            return;
        }
        List<Sube> subeler = new ArrayList<>();
        String sql = "SELECT id, sube_adi, sehir FROM subeler ORDER BY id";
        try (Connection conn = Baglanti.baglan();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                subeler.add(new Sube(rs.getInt("id"), rs.getString("sube_adi"), rs.getString("sehir")));
            }
        } catch (SQLException e) {
            cevapGonder(exchange, 500, "application/json; charset=utf-8", "{\"error\":\"" + jsonKacis(e.getMessage()) + "\"}");
            return;
        }

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < subeler.size(); i++) {
            Sube s = subeler.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(s.getId())
              .append(",\"subeAdi\":\"").append(jsonKacis(s.getSubeAdi())).append("\"")
              .append(",\"sehir\":\"").append(jsonKacis(s.getSehir())).append("\"}");
        }
        sb.append("]");
        cevapGonder(exchange, 200, "application/json; charset=utf-8", sb.toString());
    }

    private static void urunleriYonet(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        if ("GET".equalsIgnoreCase(method)) {
            String query = exchange.getRequestURI().getRawQuery();
            Integer subeFilter = null;
            if (query != null && query.startsWith("subeId=")) {
                String val = query.substring("subeId=".length());
                if (!val.isEmpty() && !val.equals("all")) {
                    subeFilter = Integer.parseInt(val);
                }
            }

            List<Urun> urunler = new ArrayList<>();
            Map<Integer, String> subeAdlari = new HashMap<>();

            try (Connection conn = Baglanti.baglan()) {
                try (PreparedStatement psSube = conn.prepareStatement("SELECT id, sube_adi FROM subeler");
                     ResultSet rsSube = psSube.executeQuery()) {
                    while (rsSube.next()) {
                        subeAdlari.put(rsSube.getInt("id"), rsSube.getString("sube_adi"));
                    }
                }

                String sql = "SELECT id, sube_id, ad, kategori, birim_fiyat, stok_adedi, garanti_ay, son_kullanma_tarihi FROM urunler";
                if (subeFilter != null) {
                    sql += " WHERE sube_id = ?";
                }
                sql += " ORDER BY id DESC";

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    if (subeFilter != null) {
                        ps.setInt(1, subeFilter);
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            String kategori = rs.getString("kategori");
                            Urun u;
                            if ("ELEKTRONIK".equalsIgnoreCase(kategori)) {
                                u = new ElektronikUrun(
                                        rs.getInt("id"),
                                        rs.getInt("sube_id"),
                                        rs.getString("ad"),
                                        rs.getDouble("birim_fiyat"),
                                        rs.getInt("stok_adedi"),
                                        rs.getInt("garanti_ay")
                                );
                            } else {
                                String skt = rs.getString("son_kullanma_tarihi");
                                u = new GidaUrun(
                                        rs.getInt("id"),
                                        rs.getInt("sube_id"),
                                        rs.getString("ad"),
                                        rs.getDouble("birim_fiyat"),
                                        rs.getInt("stok_adedi"),
                                        skt != null ? skt : "-"
                                );
                            }
                            urunler.add(u);
                        }
                    }
                }
            } catch (SQLException e) {
                cevapGonder(exchange, 500, "application/json; charset=utf-8", "{\"error\":\"" + jsonKacis(e.getMessage()) + "\"}");
                return;
            }

            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < urunler.size(); i++) {
                Urun u = urunler.get(i);
                if (i > 0) sb.append(",");
                String subeAdi = subeAdlari.getOrDefault(u.getSubeId(), "Sube #" + u.getSubeId());
                double ornekSatis1 = u.hesaplaSatisTutari(1);
                double ornekSatis5 = u.hesaplaSatisTutari(5);

                sb.append("{\"id\":").append(u.getId())
                  .append(",\"subeId\":").append(u.getSubeId())
                  .append(",\"subeAdi\":\"").append(jsonKacis(subeAdi)).append("\"")
                  .append(",\"ad\":\"").append(jsonKacis(u.getAd())).append("\"")
                  .append(",\"kategori\":\"").append(jsonKacis(u.getKategori())).append("\"")
                  .append(",\"birimFiyat\":").append(u.getBirimFiyat())
                  .append(",\"stokAdedi\":").append(u.getStokAdedi())
                  .append(",\"ozetBilgi\":\"").append(jsonKacis(u.ozetBilgi())).append("\"")
                  .append(",\"birimKdvliFiyat\":").append(String.format(java.util.Locale.US, "%.2f", ornekSatis1))
                  .append(",\"besAdetFiyati\":").append(String.format(java.util.Locale.US, "%.2f", ornekSatis5))
                  .append("}");
            }
            sb.append("]");
            cevapGonder(exchange, 200, "application/json; charset=utf-8", sb.toString());
        } else if ("POST".equalsIgnoreCase(method)) {
            String body = bodyOku(exchange);
            int subeId = jsonInt(body, "subeId", 1);
            String ad = jsonStr(body, "ad", "Yeni Urun").trim();
            String kategori = jsonStr(body, "kategori", "ELEKTRONIK").trim().toUpperCase();
            double birimFiyat = jsonDouble(body, "birimFiyat", 100.0);
            int stokAdedi = jsonInt(body, "stokAdedi", 10);
            Integer garantiAy = "ELEKTRONIK".equals(kategori) ? jsonInt(body, "garantiAy", 24) : null;
            String skt = "GIDA".equals(kategori) ? jsonStr(body, "sonKullanmaTarihi", "2027-12-31").trim() : null;

            if (ad.isEmpty() || birimFiyat <= 0 || stokAdedi < 0) {
                cevapGonder(exchange, 400, "application/json; charset=utf-8", "{\"error\":\"Gecersiz urun bilgileri\"}");
                return;
            }

            String sql = "INSERT INTO urunler (sube_id, ad, kategori, birim_fiyat, stok_adedi, garanti_ay, son_kullanma_tarihi) VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = Baglanti.baglan();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, subeId);
                ps.setString(2, ad);
                ps.setString(3, "GIDA".equals(kategori) ? "GIDA" : "ELEKTRONIK");
                ps.setDouble(4, birimFiyat);
                ps.setInt(5, stokAdedi);
                if (garantiAy != null) ps.setInt(6, garantiAy); else ps.setNull(6, java.sql.Types.INTEGER);
                if (skt != null && !skt.isEmpty()) ps.setDate(7, java.sql.Date.valueOf(skt)); else ps.setNull(7, java.sql.Types.DATE);
                ps.executeUpdate();
            } catch (Exception e) {
                cevapGonder(exchange, 500, "application/json; charset=utf-8", "{\"error\":\"" + jsonKacis(e.getMessage()) + "\"}");
                return;
            }

            cevapGonder(exchange, 201, "application/json; charset=utf-8", "{\"mesaj\":\"Urun eklendi\"}");
        } else if ("DELETE".equalsIgnoreCase(method)) {
            String query = exchange.getRequestURI().getRawQuery();
            if (query == null || !query.startsWith("id=")) {
                cevapGonder(exchange, 400, "application/json; charset=utf-8", "{\"error\":\"id gerekli\"}");
                return;
            }
            int id = Integer.parseInt(query.substring("id=".length()));
            try (Connection conn = Baglanti.baglan();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM urunler WHERE id = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            } catch (SQLException e) {
                cevapGonder(exchange, 500, "application/json; charset=utf-8", "{\"error\":\"" + jsonKacis(e.getMessage()) + "\"}");
                return;
            }
            cevapGonder(exchange, 200, "application/json; charset=utf-8", "{\"mesaj\":\"Urun silindi\"}");
        } else {
            cevapGonder(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
        }
    }

    private static void satisYap(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            cevapGonder(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
            return;
        }
        String body = bodyOku(exchange);
        int urunId = jsonInt(body, "urunId", -1);
        int adet = jsonInt(body, "adet", 1);

        if (urunId <= 0 || adet <= 0) {
            cevapGonder(exchange, 400, "application/json; charset=utf-8", "{\"error\":\"Gecersiz satis adedi\"}");
            return;
        }

        try (Connection conn = Baglanti.baglan()) {
            conn.setAutoCommit(false);
            try {
                Urun urun = null;
                String secSql = "SELECT id, sube_id, ad, kategori, birim_fiyat, stok_adedi, garanti_ay, son_kullanma_tarihi FROM urunler WHERE id = ? FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(secSql)) {
                    ps.setInt(1, urunId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            String kategori = rs.getString("kategori");
                            if ("ELEKTRONIK".equalsIgnoreCase(kategori)) {
                                urun = new ElektronikUrun(
                                        rs.getInt("id"), rs.getInt("sube_id"), rs.getString("ad"),
                                        rs.getDouble("birim_fiyat"), rs.getInt("stok_adedi"), rs.getInt("garanti_ay")
                                );
                            } else {
                                String skt = rs.getString("son_kullanma_tarihi");
                                urun = new GidaUrun(
                                        rs.getInt("id"), rs.getInt("sube_id"), rs.getString("ad"),
                                        rs.getDouble("birim_fiyat"), rs.getInt("stok_adedi"), skt != null ? skt : "-"
                                );
                            }
                        }
                    }
                }

                if (urun == null) {
                    conn.rollback();
                    cevapGonder(exchange, 404, "application/json; charset=utf-8", "{\"error\":\"Urun bulunamadi\"}");
                    return;
                }
                if (urun.getStokAdedi() < adet) {
                    conn.rollback();
                    cevapGonder(exchange, 400, "application/json; charset=utf-8", "{\"error\":\"Yetersiz stok! Mevcut: " + urun.getStokAdedi() + "\"}");
                    return;
                }

                double toplamTutar = urun.hesaplaSatisTutari(adet);
                int yeniStok = urun.getStokAdedi() - adet;
                urun.setStokAdedi(yeniStok);

                try (PreparedStatement psStok = conn.prepareStatement("UPDATE urunler SET stok_adedi = ? WHERE id = ?")) {
                    psStok.setInt(1, urun.getStokAdedi());
                    psStok.setInt(2, urun.getId());
                    psStok.executeUpdate();
                }

                try (PreparedStatement psSatis = conn.prepareStatement("INSERT INTO satislar (urun_id, sube_id, adet, toplam_tutar) VALUES (?, ?, ?, ?)")) {
                    psSatis.setInt(1, urun.getId());
                    psSatis.setInt(2, urun.getSubeId());
                    psSatis.setInt(3, adet);
                    psSatis.setDouble(4, toplamTutar);
                    psSatis.executeUpdate();
                }

                conn.commit();
                String json = String.format(java.util.Locale.US,
                        "{\"mesaj\":\"Satis tamamlandi\",\"toplamTutar\":%.2f,\"yeniStok\":%d}",
                        toplamTutar, urun.getStokAdedi());
                cevapGonder(exchange, 200, "application/json; charset=utf-8", json);
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            cevapGonder(exchange, 500, "application/json; charset=utf-8", "{\"error\":\"" + jsonKacis(e.getMessage()) + "\"}");
        }
    }

    private static void satislariGetir(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            cevapGonder(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
            return;
        }
        String sql = "SELECT s.id, u.ad AS urun_adi, b.sube_adi, s.adet, s.toplam_tutar, s.satis_tarihi " +
                     "FROM satislar s " +
                     "JOIN urunler u ON s.urun_id = u.id " +
                     "JOIN subeler b ON s.sube_id = b.id " +
                     "ORDER BY s.id DESC LIMIT 15";
        StringBuilder sb = new StringBuilder("[");
        try (Connection conn = Baglanti.baglan();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            boolean ilk = true;
            while (rs.next()) {
                if (!ilk) sb.append(",");
                ilk = false;
                sb.append("{\"id\":").append(rs.getInt("id"))
                  .append(",\"urunAdi\":\"").append(jsonKacis(rs.getString("urun_adi"))).append("\"")
                  .append(",\"subeAdi\":\"").append(jsonKacis(rs.getString("sube_adi"))).append("\"")
                  .append(",\"adet\":").append(rs.getInt("adet"))
                  .append(",\"toplamTutar\":").append(String.format(java.util.Locale.US, "%.2f", rs.getDouble("toplam_tutar")))
                  .append(",\"tarih\":\"").append(jsonKacis(String.valueOf(rs.getTimestamp("satis_tarihi")))).append("\"}");
            }
        } catch (SQLException e) {
            cevapGonder(exchange, 500, "application/json; charset=utf-8", "{\"error\":\"" + jsonKacis(e.getMessage()) + "\"}");
            return;
        }
        sb.append("]");
        cevapGonder(exchange, 200, "application/json; charset=utf-8", sb.toString());
    }

    private static String bodyOku(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void cevapGonder(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String jsonKacis(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ");
    }

    private static String jsonStr(String body, String key, String varsayilan) {
        String pattern = "\"" + key + "\"";
        int idx = body.indexOf(pattern);
        if (idx == -1) return varsayilan;
        int colon = body.indexOf(":", idx + pattern.length());
        if (colon == -1) return varsayilan;
        int firstQuote = body.indexOf("\"", colon + 1);
        if (firstQuote == -1) return varsayilan;
        int secondQuote = body.indexOf("\"", firstQuote + 1);
        if (secondQuote == -1) return varsayilan;
        return body.substring(firstQuote + 1, secondQuote);
    }

    private static int jsonInt(String body, String key, int varsayilan) {
        String raw = jsonHamDeger(body, key);
        if (raw == null) return varsayilan;
        try {
            return Integer.parseInt(raw.replaceAll("[^0-9-]", ""));
        } catch (Exception e) {
            return varsayilan;
        }
    }

    private static double jsonDouble(String body, String key, double varsayilan) {
        String raw = jsonHamDeger(body, key);
        if (raw == null) return varsayilan;
        try {
            return Double.parseDouble(raw.replace(",", "."));
        } catch (Exception e) {
            return varsayilan;
        }
    }

    private static String jsonHamDeger(String body, String key) {
        String pattern = "\"" + key + "\"";
        int idx = body.indexOf(pattern);
        if (idx == -1) return null;
        int colon = body.indexOf(":", idx + pattern.length());
        if (colon == -1) return null;
        int start = colon + 1;
        while (start < body.length() && Character.isWhitespace(body.charAt(start))) start++;
        int end = start;
        while (end < body.length() && ",}".indexOf(body.charAt(end)) == -1) end++;
        return body.substring(start, end).replace("\"", "").trim();
    }
}