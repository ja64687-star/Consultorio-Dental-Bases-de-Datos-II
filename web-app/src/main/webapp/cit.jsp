<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List, java.util.Map, java.time.LocalDate" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <title>Agenda y Calendario Semanal</title>
    <link rel="stylesheet" href="css/est.css">
</head>
<body class="pagina">
    <%@ include file="includes/enc.jsp" %>

    <div class="contenedor">
        <h2>Agendar Nueva Cita</h2>

        <% if (request.getAttribute("error") != null) { %>
            <p class="error"><%= request.getAttribute("error") %></p>
        <% } %>
        <% if (request.getAttribute("exito") != null) { %>
            <p class="exito"><%= request.getAttribute("exito") %></p>
        <% } %>

        <%
            String fechaHoy = (String) request.getAttribute("fechaHoy");
            String inicioSemana = (String) request.getAttribute("inicioSemana");
            String finSemana = (String) request.getAttribute("finSemana");
            String semanaAnterior = (String) request.getAttribute("semanaAnterior");
            String semanaSiguiente = (String) request.getAttribute("semanaSiguiente");
            Integer doctorCalendarioId = (Integer) request.getAttribute("doctorCalendarioId");
            Integer idRolActual = (Integer) request.getAttribute("idRolActual");
            boolean esDoctor = (idRolActual != null && idRolActual == 1);
            List<String[]> doctores = (List<String[]>) request.getAttribute("doctores");
            List<LocalDate> diasSemana = (List<LocalDate>) request.getAttribute("diasSemana");
            Map<String, Map<LocalDate, List<String[]>>> grillaHoraria = (Map<String, Map<LocalDate, List<String[]>>>) request.getAttribute("grillaHoraria");
            String[] nombresDias = {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};
        %>

        <form action="srv_cit" method="POST" class="form-grid">
            <div>
                <label>Folio de Cita:</label>
                <input type="hidden" name="folio" value="<%= request.getAttribute("folioSiguiente") %>">
                <input type="text" value="<%= request.getAttribute("folioSiguiente") %>" readonly>
            </div>
            <div>
                <label>Paciente:</label>
                <select name="id_paciente" required>
                    <%
                        List<String[]> pacientes = (List<String[]>) request.getAttribute("pacientes");
                        if (pacientes != null) {
                            for (String[] p : pacientes) {
                    %>
                        <option value="<%= p[0] %>"><%= p[1] %></option>
                    <%      }
                        } %>
                </select>
            </div>
            <div>
                <label>Odontólogo:</label>
                <% if (esDoctor && doctores != null && !doctores.isEmpty()) { %>
                    <input type="hidden" name="id_usuario" value="<%= doctores.get(0)[0] %>">
                    <input type="text" value="<%= doctores.get(0)[1] %> (Tú)" readonly>
                <% } else { %>
                    <select name="id_usuario" required>
                        <%
                            if (doctores != null) {
                                for (String[] d : doctores) {
                        %>
                            <option value="<%= d[0] %>"><%= d[1] %></option>
                        <%      }
                            } %>
                    </select>
                <% } %>
            </div>
            <div>
                <label>Fecha:</label>
                <input type="date" name="fecha" min="<%= fechaHoy %>" value="<%= fechaHoy %>" required>
            </div>
            <div>
                <label>Hora:</label>
                <input type="time" name="hora" min="09:00" max="19:00" step="1800" required>
            </div>
            <div class="full">
                <button type="submit">Agendar Cita</button>
            </div>
        </form>

        <div class="barra-cal">
            <div>
                <h3>Calendario Semanal (<%= inicioSemana %> al <%= finSemana %>)</h3>
            </div>
            <form action="srv_cit" method="GET" class="filtro-inline">
                <% if (!esDoctor) { %>
                    <label>Doctor:</label>
                    <select name="doc_calendario" onchange="this.form.submit()">
                        <%
                            if (doctores != null) {
                                for (String[] d : doctores) {
                                    int dId = Integer.parseInt(d[0]);
                                    boolean sel = (doctorCalendarioId != null && doctorCalendarioId == dId);
                        %>
                            <option value="<%= d[0] %>" <%= sel ? "selected" : "" %>><%= d[1] %></option>
                        <%      }
                            } %>
                    </select>
                <% } else { %>
                    <input type="hidden" name="doc_calendario" value="<%= doctorCalendarioId %>">
                <% } %>

                <label>Semana de:</label>
                <input type="date" name="semana_ref" value="<%= inicioSemana %>" onchange="this.form.submit()">
                <button type="submit">Ver</button>
            </form>
        </div>

        <div class="nav-semanas">
            <a href="srv_cit?semana_ref=<%= semanaAnterior %>&doc_calendario=<%= doctorCalendarioId %>" class="btn-sem">← Semana anterior</a>
            <a href="srv_cit?semana_ref=<%= fechaHoy %>&doc_calendario=<%= doctorCalendarioId %>" class="btn-sem">Esta semana</a>
            <a href="srv_cit?semana_ref=<%= semanaSiguiente %>&doc_calendario=<%= doctorCalendarioId %>" class="btn-sem">Semana siguiente →</a>
        </div>

        <div class="tabla-cal-wrap">
            <table class="tabla-calendario">
                <thead>
                    <tr>
                        <th class="th-hora">Hora</th>
                        <%
                            if (diasSemana != null) {
                                for (int i = 0; i < diasSemana.size(); i++) {
                                    LocalDate diaCab = diasSemana.get(i);
                                    String nomCab = nombresDias[i < nombresDias.length ? i : 0];
                        %>
                        <th class="<%= diaCab.toString().equals(fechaHoy) ? "th-hoy" : "" %>">
                            <div><%= nomCab %></div>
                            <small><%= diaCab.toString() %></small>
                        </th>
                        <%      }
                            } %>
                    </tr>
                </thead>
                <tbody>
                    <%
                        if (grillaHoraria != null && diasSemana != null) {
                            for (Map.Entry<String, Map<LocalDate, List<String[]>>> filaEntry : grillaHoraria.entrySet()) {
                                String horaFila = filaEntry.getKey();
                                Map<LocalDate, List<String[]>> mapaDias = filaEntry.getValue();
                    %>
                    <tr>
                        <td class="td-hora"><strong><%= horaFila %></strong></td>
                        <%
                            for (LocalDate dia : diasSemana) {
                                List<String[]> citasCelda = mapaDias.get(dia);
                        %>
                        <td class="td-dia <%= dia.toString().equals(fechaHoy) ? "td-hoy" : "" %>">
                            <% if (citasCelda != null && !citasCelda.isEmpty()) {
                                for (String[] c : citasCelda) {
                                    boolean esInicio = "inicio".equals(c[7]);
                            %>
                                <div class="cal-cita <%= esInicio ? "cal-cita-inicio" : "cal-cita-fin" %>">
                                    <div class="cal-hora"><strong><%= c[1] %></strong> · <%= c[3] %></div>
                                    <div><%= c[4] %></div>
                                    <span class="badge"><%= c[6] %></span>
                                </div>
                            <%  }
                            } else { %>
                                <span class="cal-vacio">—</span>
                            <% } %>
                        </td>
                        <%  } %>
                    </tr>
                    <%      }
                        } %>
                </tbody>
            </table>
        </div>
    </div>
</body>
</html>