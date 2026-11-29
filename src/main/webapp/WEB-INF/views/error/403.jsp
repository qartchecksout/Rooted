<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Access Denied (403) — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <section style="text-align: center; padding: 40px 20px;">
            <h2>🔒 403 — Administrator Access Required</h2>
            <p style="font-size: 1.05rem; color: #555e4b; max-width: 600px; margin: 15px auto;">
                <c:out value="${not empty errorMessage ? errorMessage : 'You do not have permission to view this page.'}"/>
            </p>
            <div style="margin-top: 24px;">
                <a href="${pageContext.request.contextPath}/dashboard" class="btn">Go to My Dashboard</a>
                <a href="${pageContext.request.contextPath}/home" class="btn btn-secondary" style="margin-left: 10px;">Home</a>
            </div>
        </section>
    </main>

    <footer>
        <p>Made with care and a little dirt. &copy; Rooted</p>
    </footer>

</body>
</html>
