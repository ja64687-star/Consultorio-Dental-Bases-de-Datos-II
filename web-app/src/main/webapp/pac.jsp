<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <title>Pacientes</title>
    <link rel="stylesheet" href="css/est.css">
</head>
<body class="pagina">
    <%@ include file="includes/enc.jsp" %>

    <div class="contenedor">
        <h2>Registrar Nuevo Paciente</h2>

        <% if (request.getAttribute("error") != null) { %>
            <p class="error"><%= request.getAttribute("error") %></p>
        <% } %>
        <% if (request.getAttribute("exito") != null) { %>
            <p class="exito"><%= request.getAttribute("exito") %></p>
        <% } %>

        <form action="srv_pac" method="POST" class="form-grid">
            <div>
                <label>CURP (18 caracteres):</label>
                <input type="text" name="curp" required maxlength="18" minlength="18" placeholder="ABCD123456HDFRRL01">
            </div>
            <div>
                <label>Correo electrónico:</label>
                <input type="email" name="correo" required placeholder="paciente@correo.com">
            </div>
            <div>
                <label>Nombre:</label>
                <input type="text" name="nombre" required placeholder="Nombre">
            </div>
            <div>
                <label>Apellidos:</label>
                <input type="text" name="apellidos" required placeholder="Apellidos">
            </div>
            <div>
                <label>Teléfono:</label>
                <input type="text" name="telefono" required placeholder="4431234567" maxlength="20">
            </div>
            <div>
                <label>Fecha de nacimiento:</label>
                <input type="date" name="fecha_nacimiento" required>
            </div>
            <div class="full">
                <button type="submit">Guardar Paciente</button>
            </div>
        </form>

        <h3>Pacientes Registrados</h3>
        <table>
            <thead>
                <tr>
                    <th>CURP</th>
                    <th>Nombre Completo</th>
                    <th>Correo</th>
                    <th>Teléfono</th>
                    <th>Nacimiento</th>
                    <th>Historial</th>
                </tr>
            </thead>
            <tbody>
                <%
                    List<String[]> pacientes = (List<String[]>) request.getAttribute("pacientes");
                    if (pacientes != null && !pacientes.isEmpty()) {
                        for (String[] p : pacientes) {
                %>
                <tr>
                    <td><%= p[1] %></td>
                    <td><strong><%= p[3] %> <%= p[4] %></strong></td>
                    <td><%= p[2] %></td>
                    <td><%= p[5] %></td>
                    <td><%= p[6] %></td>
                    <td>
                        <a href="srv_pac?id_historial=<%= p[0] %>" class="btn-hist">Ver historial</a>
                    </td>
                </tr>
                <%      }
                    } else { %>
                <tr><td colspan="6">No hay pacientes registrados.</td></tr>
                <% } %>
            </tbody>
        </table>

        <%
            String[] pacienteSel = (String[]) request.getAttribute("pacienteSel");
            List<String[]> historial = (List<String[]>) request.getAttribute("historial");
            if (pacienteSel != null) {
        %>
        <div class="seccion-historial">
            <div class="barra-filtro">
                <h3>Historial Clínico y de Pagos: <%= pacienteSel[2] %> (CURP: <%= pacienteSel[1] %>)</h3>
                <a href="srv_pac" class="btn-cerrar-hist">Cerrar historial</a>
            </div>
            <table>
                <thead>
                    <tr>
                        <th>Folio Cita</th>
                        <th>Fecha</th>
                        <th>Hora</th>
                        <th>Odontólogo</th>
                        <th>Tratamiento</th>
                        <th>Cant.</th>
                        <th>Diagnóstico</th>
                        <th>Monto</th>
                        <th>Pago</th>
                        <th>Estado</th>
                    </tr>
                </thead>
                <tbody>
                    <%
                        if (historial != null && !historial.isEmpty()) {
                            for (String[] h : historial) {
                    %>
                    <tr>
                        <td><%= h[0] %></td>
                        <td><%= h[1] %></td>
                        <td><%= h[2] %></td>
                        <td><%= h[3] %></td>
                        <td><%= h[4] %></td>
                        <td><%= h[5] %></td>
                        <td><%= h[6] %></td>
                        <td>$<%= h[7] %></td>
                        <td><%= h[8] %></td>
                        <td><span class="badge"><%= h[9] %></span></td>
                    </tr>
                    <%      }
                        } else { %>
                    <tr><td colspan="10">Este paciente aún no tiene citas ni consultas registradas.</td></tr>
                    <% } %>
                </tbody>
            </table>
        </div>
        <% } %>
    </div>
</body>
</html>