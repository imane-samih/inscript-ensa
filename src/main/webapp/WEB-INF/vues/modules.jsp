<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="entete.jspf" %>

<c:if test="${not empty message}">
  <p style="color:red; font-weight:bold;"><c:out value="${message}"/></p>
</c:if>

<p>Filière :
  <a href="<c:url value='/modules?filiere=GI'/>">GI</a> |
  <a href="<c:url value='/modules?filiere=GM'/>">GM</a> |
  <a href="<c:url value='/modules?filiere=toutes'/>">toutes</a></p>

<table border="1">
  <tr><th>Code</th><th>Intitulé</th><th>Filière</th><th>Semestre</th><th>Places</th></tr>
  <c:forEach var="m" items="${modules}">
    <tr>
      <td><a href="<c:url value='/modules/${m.code}'/>"><c:out value="${m.code}"/></a></td>
      <td><c:out value="${m.intitule}"/></td>
      <td><c:out value="${m.filiere}"/></td>
      <td>S${m.semestre}</td>
      <td><c:choose>
            <c:when test="${m.complet}">complet</c:when>
            <c:otherwise>${m.places}</c:otherwise>
          </c:choose></td>
    </tr>
  </c:forEach>
</table>

<%@ include file="pied.jspf" %>
