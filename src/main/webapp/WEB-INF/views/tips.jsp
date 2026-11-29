<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gardening Tips — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 10px;">
            <div>
                <h2 style="margin-bottom: 4px;">Community Gardening Tips</h2>
                <p style="margin-top: 0; color: #555e4b;">Tried-and-tested advice, tricks, and photos shared by fellow gardeners.</p>
            </div>
            <div>
                <a href="${pageContext.request.contextPath}/tips/new" class="btn">+ Share a Gardening Tip</a>
            </div>
        </div>

        <c:if test="${param.shared eq 'true'}">
            <div class="alert-success" style="margin-top: 16px;">
                Your gardening tip has been shared with the community!
            </div>
        </c:if>

        <section style="margin-top: 18px;">
            <c:choose>
                <c:when test="${not empty tips}">
                    <c:forEach var="tip" items="${tips}">
                        <article>
                            <h3>
                                <a href="${pageContext.request.contextPath}/tips?id=${tip.id}">
                                    <c:out value="${tip.title}"/>
                                </a>
                            </h3>
                            <p>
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
                            <p style="color: #383d30;"><c:out value="${tip.excerpt}"/></p>
                            <p style="margin-top: 8px;">
                                <a href="${pageContext.request.contextPath}/tips?id=${tip.id}" style="font-size: 0.9rem;">Read full tip &rarr;</a>
                            </p>
                        </article>
                    </c:forEach>
                </c:when>
                <c:otherwise>
                    <p style="text-align: center; padding: 25px;">
                        No approved gardening tips yet.
                        <a href="${pageContext.request.contextPath}/tips/new">Be the first to share a tip!</a>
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
