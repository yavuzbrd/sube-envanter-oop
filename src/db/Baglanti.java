package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Baglanti {
    private static final String URL =
            "jdbc:mysql://127.0.0.1:3306/sube_envanter_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String KULLANICI = "root";
    private static final String SIFRE = "Galeaprotego_12";

    public static Connection baglan() throws SQLException {
        return DriverManager.getConnection(URL, KULLANICI, SIFRE);
    }
}