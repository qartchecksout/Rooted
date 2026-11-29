<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Update Gardening Project — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <p style="font-size: 0.95rem; margin-bottom: 12px;">
            <a href="${pageContext.request.contextPath}/projects">&larr; Back to My Projects</a>
        </p>

        <section>
            <h2>Update Project: <c:out value="${project.title}"/></h2>

            <c:if test="${not empty error}">
                <div class="alert-error"><strong>Error:</strong> <c:out value="${error}"/></div>
            </c:if>

            <form action="${pageContext.request.contextPath}/projects/edit" method="POST" style="max-width: 650px; margin-top: 20px;">
                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="id" value="${project.id}">

                <div class="form-group">
                    <label for="title">Project Title:</label>
                    <input type="text" id="title" name="title" class="form-control"
                           value="<c:out value='${project.title}'/>" required>
                </div>

                <div class="form-group">
                    <label for="description">Description &amp; Latest Notes:</label>
                    <textarea id="description" name="description" class="form-control" rows="6" required><c:out value='${project.description}'/></textarea>
                </div>

                <div class="form-group">
                    <label for="status">Stage:</label>
                    <select id="status" name="status" class="form-control">
                        <option value="Planning" ${project.status eq 'Planning' ? 'selected' : ''}>Planning</option>
                        <option value="In Progress" ${project.status eq 'In Progress' ? 'selected' : ''}>In Progress</option>
                        <option value="Completed" ${project.status eq 'Completed' ? 'selected' : ''}>Completed</option>
                    </select>
                </div>

                <div class="form-group">
                    <label for="progressPercent">Progress (%):</label>
                    <input type="number" id="progressPercent" name="progressPercent" class="form-control"
                           min="0" max="100" value="${project.progressPercent}" required>
                </div>

                <div style="margin-top: 20px;">
                    <button type="submit" class="btn">Save Project Update</button>
                    <a href="${pageContext.request.contextPath}/projects" style="margin-left: 14px; font-size: 0.95rem;">Cancel</a>
                </div>
            </form>
        </section>
    </main>

    <footer>
        <p>Made with care and a little dirt. &copy; Rooted</p>
    </footer>

</body>
</html>
