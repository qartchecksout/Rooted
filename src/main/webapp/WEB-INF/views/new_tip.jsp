<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Share a Gardening Tip — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <p style="font-size: 0.95rem; margin-bottom: 12px;">
            <a href="${pageContext.request.contextPath}/tips">&larr; Back to Gardening Tips</a>
        </p>

        <section>
            <h2>Share a Gardening Tip</h2>
            <p>Help fellow gardeners with a practical tip, soil trick, pest remedy, or photo from your garden.</p>

            <c:if test="${not empty error}">
                <div class="alert-error">
                    <strong>Error:</strong> <c:out value="${error}"/>
                </div>
            </c:if>

            <form action="${pageContext.request.contextPath}/tips/new?csrfToken=<c:out value='${sessionScope.csrfToken}'/>" method="POST" enctype="multipart/form-data"
                  style="max-width: 680px; margin-top: 20px;">
                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                <div class="form-group">
                    <label for="title">Tip Title:</label>
                    <input type="text" id="title" name="title" class="form-control"
                           placeholder="e.g. Neem oil spray ratio for aphids"
                           value="<c:out value='${title}'/>" required autofocus>
                </div>

                <div class="form-group">
                    <label for="description">Description &amp; Steps:</label>
                    <textarea id="description" name="description" class="form-control" rows="7"
                              placeholder="Explain how it works, when to apply it, and any helpful precautions..." required><c:out value='${description}'/></textarea>
                </div>

                <div class="form-group">
                    <label for="photo">Upload Photo (Optional, JPG/PNG/GIF/WEBP up to 5 MB):</label>
                    <input type="file" id="photo" name="photo" accept="image/*" class="form-control">
                </div>

                <div class="form-group">
                    <label for="photoUrl">Or Paste Photo URL (Optional):</label>
                    <input type="url" id="photoUrl" name="photoUrl" class="form-control"
                           placeholder="https://example.com/my-plant.jpg"
                           value="<c:out value='${photoUrl}'/>">
                </div>

                <div style="margin-top: 20px;">
                    <button type="submit" class="btn">Submit Gardening Tip</button>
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
