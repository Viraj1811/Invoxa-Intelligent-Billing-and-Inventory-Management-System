<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<jsp:include page="common/header.jsp">
    <jsp:param name="pageTitle" value="Products"/>
</jsp:include>
<jsp:include page="common/sidebar.jsp"/>
<link href="${ctx}/css/products.css" rel="stylesheet">

<div class="container-fluid py-4 page-container">
    <!-- Page Title & Actions -->
    <div class="page-header">
        <div>
            <h1 class="page-title mb-1">Products</h1>
            <p class="text-muted mb-0">Manage your product inventory</p>
        </div>
        <div class="page-actions">
            <a href="${ctx}/products/add" class="btn btn-primary">
                <i class="bi bi-plus-circle me-1" aria-hidden="true"></i>Add Product
            </a>
        </div>
    </div>

    <!-- Flash Messages -->
    <c:if test="${not empty success}">
        <div class="alert alert-success alert-dismissible fade show" role="status" id="successAlert">
            <i class="bi bi-check-circle me-2" aria-hidden="true"></i><c:out value="${success}"/>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close message"></button>
        </div>
    </c:if>
    <c:if test="${not empty error}">
        <div class="alert alert-danger alert-dismissible fade show" role="alert" id="errorAlert">
            <i class="bi bi-exclamation-triangle me-2" aria-hidden="true"></i><c:out value="${error}"/>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close message"></button>
        </div>
    </c:if>

    <!-- Toolbar: search + stock filter -->
    <div class="card dashboard-card mb-3">
        <div class="card-body table-toolbar">
            <form class="toolbar-search" action="${ctx}/products" method="get" id="searchForm" role="search">
                <label for="productSearch" class="visually-hidden">Search products by name</label>
                <div class="input-group">
                    <span class="input-group-text" aria-hidden="true"><i class="bi bi-search"></i></span>
                    <input type="search" class="form-control" name="search" placeholder="Search products by name..."
                           value="${fn:escapeXml(search)}" id="productSearch" maxlength="150" autocomplete="off">
                    <button class="btn btn-primary" type="submit">Search</button>
                </div>
            </form>
            <div class="toolbar-filter">
                <label for="stockFilter" class="form-label mb-0 me-2 text-nowrap small fw-semibold">Stock level</label>
                <select id="stockFilter" class="form-select form-select-sm" aria-controls="productsTable"
                        <c:if test="${empty products}">disabled</c:if>>
                    <option value="all">All products</option>
                    <option value="low">Low stock (under 10)</option>
                    <option value="ok">In stock (10 or more)</option>
                </select>
            </div>
        </div>
        <c:if test="${not empty search}">
            <div class="card-footer bg-transparent small d-flex flex-wrap align-items-center gap-2">
                <span>Showing results for <strong>&ldquo;<c:out value="${search}"/>&rdquo;</strong></span>
                <a href="${ctx}/products" class="link-primary">
                    <i class="bi bi-x-circle me-1" aria-hidden="true"></i>Clear search
                </a>
            </div>
        </c:if>
    </div>

    <!-- Live region announcing how many rows are visible -->
    <p class="visually-hidden" id="productCount" role="status" aria-live="polite"></p>

    <!-- Products Table / Empty states -->
    <div class="card dashboard-card">
        <c:choose>
            <c:when test="${empty products and not empty search}">
                <div class="empty-state">
                    <i class="bi bi-search" aria-hidden="true"></i>
                    <p class="empty-state-title">No products match &ldquo;<c:out value="${search}"/>&rdquo;</p>
                    <p class="empty-state-text">Check the spelling or try a shorter search term.</p>
                    <a href="${ctx}/products" class="btn btn-outline-primary btn-sm">Show all products</a>
                </div>
            </c:when>
            <c:when test="${empty products}">
                <div class="empty-state">
                    <i class="bi bi-box-seam" aria-hidden="true"></i>
                    <p class="empty-state-title">No products yet</p>
                    <p class="empty-state-text">Add your first product to start tracking inventory.</p>
                    <a href="${ctx}/products/add" class="btn btn-primary btn-sm">
                        <i class="bi bi-plus-circle me-1" aria-hidden="true"></i>Add Product
                    </a>
                </div>
            </c:when>
            <c:otherwise>
                <div class="table-responsive products-table-wrap">
                    <table class="table table-hover align-middle mb-0 products-table" id="productsTable">
                        <caption class="visually-hidden">Product inventory list</caption>
                        <thead>
                            <tr>
                                <th scope="col" class="col-num">#</th>
                                <th scope="col">Product</th>
                                <th scope="col" class="text-end">Price</th>
                                <th scope="col" class="text-end">GST</th>
                                <th scope="col" class="text-center">Stock</th>
                                <th scope="col" class="d-none d-lg-table-cell">Added</th>
                                <th scope="col" class="text-end">Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="product" items="${products}" varStatus="status">
                                <tr data-stock="${product.stockQuantity}">
                                    <td class="col-num text-muted">${status.index + 1}</td>
                                    <th scope="row" class="product-cell">
                                        <span class="product-name"><c:out value="${product.name}"/></span>
                                        <c:if test="${not empty product.description}">
                                            <span class="product-desc" title="${fn:escapeXml(product.description)}">
                                                <c:out value="${product.description}"/>
                                            </span>
                                        </c:if>
                                    </th>
                                    <td class="text-end text-nowrap fw-semibold">
                                        <fmt:formatNumber value="${product.price}" type="currency" currencySymbol="&#8377;"/>
                                    </td>
                                    <td class="text-end text-nowrap">
                                        <fmt:formatNumber value="${product.gstPercentage}" maxFractionDigits="2"/>%
                                    </td>
                                    <td class="text-center">
                                        <c:choose>
                                            <c:when test="${product.stockQuantity == 0}">
                                                <span class="stock-badge stock-out">0 <span class="stock-label">Out of stock</span></span>
                                            </c:when>
                                            <c:when test="${product.stockQuantity < 10}">
                                                <span class="stock-badge stock-low">${product.stockQuantity} <span class="stock-label">Low</span></span>
                                            </c:when>
                                            <c:when test="${product.stockQuantity < 25}">
                                                <span class="stock-badge stock-mid">${product.stockQuantity} <span class="stock-label">Limited</span></span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="stock-badge stock-ok">${product.stockQuantity} <span class="stock-label">In stock</span></span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td class="d-none d-lg-table-cell text-muted text-nowrap">
                                        <fmt:formatDate value="${product.createdAt}" pattern="dd MMM yyyy"/>
                                    </td>
                                    <td class="text-end">
                                        <div class="btn-group btn-group-sm" role="group"
                                             aria-label="Actions for ${fn:escapeXml(product.name)}">
                                            <a href="${ctx}/products/edit/${product.id}"
                                               class="btn btn-outline-primary"
                                               title="Edit" aria-label="Edit ${fn:escapeXml(product.name)}">
                                                <i class="bi bi-pencil" aria-hidden="true"></i>
                                            </a>
                                            <button type="button" class="btn btn-outline-danger js-delete-product"
                                                    data-product-id="${product.id}"
                                                    data-product-name="${fn:escapeXml(product.name)}"
                                                    title="Delete" aria-label="Delete ${fn:escapeXml(product.name)}">
                                                <i class="bi bi-trash" aria-hidden="true"></i>
                                            </button>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
                <!-- Shown by script when the stock filter hides every row -->
                <div class="empty-state" id="filterEmptyState" hidden>
                    <i class="bi bi-funnel" aria-hidden="true"></i>
                    <p class="empty-state-title">No products in this stock level</p>
                    <p class="empty-state-text">Choose &ldquo;All products&rdquo; to see the full list.</p>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<!-- Delete Confirmation Modal -->
