<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="entete.jspf" %>

<p>${modules.size()} modules correspondent à « <c:out value="${q}"/> » :</p>
<ul>
  <c:forEach var="m" items="${modules}">
    <li><a href="<c:url value='/modules/${m.code}'/>"><c:out value="${m.code}"/> - <c:out value="${m.intitule}"/></a></li>
  </c:forEach>
</ul>

<%@ include file="pied.jspf" %>
