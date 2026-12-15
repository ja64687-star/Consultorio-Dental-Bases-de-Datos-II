package servlets;

import conexion.cnx_bd;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/srv_pac")
public class srv_pac extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("id_usuario") == null) {
            response.sendRedirect("ini.jsp");
            return;
        }

        List<String[]> pacientes = new ArrayList<>();
        List<String[]> historial = new ArrayList<>();
        String[] pacienteSel = null;
        String idHistParam = request.getParameter("id_historial");

        String sqlPac = "SELECT id_paciente, curp, correo, nombre, apellidos, telefono, fecha_nacimiento " +
                        "FROM pacientes ORDER BY id_paciente DESC";

        String sqlHist = "SELECT c.folio, c.fecha, c.hora, u.nombre AS odontologo, " +
                         "COALESCE(t.nombre, 'Sin tratamiento aun') AS tratamiento, " +
                         "COALESCE(dc.cantidad, 0) AS cantidad, " +
                         "COALESCE(dc.diagnostico, '-') AS diagnostico, " +
                         "COALESCE(p.monto, 0.00) AS monto, " +
                         "COALESCE(p.metodo_pago, '-') AS metodo_pago, " +
                         "ec.nombre_estado AS estado " +
                         "FROM citas c " +
                         "INNER JOIN usuarios u ON c.id_usuario = u.id_usuario " +
                         "INNER JOIN estados_cita ec ON c.id_estado = ec.id_estado " +
                         "LEFT JOIN detalle_consulta dc ON dc.id_cita = c.id_cita " +
                         "LEFT JOIN tratamientos t ON dc.id_tratamiento = t.id_tratamiento " +
                         "LEFT JOIN pagos p ON p.id_cita = c.id_cita " +
                         "WHERE c.id_paciente = ? " +
                         "ORDER BY c.fecha DESC, c.hora DESC";

        try (Connection con = cnx_bd.obtener()) {
            try (PreparedStatement ps = con.prepareStatement(sqlPac);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pacientes.add(new String[]{
                        rs.getString("id_paciente"),
                        rs.getString("curp"),
                        rs.getString("correo"),
                        rs.getString("nombre"),
                        rs.getString("apellidos"),
                        rs.getString("telefono"),
                        rs.getString("fecha_nacimiento")
                    });
                }
            }

            if (idHistParam != null && !idHistParam.trim().isEmpty()) {
                int idPacHist = Integer.parseInt(idHistParam.trim());

                try (PreparedStatement psInfo = con.prepareStatement(
                        "SELECT id_paciente, curp, nombre, apellidos, telefono, fecha_nacimiento FROM pacientes WHERE id_paciente = ?")) {
                    psInfo.setInt(1, idPacHist);
                    try (ResultSet rsInfo = psInfo.executeQuery()) {
                        if (rsInfo.next()) {
                            pacienteSel = new String[]{
                                rsInfo.getString("id_paciente"),
                                rsInfo.getString("curp"),
                                rsInfo.getString("nombre") + " " + rsInfo.getString("apellidos"),
                                rsInfo.getString("telefono"),
                                rsInfo.getString("fecha_nacimiento")
                            };
                        }
                    }
                }

                try (PreparedStatement psH = con.prepareStatement(sqlHist)) {
                    psH.setInt(1, idPacHist);
                    try (ResultSet rsH = psH.executeQuery()) {
                        while (rsH.next()) {
                            historial.add(new String[]{
                                rsH.getString("folio"),
                                rsH.getString("fecha"),
                                rsH.getString("hora"),
                                rsH.getString("odontologo"),
                                rsH.getString("tratamiento"),
                                rsH.getString("cantidad"),
                                rsH.getString("diagnostico"),
                                rsH.getString("monto"),
                                rsH.getString("metodo_pago"),
                                rsH.getString("estado")
                            });
                        }
                    }
                }
            }
        } catch (Exception e) {
            request.setAttribute("error", "Error al cargar pacientes o historial: " + e.getMessage());
        }

        request.setAttribute("pacientes", pacientes);
        request.setAttribute("pacienteSel", pacienteSel);
        request.setAttribute("historial", historial);
        request.getRequestDispatcher("pac.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("id_usuario") == null) {
            response.sendRedirect("ini.jsp");
            return;
        }

        String curp = request.getParameter("curp");
        String correo = request.getParameter("correo");
        String nombre = request.getParameter("nombre");
        String apellidos = request.getParameter("apellidos");
        String telefono = request.getParameter("telefono");
        String fechaNac = request.getParameter("fecha_nacimiento");

        if (curp == null || curp.trim().length() != 18 ||
            correo == null || correo.trim().isEmpty() ||
            nombre == null || nombre.trim().isEmpty() ||
            apellidos == null || apellidos.trim().isEmpty() ||
            telefono == null || telefono.trim().isEmpty() ||
            fechaNac == null || fechaNac.trim().isEmpty()) {
            request.setAttribute("error", "Verifica los datos: el CURP debe tener 18 caracteres y todos los campos son obligatorios.");
            doGet(request, response);
            return;
        }

        String sqlInsert = "INSERT INTO pacientes (curp, correo, nombre, apellidos, telefono, fecha_nacimiento) " +
                           "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection con = cnx_bd.obtener();
             PreparedStatement ps = con.prepareStatement(sqlInsert)) {

            ps.setString(1, curp.toUpperCase().trim());
            ps.setString(2, correo.trim());
            ps.setString(3, nombre.trim());
            ps.setString(4, apellidos.trim());
            ps.setString(5, telefono.trim());
            ps.setDate(6, Date.valueOf(fechaNac));
            ps.executeUpdate();

            request.setAttribute("exito", "Paciente registrado correctamente.");
        } catch (SQLIntegrityConstraintViolationException e) {
            request.setAttribute("error", "Ya existe un paciente registrado con ese CURP o correo.");
        } catch (Exception e) {
            request.setAttribute("error", "Error al guardar paciente: " + e.getMessage());
        }

        doGet(request, response);
    }
}