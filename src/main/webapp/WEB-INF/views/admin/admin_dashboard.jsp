<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Admin Dashboard — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <section class="welcome">
            <h2 style="margin: 0; border: none; padding: 0;">Admin Dashboard</h2>
            <p style="margin: 6px 0 0 0;">Manage community users, moderate shared content, configure system settings, and monitor activity.</p>
        </section>

        <%-- Confirmation / Error Alerts --%>
        <c:if test="${param.userCreated eq 'true'}"><div class="alert-success">User account created successfully!</div></c:if>
        <c:if test="${param.userUpdated eq 'true'}"><div class="alert-success">User account updated successfully!</div></c:if>
        <c:if test="${param.userDeleted eq 'true'}"><div class="alert-success">User account deleted.</div></c:if>
        <c:if test="${param.moderated eq 'true'}"><div class="alert-success">Content moderation status updated!</div></c:if>
        <c:if test="${param.settingsSaved eq 'true'}"><div class="alert-success">System settings updated successfully!</div></c:if>
        <c:if test="${not empty param.error}"><div class="alert-error"><strong>Error:</strong> <c:out value="${param.error}"/></div></c:if>

        <%-- Quick Jump Links --%>
        <p style="margin-bottom: 18px;">
            Jump to:
            <a href="#monitoring">Activity Monitoring</a> &middot;
            <a href="#moderation">Content Moderation (${pendingTips.size()} pending)</a> &middot;
            <a href="#users">User Management (${users.size()})</a> &middot;
            <a href="#settings">System Settings</a>
        </p>

        <%-- 4. Activity Monitoring & Overview --%>
        <section id="monitoring">
            <h2>Activity Monitoring &amp; System Alerts</h2>

            <div class="stats-grid">
                <div class="stat-card">
                    <div class="stat-num"><c:out value="${users.size()}"/></div>
                    <div>Total Users</div>
                </div>
                <div class="stat-card">
                    <div class="stat-num"><c:out value="${pendingTips.size()}"/></div>
                    <div>Tips Pending Approval</div>
                </div>
                <div class="stat-card">
                    <div class="stat-num"><c:out value="${threadCount}"/></div>
                    <div>Discussion Topics</div>
                </div>
                <div class="stat-card">
                    <div class="stat-num"><c:out value="${projectCount}"/></div>
                    <div>Gardening Projects</div>
                </div>
            </div>

            <c:if test="${pendingTips.size() > 0}">
                <div class="alert-error" style="background: #fff3cd; color: #664d03; border-color: #ffecb5;">
                    <strong>Alert:</strong> There are <strong>${pendingTips.size()}</strong> tip(s) waiting in the moderation queue.
                </div>
            </c:if>
            <c:if test="${settings['registration_open'] ne 'true'}">
                <div class="alert-error" style="background: #fff3cd; color: #664d03; border-color: #ffecb5;">
                    <strong>Notice:</strong> Public user registration is currently paused.
                </div>
            </c:if>

            <h3>Recent Activity</h3>
            <table>
                <thead>
                    <tr>
                        <th style="width: 18%;">Time</th>
                        <th style="width: 16%;">User</th>
                        <th style="width: 22%;">Action</th>
                        <th style="width: 44%;">Details</th>
                    </tr>
                </thead>
                <tbody>
                    <c:choose>
                        <c:when test="${not empty recentLogs}">
                            <c:forEach var="log" items="${recentLogs}">
                                <tr>
                                    <td style="font-size: 0.85rem; color: #666;"><c:out value="${log.createdAt}"/></td>
                                    <td><strong><c:out value="${log.username}"/></strong></td>
                                    <td><code><c:out value="${log.action}"/></code></td>
                                    <td><c:out value="${log.details}"/></td>
                                </tr>
                            </c:forEach>
                        </c:when>
                        <c:otherwise>
                            <tr><td colspan="4">No activity recorded yet.</td></tr>
                        </c:otherwise>
                    </c:choose>
                </tbody>
            </table>
        </section>

        <%-- 2. Content Moderation --%>
        <section id="moderation">
            <h2>Content Moderation (Gardening Tips)</h2>

            <h3>Pending Approval (<c:out value="${pendingTips.size()}"/>)</h3>
            <c:choose>
                <c:when test="${not empty pendingTips}">
                    <c:forEach var="tip" items="${pendingTips}">
                        <article>
                            <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 8px;">
                                <h4 style="margin: 0;"><c:out value="${tip.title}"/></h4>
                                <span class="badge badge-pending">PENDING</span>
                            </div>
                            <p style="font-size: 0.9rem; color: #666;">
                                By <strong><c:out value="${tip.authorName}"/></strong> &middot; <c:out value="${tip.createdAt}"/>
                            </p>
                            <c:if test="${not empty tip.photoUrl}">
                                <img class="tip-photo" style="max-height: 200px;"
                                     src="${tip.photoUrl.startsWith('/') ? pageContext.request.contextPath.concat(tip.photoUrl) : tip.photoUrl}"
                                     alt="Tip photo">
                            </c:if>
                            <p><c:out value="${tip.description}"/></p>
                            <form action="${pageContext.request.contextPath}/admin/moderate" method="POST" style="display: inline;">
                                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                                <input type="hidden" name="tipId" value="${tip.id}">
                                <button type="submit" name="decision" value="APPROVE" class="btn btn-sm">Approve</button>
                                <button type="submit" name="decision" value="REJECT" class="btn btn-secondary btn-sm" style="margin-left: 6px;">Reject</button>
                                <button type="submit" name="decision" value="DELETE" class="btn btn-danger btn-sm" style="margin-left: 6px;"
                                        onclick="return confirm('Permanently delete this tip?');">Delete</button>
                            </form>
                        </article>
                    </c:forEach>
                </c:when>
                <c:otherwise>
                    <p style="color: #555e4b;">All caught up! No pending tips awaiting moderation.</p>
                </c:otherwise>
            </c:choose>

            <h3 style="margin-top: 24px;">All Submitted Tips (<c:out value="${allTips.size()}"/>)</h3>
            <table>
                <thead>
                    <tr>
                        <th style="width: 36%;">Title</th>
                        <th style="width: 18%;">Author</th>
                        <th style="width: 16%;">Status</th>
                        <th style="width: 30%;">Moderation Actions</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="tip" items="${allTips}">
                        <tr>
                            <td><a href="${pageContext.request.contextPath}/tips?id=${tip.id}"><c:out value="${tip.title}"/></a></td>
                            <td><c:out value="${tip.authorName}"/></td>
                            <td>
                                <span class="badge ${tip.status eq 'APPROVED' ? 'badge-approved' : (tip.status eq 'PENDING' ? 'badge-pending' : 'badge-rejected')}">
                                    <c:out value="${tip.status}"/>
                                </span>
                            </td>
                            <td>
                                <form action="${pageContext.request.contextPath}/admin/moderate" method="POST" style="display: inline;">
                                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                                    <input type="hidden" name="tipId" value="${tip.id}">
                                    <c:if test="${tip.status ne 'APPROVED'}">
                                        <button type="submit" name="decision" value="APPROVE" class="btn btn-sm">Approve</button>
                                    </c:if>
                                    <c:if test="${tip.status ne 'REJECTED'}">
                                        <button type="submit" name="decision" value="REJECT" class="btn btn-secondary btn-sm">Reject</button>
                                    </c:if>
                                    <button type="submit" name="decision" value="DELETE" class="btn btn-danger btn-sm"
                                            onclick="return confirm('Delete this tip?');">Delete</button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </section>

        <%-- 1. User Management --%>
        <section id="users">
            <h2>User Management</h2>

            <table>
                <thead>
                    <tr>
                        <th style="width: 8%;">ID</th>
                        <th style="width: 20%;">Username</th>
                        <th style="width: 26%;">Email</th>
                        <th style="width: 14%;">Role</th>
                        <th style="width: 32%;">Actions</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="u" items="${users}">
                        <tr>
                            <td><c:out value="${u.id}"/></td>
                            <td>
                                <a href="${pageContext.request.contextPath}/profile?id=${u.id}">
                                    <strong><c:out value="${u.username}"/></strong>
                                </a>
                            </td>
                            <td><c:out value="${u.email}"/></td>
                            <td>
                                <span class="badge ${u.role eq 'ADMIN' ? 'badge-admin' : 'badge-gardener'}">
                                    <c:out value="${u.role}"/>
                                </span>
                            </td>
                            <td>
                                <a href="${pageContext.request.contextPath}/admin/users/edit?id=${u.id}" class="btn btn-sm">Edit</a>
                                <c:if test="${u.id != sessionScope.userId}">
                                    <form action="${pageContext.request.contextPath}/admin/users/delete" method="POST" style="display: inline; margin-left: 6px;">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                                        <input type="hidden" name="id" value="${u.id}">
                                        <button type="submit" class="btn btn-danger btn-sm"
                                                onclick="return confirm('Delete user ${u.username}?');">Delete</button>
                                    </form>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>

            <h3 style="margin-top: 24px;">Create New User Account</h3>
            <form action="${pageContext.request.contextPath}/admin/users/create" method="POST" style="max-width: 560px;">
                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                <div class="form-group">
                    <label for="newUsername">Username:</label>
                    <input type="text" id="newUsername" name="username" class="form-control" required>
                </div>
                <div class="form-group">
                    <label for="newEmail">Email:</label>
                    <input type="email" id="newEmail" name="email" class="form-control" required>
                </div>
                <div class="form-group">
                    <label for="newPassword">Temporary Password (min 6 chars):</label>
                    <input type="password" id="newPassword" name="password" class="form-control" required>
                </div>
                <div class="form-group">
                    <label for="newRole">Role:</label>
                    <select id="newRole" name="role" class="form-control">
                        <option value="GARDENER">GARDENER</option>
                        <option value="ADMIN">ADMIN</option>
                    </select>
                </div>
                <button type="submit" class="btn">Create User</button>
            </form>
        </section>

        <%-- 3. System Settings --%>
        <section id="settings">
            <h2>System Settings</h2>
            <form action="${pageContext.request.contextPath}/admin/settings" method="POST" style="max-width: 620px;">
                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                <div class="form-group">
                    <label for="site_title">Platform Tagline / Title:</label>
                    <input type="text" id="site_title" name="site_title" class="form-control"
                           value="<c:out value='${settings["site_title"]}'/>" required>
                </div>

                <div class="form-group">
                    <label for="community_notice">Homepage Community Note:</label>
                    <textarea id="community_notice" name="community_notice" class="form-control" rows="3"><c:out value='${settings["community_notice"]}'/></textarea>
                </div>

                <div class="form-group">
                    <label for="registration_open">Allow New User Registrations:</label>
                    <select id="registration_open" name="registration_open" class="form-control">
                        <option value="true" ${settings['registration_open'] eq 'true' ? 'selected' : ''}>Open (Anyone can register)</option>
                        <option value="false" ${settings['registration_open'] eq 'false' ? 'selected' : ''}>Paused (Admin-only creation)</option>
                    </select>
                </div>

                <div class="form-group">
                    <label for="require_tip_approval">Require Admin Approval for Shared Tips:</label>
                    <select id="require_tip_approval" name="require_tip_approval" class="form-control">
                        <option value="true" ${settings['require_tip_approval'] eq 'true' ? 'selected' : ''}>Yes — Queue new tips for moderation</option>
                        <option value="false" ${settings['require_tip_approval'] eq 'false' ? 'selected' : ''}>No — Publish gardener tips immediately</option>
                    </select>
                </div>

                <button type="submit" class="btn">Save System Settings</button>
            </form>
        </section>
    </main>

    <footer>
        <p>Made with care and a little dirt. &copy; Rooted</p>
    </footer>

</body>
</html>
