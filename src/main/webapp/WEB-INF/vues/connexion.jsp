<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="entete.jspf" %>

<c:if test="${not empty erreur}">
  <p style="color:red; font-weight:bold;"><c:out value="${erreur}"/></p>
</c:if>

<form action="<c:url value='/connexion'/>" method="post">
  <p><label>Identifiant (CNE ou admin) :
    <input type="text" name="identifiant" value="<c:out value='${param.identifiant}'/>"></label></p>
  <p><label>Mot de passe : <input type="password" name="motDePasse"></label></p>
  <p><input type="submit" value="Se connecter"></p>
</form>

<%@ include file="pied.jspf" %>