<div class="modal fade" id="deleteModal" tabindex="-1" aria-labelledby="deleteModalLabel" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content">
            <div class="modal-header border-0">
                <h2 class="modal-title fs-5" id="deleteModalLabel">
                    <i class="bi bi-exclamation-triangle text-danger me-2" aria-hidden="true"></i>Delete product?
                </h2>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cancel"></button>
            </div>
            <div class="modal-body">
                Are you sure you want to delete <strong id="deleteProductName"></strong>?
                This action cannot be undone. Products already used in invoices cannot be deleted.
            </div>
            <div class="modal-footer border-0">
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancel</button>
                <a href="#" id="deleteConfirmBtn" class="btn btn-danger">
                    <i class="bi bi-trash me-1" aria-hidden="true"></i>Delete
                </a>
            </div>
        </div>
    </div>
</div>

<script>
(function () {
    'use strict';
    var deleteBase = '${ctx}/products/delete/';

    // --- Delete confirmation (data attributes keep names with quotes safe) ---
    Array.prototype.forEach.call(document.querySelectorAll('.js-delete-product'), function (btn) {
        btn.addEventListener('click', function () {
            var id = btn.getAttribute('data-product-id');
            var name = btn.getAttribute('data-product-name');
            var url = deleteBase + encodeURIComponent(id);
            if (window.bootstrap && bootstrap.Modal) {
                document.getElementById('deleteProductName').textContent = name;
                document.getElementById('deleteConfirmBtn').href = url;
                bootstrap.Modal.getOrCreateInstance(document.getElementById('deleteModal')).show();
            } else if (window.confirm('Delete "' + name + '"? This action cannot be undone.')) {
                window.location.href = url;
            }
        });
    });

    // --- Client-side stock filter (?stock=low|ok pre-selects it) ---
    var filter = document.getElementById('stockFilter');
    var table = document.getElementById('productsTable');
    var countEl = document.getElementById('productCount');
    var emptyEl = document.getElementById('filterEmptyState');
    if (!filter || !table) return;

    var LOW_STOCK_LIMIT = 10;
    var rows = table.querySelectorAll('tbody tr');

    function applyFilter() {
        var mode = filter.value;
        var visible = 0;
        Array.prototype.forEach.call(rows, function (row) {
            var stock = parseInt(row.getAttribute('data-stock'), 10) || 0;
            var show = mode === 'all'
                    || (mode === 'low' && stock < LOW_STOCK_LIMIT)
                    || (mode === 'ok' && stock >= LOW_STOCK_LIMIT);
            row.hidden = !show;
            if (show) visible++;
        });
        table.parentNode.hidden = visible === 0;
        if (emptyEl) emptyEl.hidden = visible !== 0;
        if (countEl) countEl.textContent = 'Showing ' + visible + ' of ' + rows.length + ' products.';
    }

    var match = /[?&]stock=(low|ok)\b/.exec(window.location.search);
    if (match) filter.value = match[1];
    filter.addEventListener('change', applyFilter);
    applyFilter();
})();
</script>

<jsp:include page="common/footer.jsp"/>
