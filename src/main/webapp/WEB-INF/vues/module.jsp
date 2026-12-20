<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="entete.jspf" %>

<p>Filière : <c:out value="${module.filiere}"/></p>
<p>Semestre : ${module.semestre}</p>
<p>Places : <c:choose>
    <c:when test="${module.complet}">complet</c:when>
    <c:otherwise>${module.places}</c:otherwise>
  </c:choose></p>

<%-- Bouton visible seulement pour un étudiant connecté et un module non complet (R3) --%>
<c:if test="${not empty sessionScope.cne and not module.complet}">
  <form action="<c:url value='/etudiant/panier'/>" method="post">
    <input type="hidden" name="action" value="ajouter">
    <input type="hidden" name="code" value="<c:out value='${module.code}'/>">
    <input type="submit" value="Ajouter à mon panier">
  </form>
</c:if>

<p><a href="<c:url value='/modules'/>">Retour au catalogue</a></p>

<%@ include file="pied.jspf" %>
