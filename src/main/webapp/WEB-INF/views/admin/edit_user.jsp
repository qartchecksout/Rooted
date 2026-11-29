<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Edit User (Admin) — Rooted</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

    <%@ include file="/WEB-INF/views/fragments/header.jspf" %>

    <main>
        <p style="font-size: 0.95rem; margin-bottom: 12px;">
            <a href="${pageContext.request.contextPath}/admin#users">&larr; Back to Admin User Management</a>
        </p>

        <section>
            <h2>Edit User Account #<c:out value="${editUser.id}"/></h2>

            <c:if test="${not empty error}">
                <div class="alert-error"><strong>Error:</strong> <c:out value="${error}"/></div>
            </c:if>

            <form action="${pageContext.request.contextPath}/admin/users/edit" method="POST" style="max-width: 550px; margin-top: 20px;">
                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="id" value="${editUser.id}">

                <div class="form-group">
                    <label for="username">Username:</label>
                    <input type="text" id="username" name="username" class="form-control"
                           value="<c:out value='${editUser.username}'/>" required>
                </div>

                <div class="form-group">
                    <label for="email">Email:</label>
                    <input type="email" id="email" name="email" class="form-control"
                           value="<c:out value='${editUser.email}'/>" required>
                </div>

                <div class="form-group">
                    <label for="role">Role:</label>
                    <select id="role" name="role" class="form-control">
                        <option value="GARDENER" ${editUser.role eq 'GARDENER' ? 'selected' : ''}>GARDENER</option>
                        <option value="ADMIN" ${editUser.role eq 'ADMIN' ? 'selected' : ''}>ADMIN</option>
                    </select>
                </div>

                <div class="form-group">
                    <label for="bio">Bio:</label>
                    <textarea id="bio" name="bio" class="form-control" rows="4"><c:out value='${editUser.bio}'/></textarea>
                </div>

                <button type="submit" class="btn">Save User Changes</button>
                <a href="${pageContext.request.contextPath}/admin#users" style="margin-left: 14px;">Cancel</a>
            </form>
        </section>
    </main>

    <footer>
        <p>Made with care and a little dirt. &copy; Rooted</p>
    </footer>

</body>
</html>
