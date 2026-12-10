import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;


public class Db {
    private static final String URL = "jdbc:mysql://localhost:3306/liftup_gym";
    private static final String USER = "root";
    private static final String PASSWORD = ""; // XAMPP default is blank

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void main(String[] args) {
        try (Connection con = get()) {
            System.out.println("Connected to " + con.getCatalog());
        } catch (SQLException e) {
            System.out.println("Connection failed: " + e.getMessage());
        }
    }
}
