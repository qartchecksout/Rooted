<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><c:out value="${tip.title}"/> — Gardening Tips — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <p style="font-size: 0.95rem; margin-bottom: 14px;">
            <a href="${pageContext.request.contextPath}/tips">&larr; Back to all Gardening Tips</a>
        </p>

        <section>
            <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 8px;">
                <h2 style="margin-top: 0; border-bottom: none; padding-bottom: 0;"><c:out value="${tip.title}"/></h2>
                <c:if test="${tip.status ne 'APPROVED'}">
                    <span class="badge ${tip.status eq 'PENDING' ? 'badge-pending' : 'badge-rejected'}">
                        <c:out value="${tip.status}"/>
                    </span>
                </c:if>
            </div>

            <p style="color: #656b5c; border-bottom: 1px dotted #a8ad91; padding-bottom: 10px;">
                Shared by
                <strong>
                    <a href="${pageContext.request.contextPath}/profile?id=${tip.userId}">
                        <c:out value="${tip.authorName}"/>
                    </a>
                </strong>
                &middot; <c:out value="${tip.createdAt}"/>
            </p>

            <c:if test="${not empty tip.photoUrl}">
                <img class="tip-photo"
                     src="${tip.photoUrl.startsWith('/') ? pageContext.request.contextPath.concat(tip.photoUrl) : tip.photoUrl}"
                     alt="<c:out value='${tip.title}'/>">
            </c:if>

            <div style="white-space: pre-wrap; line-height: 1.7; font-size: 1.05rem; margin-top: 16px;"><c:out value="${tip.description}"/></div>

            <c:if test="${sessionScope.userId == tip.userId or sessionScope.role eq 'ADMIN'}">
                <div style="margin-top: 24px; padding-top: 14px; border-top: 1px dashed #c9c5b3;">
                    <a href="${pageContext.request.contextPath}/tips/edit?id=${tip.id}" class="btn btn-sm">Edit Tip</a>
                    <form action="${pageContext.request.contextPath}/tips/delete" method="POST" style="display: inline; margin-left: 8px;">
                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                        <input type="hidden" name="id" value="${tip.id}">
                        <button type="submit" class="btn btn-danger btn-sm"
                                onclick="return confirm('Delete this tip?');">Delete Tip</button>
                    </form>
                </div>
            </c:if>
        </section>
    </main>

    <footer>
        <p>Made with care and a little dirt. &copy; Rooted</p>
    </footer>

</body>
</html>
