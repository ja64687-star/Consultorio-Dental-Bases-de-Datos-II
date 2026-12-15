<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <title>Consultas y Pagos</title>
    <link rel="stylesheet" href="css/est.css">
</head>
<body class="pagina">
    <%@ include file="includes/enc.jsp" %>

    <div class="contenedor">
        <h2>Registrar Consulta y Cobro</h2>

        <% if (request.getAttribute("error") != null) { %>
            <p class="error"><%= request.getAttribute("error") %></p>
        <% } %>
        <% if (request.getAttribute("exito") != null) { %>
            <p class="exito"><%= request.getAttribute("exito") %></p>
        <% } %>

        <form action="srv_con" method="POST" class="form-grid">
            <div>
                <label>Folio de Pago:</label>
                <input type="hidden" name="folio_pago" value="<%= request.getAttribute("folioPagoSiguiente") %>">
                <input type="text" value="<%= request.getAttribute("folioPagoSiguiente") %>" readonly>
            </div>
            <div>
                <label>Cita Pendiente:</label>
                <select name="id_cita" required>
                    <%
                        List<String[]> citasPendientes = (List<String[]>) request.getAttribute("citasPendientes");
                        if (citasPendientes != null) {
                            for (String[] cp : citasPendientes) {
                    %>
                        <option value="<%= cp[0] %>"><%= cp[1] %></option>
                    <%      }
                        } %>
                </select>
            </div>
            <div>
                <label>Tratamiento:</label>
                <select name="id_tratamiento" required>
                    <%
                        List<String[]> tratamientos = (List<String[]>) request.getAttribute("tratamientos");
                        if (tratamientos != null) {
                            for (String[] tr : tratamientos) {
                    %>
                        <option value="<%= tr[0] %>"><%= tr[1] %></option>
                    <%      }
                        } %>
                </select>
            </div>
            <div>
                <label>Método de Pago:</label>
                <select name="metodo_pago" required>
                    <option value="Efectivo">Efectivo</option>
                    <option value="Tarjeta">Tarjeta</option>
                    <option value="Transferencia">Transferencia</option>
                </select>
            </div>
            <div class="full">
                <label>Diagnóstico y Notas Clínicas:</label>
                <input type="text" name="diagnostico" placeholder="Detalle clínico de la consulta" required>
            </div>
            <div class="full">
                <button type="submit">Guardar Consulta y Registrar Pago</button>
            </div>
        </form>
    </div>
</body>
</html>