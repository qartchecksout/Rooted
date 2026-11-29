<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gardener Dashboard — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <section class="welcome">
            <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 10px;">
                <div>
                    <h2 style="margin: 0; border: none; padding: 0;">Gardener Dashboard — <c:out value="${user.username}"/></h2>
                    <p style="margin: 6px 0 0 0;">Manage your shared tips, gardening projects, ongoing discussions, and profile.</p>
                </div>
                <c:if test="${user.role eq 'ADMIN'}">
                    <a href="${pageContext.request.contextPath}/admin" class="btn">Open Admin Panel</a>
                </c:if>
            </div>
        </section>

        <c:if test="${param.tipPending eq 'true'}">
            <div class="alert-success">Your gardening tip was submitted and is awaiting admin approval!</div>
        </c:if>
        <c:if test="${param.tipUpdated eq 'true'}">
            <div class="alert-success">Your gardening tip has been updated!</div>
        </c:if>
        <c:if test="${param.tipDeleted eq 'true'}">
            <div class="alert-success">Your gardening tip was deleted.</div>
        </c:if>

        <div class="stats-grid">
            <div class="stat-card">
                <div class="stat-num"><c:out value="${myTips.size()}"/></div>
                <div>Shared Tips</div>
            </div>
            <div class="stat-card">
                <div class="stat-num"><c:out value="${myProjects.size()}"/></div>
                <div>Gardening Projects</div>
            </div>
            <div class="stat-card">
                <div class="stat-num"><c:out value="${myThreads.size()}"/></div>
                <div>Discussions Started</div>
            </div>
            <div class="stat-card">
                <div class="stat-num"><c:out value="${myJournals.size()}"/></div>
                <div>Journal Entries</div>
            </div>
        </div>

        <%-- 1. Tip Sharing --%>
        <section>
            <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 8px;">
                <h2>Tip Sharing</h2>
                <a href="${pageContext.request.contextPath}/tips/new" class="btn btn-sm">+ Share a Tip</a>
            </div>
            <c:choose>
                <c:when test="${not empty myTips}">
                    <table>
                        <thead>
                            <tr>
                                <th style="width: 45%;">Title</th>
                                <th style="width: 18%;">Status</th>
                                <th style="width: 17%;">Shared</th>
                                <th style="width: 20%;">Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="tip" items="${myTips}">
                                <tr>
                                    <td><a href="${pageContext.request.contextPath}/tips?id=${tip.id}"><strong><c:out value="${tip.title}"/></strong></a></td>
                                    <td>
                                        <span class="badge ${tip.status eq 'APPROVED' ? 'badge-approved' : (tip.status eq 'PENDING' ? 'badge-pending' : 'badge-rejected')}">
                                            <c:out value="${tip.status}"/>
                                        </span>
                                    </td>
                                    <td style="font-size: 0.85rem; color: #666;"><c:out value="${tip.createdAt}"/></td>
                                    <td>
                                        <a href="${pageContext.request.contextPath}/tips/edit?id=${tip.id}" class="btn btn-sm">Edit</a>
                                        <form action="${pageContext.request.contextPath}/tips/delete" method="POST" style="display: inline;">
                                            <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                                            <input type="hidden" name="id" value="${tip.id}">
                                            <button type="submit" class="btn btn-danger btn-sm"
                                                    onclick="return confirm('Delete this tip?');">Delete</button>
                                        </form>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </c:when>
                <c:otherwise>
                    <p>You haven't shared any gardening tips yet. <a href="${pageContext.request.contextPath}/tips/new">Share your first tip!</a></p>
                </c:otherwise>
            </c:choose>
        </section>

        <%-- 2. Manage Gardening Projects --%>
        <section>
            <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 8px;">
                <h2>My Gardening Projects</h2>
                <div>
                    <a href="${pageContext.request.contextPath}/projects" style="margin-right: 10px;">View All</a>
                    <a href="${pageContext.request.contextPath}/projects/new" class="btn btn-sm">+ New Project</a>
                </div>
            </div>
            <c:choose>
                <c:when test="${not empty myProjects}">
                    <c:forEach var="project" items="${myProjects}">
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
                            <p style="margin: 6px 0;"><c:out value="${project.description}"/></p>
                            <a href="${pageContext.request.contextPath}/projects/edit?id=${project.id}" class="btn btn-sm">Update Progress</a>
                        </article>
                    </c:forEach>
                </c:when>
                <c:otherwise>
                    <p>No active gardening projects yet. <a href="${pageContext.request.contextPath}/projects/new">Start tracking a project!</a></p>
                </c:otherwise>
            </c:choose>
        </section>

        <%-- 3. Ongoing Discussions --%>
        <section>
            <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 8px;">
                <h2>Ongoing Community Discussions</h2>
                <a href="${pageContext.request.contextPath}/threads/new" class="btn btn-sm">+ Start Discussion</a>
            </div>
            <c:choose>
                <c:when test="${not empty recentDiscussions}">
                    <table>
                        <thead>
                            <tr>
                                <th style="width: 48%;">Topic</th>
                                <th style="width: 24%;">Board</th>
                                <th style="width: 16%;">Author</th>
                                <th style="width: 12%;">Replies</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="t" items="${recentDiscussions}">
                                <tr>
                                    <td><a href="${pageContext.request.contextPath}/threads?id=${t.id}"><strong><c:out value="${t.title}"/></strong></a></td>
                                    <td><a href="${pageContext.request.contextPath}/forums?id=${t.forumId}"><c:out value="${t.forumName}"/></a></td>
                                    <td><c:out value="${t.authorName}"/></td>
                                    <td><c:out value="${t.postCount > 1 ? t.postCount - 1 : 0}"/></td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </c:when>
                <c:otherwise>
                    <p>No ongoing discussions yet.</p>
                </c:otherwise>
            </c:choose>
        </section>

        <%-- 4. Profile Management --%>
        <section>
            <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 8px;">
                <h2>Profile &amp; Preferences</h2>
                <a href="${pageContext.request.contextPath}/profile/edit" class="btn btn-sm">Edit Profile &amp; Preferences</a>
            </div>
            <p><strong>Email:</strong> <c:out value="${user.email}"/></p>
            <p><strong>Garden Preferences:</strong>
                <c:out value="${not empty user.preferences ? user.preferences : 'Not set yet'}"/>
            </p>
            <p><strong>Bio:</strong>
                <c:out value="${not empty user.bio ? user.bio : 'No bio added yet.'}"/>
            </p>
        </section>
    </main>

    <footer>
        <p>Made with care and a little dirt. &copy; Rooted</p>
    </footer>

</body>
</html>
