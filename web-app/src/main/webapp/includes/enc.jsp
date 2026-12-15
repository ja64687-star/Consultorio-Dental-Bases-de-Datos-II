<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<div class="barra-superior">
    <a href="srv_pac">Pacientes</a>
    <a href="srv_cit">Citas</a>
    <a href="srv_con">Consultas</a>
    <span>
        <%= session.getAttribute("nombre_usuario") != null ? session.getAttribute("nombre_usuario") : "" %>
        <%= session.getAttribute("rol") != null ? "(" + session.getAttribute("rol") + ")" : "" %>
    </span>
    <a href="srv_sal">Salir</a>
</div>