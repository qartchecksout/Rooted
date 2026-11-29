<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>New Gardening Project — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <p style="font-size: 0.95rem; margin-bottom: 12px;">
            <a href="${pageContext.request.contextPath}/projects">&larr; Back to My Projects</a>
        </p>

        <section>
            <h2>Start a Personal Gardening Project</h2>
            <p>Plan a raised bed, herb window box, compost bin, or seasonal planting goal.</p>

            <c:if test="${not empty error}">
                <div class="alert-error"><strong>Error:</strong> <c:out value="${error}"/></div>
            </c:if>

            <form action="${pageContext.request.contextPath}/projects/new" method="POST" style="max-width: 650px; margin-top: 20px;">
                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                <div class="form-group">
                    <label for="title">Project Title:</label>
                    <input type="text" id="title" name="title" class="form-control"
                           placeholder="e.g. Spring Balcony Herb Box"
                           value="<c:out value='${title}'/>" required autofocus>
                </div>

                <div class="form-group">
                    <label for="description">Description &amp; Plan:</label>
                    <textarea id="description" name="description" class="form-control" rows="6"
                              placeholder="List plants, materials, soil mix, and goals..." required><c:out value='${description}'/></textarea>
                </div>

                <div class="form-group">
                    <label for="status">Current Stage:</label>
                    <select id="status" name="status" class="form-control">
                        <option value="Planning" ${status eq 'Planning' ? 'selected' : ''}>Planning</option>
                        <option value="In Progress" ${empty status or status eq 'In Progress' ? 'selected' : ''}>In Progress</option>
                        <option value="Completed" ${status eq 'Completed' ? 'selected' : ''}>Completed</option>
                    </select>
                </div>

                <div class="form-group">
                    <label for="progressPercent">Initial Progress (%):</label>
                    <input type="number" id="progressPercent" name="progressPercent" class="form-control"
                           min="0" max="100" value="${not empty progressPercent ? progressPercent : 10}" required>
                </div>

                <div style="margin-top: 20px;">
                    <button type="submit" class="btn">Create Project</button>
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
