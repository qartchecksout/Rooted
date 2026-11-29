<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My Gardening Projects — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 10px;">
            <div>
                <h2 style="margin-bottom: 4px;">My Gardening Projects</h2>
                <p style="margin-top: 0; color: #555e4b;">Track your personal garden builds, raised beds, seed trays, and harvest milestones.</p>
            </div>
            <div>
                <a href="${pageContext.request.contextPath}/projects/new" class="btn">+ New Project</a>
            </div>
        </div>

        <c:if test="${param.created eq 'true'}">
            <div class="alert-success" style="margin-top: 16px;">Gardening project created!</div>
        </c:if>
        <c:if test="${param.updated eq 'true'}">
            <div class="alert-success" style="margin-top: 16px;">Project progress updated!</div>
        </c:if>
        <c:if test="${param.deleted eq 'true'}">
            <div class="alert-success" style="margin-top: 16px;">Project removed.</div>
        </c:if>

        <section style="margin-top: 18px;">
            <c:choose>
                <c:when test="${not empty projects}">
                    <c:forEach var="project" items="${projects}">
                        <article>
                            <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 8px;">
                                <h3 style="margin: 0;"><c:out value="${project.title}"/></h3>
                                <span class="badge ${project.status eq 'Completed' ? 'badge-approved' : (project.status eq 'Planning' ? 'badge-pending' : 'badge-gardener')}">
                                    <c:out value="${project.status}"/> &middot; <c:out value="${project.progressPercent}"/>%
                                </span>
                            </div>

                            <div class="progress-track">
                                <div class="progress-fill" style="width: ${project.progressPercent}%;"></div>
                            </div>

                            <p style="white-space: pre-wrap; color: #383d30; margin-top: 10px;"><c:out value="${project.description}"/></p>
                            <p style="font-size: 0.85rem; color: #777663;">Last updated: <c:out value="${project.updatedAt}"/></p>

                            <div style="margin-top: 10px;">
                                <a href="${pageContext.request.contextPath}/projects/edit?id=${project.id}" class="btn btn-sm">Update Progress</a>
                                <form action="${pageContext.request.contextPath}/projects/delete" method="POST" style="display: inline; margin-left: 8px;">
                                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                                    <input type="hidden" name="id" value="${project.id}">
                                    <button type="submit" class="btn btn-danger btn-sm"
                                            onclick="return confirm('Delete this project?');">Delete</button>
                                </form>
                            </div>
                        </article>
                    </c:forEach>
                </c:when>
                <c:otherwise>
                    <p style="text-align: center; padding: 25px;">
                        You haven't added any gardening projects yet.
                        <a href="${pageContext.request.contextPath}/projects/new">Start tracking your first garden project!</a>
                    </p>
                </c:otherwise>
            </c:choose>
        </section>
    </main>

    <footer>
        <p>Made with care and a little dirt. &copy; Rooted</p>
    </footer>

</body>
</html>
