<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Edit Gardening Tip — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <p style="font-size: 0.95rem; margin-bottom: 12px;">
            <a href="${pageContext.request.contextPath}/dashboard">&larr; Back to Dashboard</a>
        </p>

        <section>
            <h2>Edit Gardening Tip</h2>

            <c:if test="${not empty error}">
                <div class="alert-error">
                    <strong>Error:</strong> <c:out value="${error}"/>
                </div>
            </c:if>

            <form action="${pageContext.request.contextPath}/tips/edit?csrfToken=<c:out value='${sessionScope.csrfToken}'/>" method="POST" enctype="multipart/form-data"
                  style="max-width: 680px; margin-top: 20px;">
                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="id" value="${tip.id}">

                <div class="form-group">
                    <label for="title">Tip Title:</label>
                    <input type="text" id="title" name="title" class="form-control"
                           value="<c:out value='${tip.title}'/>" required>
                </div>

                <div class="form-group">
                    <label for="description">Description:</label>
                    <textarea id="description" name="description" class="form-control" rows="7" required><c:out value='${tip.description}'/></textarea>
                </div>

                <c:if test="${not empty tip.photoUrl}">
                    <div class="form-group">
                        <label>Current Photo:</label>
                        <img class="tip-photo"
                             src="${tip.photoUrl.startsWith('/') ? pageContext.request.contextPath.concat(tip.photoUrl) : tip.photoUrl}"
                             alt="Current tip photo">
                    </div>
                </c:if>

                <div class="form-group">
                    <label for="photo">Replace Photo (Optional):</label>
                    <input type="file" id="photo" name="photo" accept="image/*" class="form-control">
                </div>

                <c:set var="extUrl" value="${not empty tip.photoUrl and not tip.photoUrl.startsWith('/') ? tip.photoUrl : ''}"/>
                <div class="form-group">
                    <label for="photoUrl">Or Update Photo URL (Optional):</label>
                    <input type="url" id="photoUrl" name="photoUrl" class="form-control"
                           value="<c:out value='${extUrl}'/>">
                </div>

                <div style="margin-top: 20px;">
                    <button type="submit" class="btn">Save Changes</button>
                    <a href="${pageContext.request.contextPath}/dashboard" style="margin-left: 14px; font-size: 0.95rem;">Cancel</a>
                </div>
            </form>
        </section>
    </main>

    <footer>
        <p>Made with care and a little dirt. &copy; Rooted</p>
    </footer>

</body>
</html>
