package servlets;

import conexion.cnx_bd;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@WebServlet("/srv_cit")
public class srv_cit extends HttpServlet {

    private static final ZoneId ZONA_LOCAL = ZoneId.of("America/Mexico_City");
    private static final LocalTime HORA_APERTURA = LocalTime.of(9, 0);
    private static final LocalTime HORA_CIERRE = LocalTime.of(19, 0);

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

    private String generarFolioCita() {
        long sufijoTiempo = System.currentTimeMillis() % 100000000L;
        int random = ThreadLocalRandom.current().nextInt(10, 100);
        return "CIT-" + sufijoTiempo + "-" + random;
    }

    private LocalTime parsearHoraMediaHora(String horaStr) {
        String normalizada = horaStr.trim();
        if (normalizada.length() == 5) {
            normalizada = normalizada + ":00";
        }
        LocalTime hora = LocalTime.parse(normalizada);
        if (hora.getSecond() != 0 || (hora.getMinute() != 0 && hora.getMinute() != 30)) {
            return null;
        }
        if (hora.isBefore(HORA_APERTURA) || hora.isAfter(HORA_CIERRE)) {
            return null;
        }
        return LocalTime.of(hora.getHour(), hora.getMinute(), 0);
    }

    private boolean hayEmpalmeConsultaUnaHora(Connection con, String sqlConsulta, int idEntidad, java.sql.Date fechaSql, LocalTime inicioNueva) throws SQLException {
        LocalTime finNueva = inicioNueva.plusHours(1);
        try (PreparedStatement ps = con.prepareStatement(sqlConsulta)) {
            ps.setInt(1, idEntidad);
            ps.setDate(2, fechaSql);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Time horaExistenteSql = rs.getTime("hora");
                    if (horaExistenteSql != null) {
                        LocalTime inicioExistente = horaExistenteSql.toLocalTime();
                        LocalTime finExistente = inicioExistente.plusHours(1);
                        boolean seEmpalman = inicioExistente.isBefore(finNueva) && finExistente.isAfter(inicioNueva);
                        if (seEmpalman) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private String normalizarClaveHora(String horaRaw) {
        if (horaRaw == null || horaRaw.trim().isEmpty()) {
            return "09:00";
        }
        String h = horaRaw.trim();
        return h.length() >= 5 ? h.substring(0, 5) : h;
    }

    private String formatearHora(LocalTime t) {
        return String.format("%02d:%02d", t.getHour(), t.getMinute());
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("id_usuario") == null) {
            response.sendRedirect("ini.jsp");
            return;
        }

        List<String[]> pacientes = new ArrayList<>();
        List<String[]> doctores = new ArrayList<>();
        List<String[]> agenda = new ArrayList<>();
        List<LocalDate> diasSemana = new ArrayList<>();
        Map<String, Map<LocalDate, List<String[]>>> grillaHoraria = new TreeMap<>();

        LocalDate hoy = LocalDate.now(ZONA_LOCAL);
        String semanaRefParam = request.getParameter("semana_ref");
        LocalDate fechaRef = hoy;
        if (semanaRefParam != null && !semanaRefParam.trim().isEmpty()) {
            try {
                fechaRef = LocalDate.parse(semanaRefParam.trim());
            } catch (Exception ignored) {
                fechaRef = hoy;
            }
        }

        LocalDate inicioSemana = fechaRef.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate finSemana = inicioSemana.plusDays(6);

        for (int i = 0; i < 7; i++) {
            diasSemana.add(inicioSemana.plusDays(i));
        }

        LocalTime slot = HORA_APERTURA;
        LocalTime finSlotExtendido = HORA_CIERRE.plusMinutes(30);
        while (!slot.isAfter(finSlotExtendido)) {
            String clave = formatearHora(slot);
            Map<LocalDate, List<String[]>> mapaDias = new LinkedHashMap<>();
            for (LocalDate d : diasSemana) {
                mapaDias.put(d, new ArrayList<>());
            }
            grillaHoraria.put(clave, mapaDias);
            slot = slot.plusMinutes(30);
        }

        int idUsuarioActual = Integer.parseInt(sesion.getAttribute("id_usuario").toString());
        int idRolActual = 2;
        int doctorCalendarioId = idUsuarioActual;

        try (Connection con = cnx_bd.obtener()) {
            idRolActual = obtenerIdRol(con, sesion);

            if (idRolActual == 1) {
                doctorCalendarioId = idUsuarioActual;
            } else {
                String docCalParam = request.getParameter("doc_calendario");
                if (docCalParam != null && !docCalParam.trim().isEmpty()) {
                    doctorCalendarioId = Integer.parseInt(docCalParam.trim());
                }
            }

            try (PreparedStatement ps = con.prepareStatement("SELECT id_paciente, nombre, apellidos FROM pacientes ORDER BY nombre, apellidos");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pacientes.add(new String[]{
                        rs.getString("id_paciente"),
                        rs.getString("nombre") + " " + rs.getString("apellidos")
                    });
                }
            }

            String sqlDoctores = (idRolActual == 1)
                    ? "SELECT id_usuario, nombre FROM usuarios WHERE id_rol = 1 AND id_usuario = ?"
                    : "SELECT id_usuario, nombre FROM usuarios WHERE id_rol = 1 ORDER BY nombre";

            try (PreparedStatement ps = con.prepareStatement(sqlDoctores)) {
                if (idRolActual == 1) {
                    ps.setInt(1, idUsuarioActual);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        doctores.add(new String[]{
                            rs.getString("id_usuario"),
                            rs.getString("nombre")
                        });
                    }
                }
            }

            if (idRolActual != 1 && request.getParameter("doc_calendario") == null && !doctores.isEmpty()) {
                doctorCalendarioId = Integer.parseInt(doctores.get(0)[0]);
            }

            String sqlSemana = "SELECT c.id_cita, c.folio, c.fecha, c.hora, " +
                               "CONCAT(p.nombre, ' ', p.apellidos) AS paciente, " +
                               "u.nombre AS odontologo, ec.nombre_estado AS estado " +
                               "FROM citas c " +
                               "INNER JOIN pacientes p ON c.id_paciente = p.id_paciente " +
                               "INNER JOIN usuarios u ON c.id_usuario = u.id_usuario " +
                               "INNER JOIN estados_cita ec ON c.id_estado = ec.id_estado " +
                               "WHERE c.id_usuario = ? AND c.fecha BETWEEN ? AND ? " +
                               "ORDER BY c.fecha ASC, c.hora ASC";

            try (PreparedStatement psSem = con.prepareStatement(sqlSemana)) {
                psSem.setInt(1, doctorCalendarioId);
                psSem.setDate(2, java.sql.Date.valueOf(inicioSemana));
                psSem.setDate(3, java.sql.Date.valueOf(finSemana));
                try (ResultSet rsSem = psSem.executeQuery()) {
                    while (rsSem.next()) {
                        LocalDate fCita = rsSem.getDate("fecha").toLocalDate();
                        String claveHoraInicio = normalizarClaveHora(rsSem.getString("hora"));
                        LocalTime horaInicioObj = LocalTime.parse(claveHoraInicio);
                        String rangoTexto = claveHoraInicio + " - " + formatearHora(horaInicioObj.plusHours(1));

                        String[] bloqueInicio = new String[]{
                            rsSem.getString("id_cita"),
                            rsSem.getString("folio"),
                            rsSem.getString("fecha"),
                            rangoTexto,
                            rsSem.getString("paciente"),
                            rsSem.getString("odontologo"),
                            rsSem.getString("estado"),
                            "inicio"
                        };
                        agenda.add(bloqueInicio);

                        Map<LocalDate, List<String[]>> filaDiaInicio = grillaHoraria.get(claveHoraInicio);
                        if (filaDiaInicio != null && filaDiaInicio.containsKey(fCita)) {
                            filaDiaInicio.get(fCita).add(bloqueInicio);
                        }

                        String claveHoraSegundaMedia = formatearHora(horaInicioObj.plusMinutes(30));
                        String[] bloqueContinuacion = new String[]{
                            rsSem.getString("id_cita"),
                            rsSem.getString("folio"),
                            rsSem.getString("fecha"),
                            rangoTexto,
                            rsSem.getString("paciente"),
                            rsSem.getString("odontologo"),
                            rsSem.getString("estado"),
                            "fin"
                        };

                        Map<LocalDate, List<String[]>> filaDiaFin = grillaHoraria.get(claveHoraSegundaMedia);
                        if (filaDiaFin != null && filaDiaFin.containsKey(fCita)) {
                            filaDiaFin.get(fCita).add(bloqueContinuacion);
                        }
                    }
                }
            }
        } catch (Exception e) {
            request.setAttribute("error", "Error al cargar citas o calendario: " + e.getMessage());
        }

        request.setAttribute("fechaHoy", hoy.toString());
        request.setAttribute("inicioSemana", inicioSemana.toString());
        request.setAttribute("finSemana", finSemana.toString());
        request.setAttribute("semanaAnterior", inicioSemana.minusWeeks(1).toString());
        request.setAttribute("semanaSiguiente", inicioSemana.plusWeeks(1).toString());
        request.setAttribute("doctorCalendarioId", doctorCalendarioId);
        request.setAttribute("diasSemana", diasSemana);
        request.setAttribute("grillaHoraria", grillaHoraria);
        request.setAttribute("folioSiguiente", generarFolioCita());
        request.setAttribute("idRolActual", idRolActual);
        request.setAttribute("idUsuarioActual", idUsuarioActual);
        request.setAttribute("pacientes", pacientes);
        request.setAttribute("doctores", doctores);
        request.setAttribute("agenda", agenda);
        request.getRequestDispatcher("cit.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("id_usuario") == null) {
            response.sendRedirect("ini.jsp");
            return;
        }

        String folioRecibido = request.getParameter("folio");
        String fecha = request.getParameter("fecha");
        String hora = request.getParameter("hora");
        String idPac = request.getParameter("id_paciente");
        String idDocParam = request.getParameter("id_usuario");

        if (fecha == null || fecha.trim().isEmpty() ||
            hora == null || hora.trim().isEmpty() ||
            idPac == null) {
            request.setAttribute("error", "Todos los campos son obligatorios.");
            doGet(request, response);
            return;
        }

        LocalTime horaValidada = parsearHoraMediaHora(hora);
        if (horaValidada == null) {
            request.setAttribute("error", "Solo se pueden agendar citas de 9:00 AM a 7:00 PM en horas exactas o medias horas (ejemplo: 09:00, 09:30, 10:00, 19:00).");
            doGet(request, response);
            return;
        }

        String sqlHorasDoc = "SELECT hora FROM citas WHERE id_usuario = ? AND fecha = ? AND id_estado != 3";
        String sqlHorasPac = "SELECT hora FROM citas WHERE id_paciente = ? AND fecha = ? AND id_estado != 3";
        String sqlInsert = "INSERT INTO citas (folio, fecha, hora, id_paciente, id_usuario, id_estado) VALUES (?, ?, ?, ?, ?, 1)";

        try (Connection con = cnx_bd.obtener()) {
            java.sql.Date fSql = java.sql.Date.valueOf(fecha);
            LocalDate hoy = LocalDate.now(ZONA_LOCAL);

            if (fSql.toLocalDate().isBefore(hoy)) {
                request.setAttribute("error", "No se pueden agendar citas en fechas pasadas.");
                doGet(request, response);
                return;
            }

            int idUsuarioActual = Integer.parseInt(sesion.getAttribute("id_usuario").toString());
            int idRolActual = obtenerIdRol(con, sesion);

            int doctorId;
            if (idRolActual == 1) {
                doctorId = idUsuarioActual;
            } else {
                if (idDocParam == null || idDocParam.trim().isEmpty()) {
                    request.setAttribute("error", "Selecciona un odontólogo.");
                    doGet(request, response);
                    return;
                }
                doctorId = Integer.parseInt(idDocParam);
            }

            java.sql.Time hSql = java.sql.Time.valueOf(horaValidada);
            int pacienteId = Integer.parseInt(idPac);

            if (hayEmpalmeConsultaUnaHora(con, sqlHorasDoc, doctorId, fSql, horaValidada)) {
                request.setAttribute("error", "El odontólogo ya tiene una consulta programada en ese horario (cada consulta dura 1 hora).");
                doGet(request, response);
                return;
            }

            if (hayEmpalmeConsultaUnaHora(con, sqlHorasPac, pacienteId, fSql, horaValidada)) {
                request.setAttribute("error", "El paciente ya tiene una consulta programada en ese horario (cada consulta dura 1 hora).");
                doGet(request, response);
                return;
            }

            String folioUsado = (folioRecibido != null && !folioRecibido.trim().isEmpty())
                    ? folioRecibido.toUpperCase().trim()
                    : generarFolioCita();

            try (PreparedStatement psIns = con.prepareStatement(sqlInsert)) {
                psIns.setString(1, folioUsado);
                psIns.setDate(2, fSql);
                psIns.setTime(3, hSql);
                psIns.setInt(4, pacienteId);
                psIns.setInt(5, doctorId);
                psIns.executeUpdate();
            }

            request.setAttribute("exito", "Cita agendada con folio: " + folioUsado);
        } catch (SQLIntegrityConstraintViolationException e) {
            request.setAttribute("error", "Ese folio ya existe, intenta de nuevo.");
        } catch (Exception e) {
            request.setAttribute("error", "Error al agendar: " + e.getMessage());
        }

        doGet(request, response);
    }
}