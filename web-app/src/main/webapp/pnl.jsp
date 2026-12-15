<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <title>Panel Principal</title>
    <link rel="stylesheet" href="css/est.css">
</head>
<body class="pagina">
    <%@ include file="includes/enc.jsp" %>
    <div class="contenedor">
        <h2>Bienvenido, <%= session.getAttribute("nombre") %></h2>
        <p>Rol activo: <strong><%= session.getAttribute("rol") %></strong></p>
    </div>
</body>
</html>