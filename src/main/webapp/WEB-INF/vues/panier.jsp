<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="entete.jspf" %>

<c:choose>
  <c:when test="${empty modules}">
    <p>Votre panier est vide.</p>
  </c:when>
  <c:otherwise>
    <ul>
      <c:forEach var="m" items="${modules}">
        <li><c:out value="${m.code}"/> - <c:out value="${m.intitule}"/>
          <form action="<c:url value='/etudiant/panier'/>" method="post" style="display:inline;">
            <input type="hidden" name="action" value="retirer">
            <input type="hidden" name="code" value="<c:out value='${m.code}'/>">
            <input type="submit" value="Retirer">
          </form></li>
      </c:forEach>
    </ul>
    <form action="<c:url value='/etudiant/panier'/>" method="post">
      <input type="hidden" name="action" value="valider">
      <input type="submit" value="Valider">
    </form>
  </c:otherwise>
</c:choose>

<%@ include file="pied.jspf" %>
