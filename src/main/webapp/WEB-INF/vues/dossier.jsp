<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="entete.jspf" %>

<c:if test="${not empty flash}">
  <p style="font-weight:bold; background:#eef; padding:6px;"><c:out value="${flash}"/></p>
</c:if>

<p>CNE <c:out value="${etudiant.cne}"/>, filière <c:out value="${etudiant.filiere}"/></p>

<h2>Inscriptions (${inscriptions.size()})</h2>
<ul>
  <c:forEach var="m" items="${inscriptions}">
    <li><c:out value="${m.code}"/> - <c:out value="${m.intitule}"/> (semestre ${m.semestre})</li>
  </c:forEach>
</ul>

<p>Panier : ${tailleMonPanier} module(s). Étudiants connectés : ${connectes}</p>
<p style="color:#666; font-size:0.9em;">Session <c:out value="${pageContext.session.id}"/>,
  expire après ${pageContext.session.maxInactiveInterval} s d'inactivité</p>

<%@ include file="pied.jspf" %>
