<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Access Forbidden (403) — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <section style="text-align: center; padding: 40px 20px;">
            <h2>🔒 <c:out value="${not empty errorTitle ? errorTitle : '403 — Request Blocked'}"/></h2>
            <p style="font-size: 1.05rem; color: #555e4b; max-width: 600px; margin: 15px auto;">
                <c:out value="${not empty errorMessage ? errorMessage : 'Your session or security token could not be verified, or you do not have permission for this page. Please refresh and try again.'}"/>
            </p>
            <div style="margin-top: 24px;">
                <a href="${pageContext.request.contextPath}/home" class="btn">&larr; Return to Garden Gate (Home)</a>
            </div>
        </section>
    </main>

    <footer>
        <p>Made with care and a little dirt. &copy; Rooted</p>
    </footer>

</body>
</html>
