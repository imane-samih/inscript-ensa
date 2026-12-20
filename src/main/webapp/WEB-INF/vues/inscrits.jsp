<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="entete.jspf" %>

<c:choose>
  <%-- Les inscrits d'un module (?code=M231) --%>
  <c:when test="${not empty module}">
    <p>${inscrits.size()} inscrit(s), ${module.places} place(s) restante(s).</p>
    <ul>
      <c:forEach var="e" items="${inscrits}">
        <li><c:out value="${e.cne}"/> - <c:out value="${e.prenom}"/> <c:out value="${e.nom}"/></li>
      </c:forEach>
    </ul>
    <p><a href="<c:url value='/admin/inscrits'/>">Retour à la liste</a></p>
  </c:when>

  <%-- Le tableau de tous les modules --%>
  <c:otherwise>
    <c:if test="${not empty flash}">
      <p style="font-weight:bold; background:#eef; padding:6px;"><c:out value="${flash}"/></p>
    </c:if>
    <table border="1">
      <tr><th>Module</th><th>Intitulé</th><th>Inscrits</th><th>Places restantes</th><th></th></tr>
      <c:forEach var="l" items="${lignes}">
        <tr>
          <td><a href="<c:url value='/admin/inscrits?code=${l.module.code}'/>"><c:out value="${l.module.code}"/></a></td>
          <td><c:out value="${l.module.intitule}"/></td>
          <td>${l.inscrits}</td>
          <td>${l.module.places}</td>
          <td><form action="<c:url value='/admin/modules/supprimer'/>" method="post" style="display:inline;">
                <input type="hidden" name="code" value="<c:out value='${l.module.code}'/>">
                <input type="submit" value="Supprimer">
              </form></td>
        </tr>
      </c:forEach>
    </table>

    <form action="<c:url value='/admin/maintenance'/>" method="post">
      <p>Maintenance : <strong>${maintenance ? 'activée' : 'désactivée'}</strong>
        <input type="submit" value="${maintenance ? 'Désactiver' : 'Activer'} la maintenance"></p>
    </form>
    <p><a href="<c:url value='/admin/modules/nouveau'/>">Créer un module</a></p>
  </c:otherwise>
</c:choose>

<%@ include file="pied.jspf" %>
