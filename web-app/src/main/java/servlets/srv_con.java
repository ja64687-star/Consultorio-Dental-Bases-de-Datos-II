package servlets;

import conexion.cnx_bd;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@WebServlet("/srv_con")
public class srv_con extends HttpServlet {

    private static final ZoneId ZONA_LOCAL = ZoneId.of("America/Mexico_City");

    private String generarFolioPago() {
        long sufijoTiempo = System.currentTimeMillis() % 100000000L;
        int random = ThreadLocalRandom.current().nextInt(10, 100);
        return "PAG-" + sufijoTiempo + "-" + random;
    }

    private int obtenerIdRol(Connection con, HttpSession sesion) throws SQLException {
        Object rolObj = sesion.getAttribute("id_rol");
        if (rolObj != null) {
            return Integer.parseInt(rolObj.toString());
        }
        int idUsuario = Integer.parseInt(sesion.getAttribute("id_usuario").toString());
        try (PreparedStatement ps = con.prepareStatement("SELECT id_rol FROM usuarios WHERE id_usuario = ?")) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int idRol = rs.getInt("id_rol");
                    sesion.setAttribute("id_rol", idRol);
                    return idRol;
                }
            }
        }
        return 2;
    }

    private void cargarCitasPendientes(Connection con, List<String[]> citasPendientes, LocalDate hoy, int idUsuarioActual, int idRolActual) throws SQLException {
        String baseSql = "SELECT c.id_cita, c.folio, c.hora, " +
                         "CONCAT(p.nombre, ' ', p.apellidos) AS paciente, " +
                         "u.nombre AS odontologo, " +
                         "COALESCE(ec.nombre_estado, 'Pendiente') AS estado " +
                         "FROM citas c " +
                         "INNER JOIN pacientes p ON c.id_paciente = p.id_paciente " +
                         "INNER JOIN usuarios u ON c.id_usuario = u.id_usuario " +
                         "LEFT JOIN estados_cita ec ON c.id_estado = ec.id_estado " +
                         "WHERE c.fecha = ? " +
                         "AND (c.id_estado = 1 OR LOWER(COALESCE(ec.nombre_estado, '')) LIKE '%pend%') ";

        if (idRolActual == 1) {
            String sqlDoc = baseSql + "AND c.id_usuario = ? ORDER BY c.hora ASC";
            try (PreparedStatement ps = con.prepareStatement(sqlDoc)) {
                ps.setDate(1, java.sql.Date.valueOf(hoy));
                ps.setInt(2, idUsuarioActual);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String horaStr = rs.getString("hora");
                        String horaCorto = (horaStr != null && horaStr.length() >= 5) ? horaStr.substring(0, 5) : horaStr;
                        String etiqueta = rs.getString("folio") + " - " + horaCorto + " - " + rs.getString("paciente") + " (" + rs.getString("odontologo") + ")";
                        citasPendientes.add(new String[]{rs.getString("id_cita"), etiqueta});
                    }
                }
            }
        } else {
            String sqlTodos = baseSql + "ORDER BY c.hora ASC";
            try (PreparedStatement ps = con.prepareStatement(sqlTodos)) {
                ps.setDate(1, java.sql.Date.valueOf(hoy));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String horaStr = rs.getString("hora");
                        String horaCorto = (horaStr != null && horaStr.length() >= 5) ? horaStr.substring(0, 5) : horaStr;
                        String etiqueta = rs.getString("folio") + " - " + horaCorto + " - " + rs.getString("paciente") + " (" + rs.getString("odontologo") + ")";
                        citasPendientes.add(new String[]{rs.getString("id_cita"), etiqueta});
                    }
                }
            }
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("id_usuario") == null) {
            response.sendRedirect("ini.jsp");
            return;
        }

        List<String[]> citasPendientes = new ArrayList<>();
        List<String[]> tratamientos = new ArrayList<>();
        LocalDate hoy = LocalDate.now(ZONA_LOCAL);
        int idUsuarioActual = Integer.parseInt(sesion.getAttribute("id_usuario").toString());

        try (Connection con = cnx_bd.obtener()) {
            int idRolActual = obtenerIdRol(con, sesion);
            cargarCitasPendientes(con, citasPendientes, hoy, idUsuarioActual, idRolActual);

            try (PreparedStatement ps = con.prepareStatement("SELECT id_tratamiento, nombre, costo FROM tratamientos ORDER BY nombre");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal costo = rs.getBigDecimal("costo");
                    String texto = rs.getString("nombre") + " ($" + (costo != null ? costo.toPlainString() : "0.00") + ")";
                    tratamientos.add(new String[]{rs.getString("id_tratamiento"), texto});
                }
            }
        } catch (Exception e) {
            request.setAttribute("error", "Error al cargar datos de consulta: " + e.getMessage());
        }

        request.setAttribute("citasPendientes", citasPendientes);
        request.setAttribute("tratamientos", tratamientos);
        request.setAttribute("folioPagoSiguiente", generarFolioPago());
        request.getRequestDispatcher("con.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("id_usuario") == null) {
            response.sendRedirect("ini.jsp");
            return;
        }

        String folioPagoRecibido = request.getParameter("folio_pago");
        String idCitaStr = request.getParameter("id_cita");
        String idTratStr = request.getParameter("id_tratamiento");
        String metodoPago = request.getParameter("metodo_pago");
        String diagnostico = request.getParameter("diagnostico");

        if (idCitaStr == null || idCitaStr.trim().isEmpty() ||
            idTratStr == null || idTratStr.trim().isEmpty() ||
            metodoPago == null || metodoPago.trim().isEmpty() ||
            diagnostico == null || diagnostico.trim().isEmpty()) {
            request.setAttribute("error", "Todos los campos son obligatorios para registrar la consulta y el cobro.");
            doGet(request, response);
            return;
        }

        int idCita = Integer.parseInt(idCitaStr.trim());
        int idTratamiento = Integer.parseInt(idTratStr.trim());
        int cantidad = 1;
        LocalDate hoy = LocalDate.now(ZONA_LOCAL);

        String sqlCita = "SELECT fecha, id_estado FROM citas WHERE id_cita = ?";
        String sqlCosto = "SELECT costo FROM tratamientos WHERE id_tratamiento = ?";
        String sqlInsDetalle = "INSERT INTO detalle_consulta (id_cita, id_tratamiento, cantidad, precio_aplicado, diagnostico) VALUES (?, ?, ?, ?, ?)";
        String sqlInsPago = "INSERT INTO pagos (folio_pago, id_cita, fecha_pago, monto, metodo_pago) VALUES (?, ?, ?, ?, ?)";
        String sqlActCita = "UPDATE citas SET id_estado = 2 WHERE id_cita = ?";

        try (Connection con = cnx_bd.obtener()) {
            con.setAutoCommit(false);

            try {
                java.sql.Date fechaCitaSql = null;
                int estadoCita = 0;

                try (PreparedStatement psCita = con.prepareStatement(sqlCita)) {
                    psCita.setInt(1, idCita);
                    try (ResultSet rsCita = psCita.executeQuery()) {
                        if (rsCita.next()) {
                            fechaCitaSql = rsCita.getDate("fecha");
                            estadoCita = rsCita.getInt("id_estado");
                        } else {
                            con.rollback();
                            request.setAttribute("error", "La cita seleccionada no existe.");
                            doGet(request, response);
                            return;
                        }
                    }
                }

                if (fechaCitaSql == null || !fechaCitaSql.toLocalDate().equals(hoy)) {
                    con.rollback();
                    request.setAttribute("error", "Solo se pueden registrar consultas y pagos en la fecha programada de la cita.");
                    doGet(request, response);
                    return;
                }

                if (estadoCita == 2 || estadoCita == 3) {
                    con.rollback();
                    request.setAttribute("error", "La cita seleccionada ya fue atendida o cancelada.");
                    doGet(request, response);
                    return;
                }

                BigDecimal costoUnitario = BigDecimal.ZERO;
                try (PreparedStatement psCosto = con.prepareStatement(sqlCosto)) {
                    psCosto.setInt(1, idTratamiento);
                    try (ResultSet rsCosto = psCosto.executeQuery()) {
                        if (rsCosto.next() && rsCosto.getBigDecimal("costo") != null) {
                            costoUnitario = rsCosto.getBigDecimal("costo");
                        }
                    }
                }

                BigDecimal montoTotal = costoUnitario.multiply(BigDecimal.valueOf(cantidad));

                try (PreparedStatement psDet = con.prepareStatement(sqlInsDetalle)) {
                    psDet.setInt(1, idCita);
                    psDet.setInt(2, idTratamiento);
                    psDet.setInt(3, cantidad);
                    psDet.setBigDecimal(4, costoUnitario);
                    psDet.setString(5, diagnostico.trim());
                    psDet.executeUpdate();
                }

                String folioPago = (folioPagoRecibido != null && !folioPagoRecibido.trim().isEmpty())
                        ? folioPagoRecibido.toUpperCase().trim()
                        : generarFolioPago();

                try (PreparedStatement psPago = con.prepareStatement(sqlInsPago)) {
                    psPago.setString(1, folioPago);
                    psPago.setInt(2, idCita);
                    psPago.setDate(3, java.sql.Date.valueOf(hoy));
                    psPago.setBigDecimal(4, montoTotal);
                    psPago.setString(5, metodoPago.trim());
                    psPago.executeUpdate();
                }

                try (PreparedStatement psAct = con.prepareStatement(sqlActCita)) {
                    psAct.setInt(1, idCita);
                    psAct.executeUpdate();
                }

                con.commit();
                request.setAttribute("exito", "Consulta registrada y cobro guardado con folio: " + folioPago);
            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (Exception e) {
            request.setAttribute("error", "Error al guardar consulta o pago: " + e.getMessage());
        }

        doGet(request, response);
    }
}