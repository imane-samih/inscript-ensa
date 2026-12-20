<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="entete.jspf" %>

<c:if test="${not empty erreurs}">
  <p style="color:red;">Le formulaire contient ${erreurs.size()} erreur(s).</p>
</c:if>

<form action="<c:url value='/admin/modules/nouveau'/>" method="post">
  <p><label>Code : <input type="text" name="code" value="<c:out value='${param.code}'/>"></label>
    <span style="color:red;"><c:out value="${erreurs.code}"/></span></p>
  <p><label>Intitulé : <input type="text" name="intitule" value="<c:out value='${param.intitule}'/>"></label>
    <span style="color:red;"><c:out value="${erreurs.intitule}"/></span></p>
  <p><label>Filière (GI ou GM) : <input type="text" name="filiere" value="<c:out value='${param.filiere}'/>"></label>
    <span style="color:red;"><c:out value="${erreurs.filiere}"/></span></p>
  <p><label>Semestre : <input type="text" name="semestre" value="<c:out value='${param.semestre}'/>"></label>
    <span style="color:red;"><c:out value="${erreurs.semestre}"/></span></p>
  <p><label>Places : <input type="text" name="places" value="<c:out value='${param.places}'/>"></label>
    <span style="color:red;"><c:out value="${erreurs.places}"/></span></p>
  <p><input type="submit" value="Créer"></p>
</form>

<%@ include file="pied.jspf" %>
