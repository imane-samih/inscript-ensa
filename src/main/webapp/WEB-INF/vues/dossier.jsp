<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="entete.jspf" %>

<c:if test="${not empty flash}">
  <p style="font-weight:bold; background:#eef; padding:6px;"><c:out value="${flash}"/></p>
</c:if>

<p>CNE <c:out value="${etudiant.cne}"/>, filière <c:out value="${etudiant.filiere}"/></p>

<h2>Inscriptions (${inscriptions.size()})</h2>
<ul>
  <c:forEach var="i" items="${inscriptions}">
    <li><c:out value="${i.module.code}"/> - <c:out value="${i.module.intitule}"/>
      (semestre ${i.module.semestre}, inscrit(e) le ${i.dateInscription})</li>
  </c:forEach>
</ul>

<%-- R4 : un bouton par semestre de la filière, tout ou rien --%>
<h2>Inscription à tout un semestre</h2>
<c:forEach var="s" items="${semestres}">
  <form action="<c:url value='/etudiant/semestre'/>" method="post" style="display:inline;">
    <input type="hidden" name="semestre" value="${s}">
    <input type="submit" value="S'inscrire à tout le semestre ${s}">
  </form>
</c:forEach>

<p>Panier : ${tailleMonPanier} module(s). Étudiants connectés : ${connectes}</p>
<p style="color:#666; font-size:0.9em;">Session <c:out value="${pageContext.session.id}"/>,
  expire après ${pageContext.session.maxInactiveInterval} s d'inactivité</p>

<%@ include file="pied.jspf" %>
