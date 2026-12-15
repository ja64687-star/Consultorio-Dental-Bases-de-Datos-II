package servlets;

import conexion.cnx_bd;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;

@WebServlet("/srv_acc")
public class srv_acc extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String correo = request.getParameter("correo");
        String password = request.getParameter("password");

        if (correo == null || correo.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            request.setAttribute("error", "Ingresa tu correo y contraseña.");
            request.getRequestDispatcher("ini.jsp").forward(request, response);
            return;
        }

        String sql = "SELECT u.id_usuario, u.nombre, u.password, r.nombre_rol, u.id_rol " +
                     "FROM usuarios u INNER JOIN roles r ON u.id_rol = r.id_rol " +
                     "WHERE u.correo = ?";

        try (Connection con = cnx_bd.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, correo.trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String passBD = rs.getString("password");
                    if (passBD != null && passBD.equals(password)) {
                        HttpSession sesion = request.getSession(true);
                        sesion.setAttribute("id_usuario", rs.getInt("id_usuario"));
                        sesion.setAttribute("nombre", rs.getString("nombre"));
                        sesion.setAttribute("rol", rs.getString("nombre_rol"));
                        sesion.setAttribute("id_rol", rs.getInt("id_rol"));
                        response.sendRedirect("pnl.jsp");
                        return;
                    }
                }
            }

            request.setAttribute("error", "Correo o contraseña incorrectos.");
            request.getRequestDispatcher("ini.jsp").forward(request, response);

        } catch (Exception e) {
            request.setAttribute("error", "Error de conexión: " + e.getMessage());
            request.getRequestDispatcher("ini.jsp").forward(request, response);
        }
    }
}