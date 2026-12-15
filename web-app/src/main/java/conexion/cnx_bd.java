package conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class cnx_bd {
    private static final String URL = "jdbc:mysql://localhost:3306/consultorio_dental?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USER = "app_dental";
    private static final String PASS = "Dental2026!";

    public static Connection obtener() throws SQLException, ClassNotFoundException {
        Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection(URL, USER, PASS);
    }
}