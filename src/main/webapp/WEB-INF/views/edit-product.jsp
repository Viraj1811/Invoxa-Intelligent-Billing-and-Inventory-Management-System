<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<jsp:include page="common/header.jsp"><jsp:param name="pageTitle" value="Edit Product"/></jsp:include>
<jsp:include page="common/sidebar.jsp"/>
<link href="${ctx}/css/products.css" rel="stylesheet">

<div class="container-fluid py-4 page-container">
    <div class="row justify-content-center">
        <div class="col-xl-8 col-lg-10">
            <nav aria-label="Breadcrumb" class="mb-2">
                <ol class="breadcrumb small mb-0">
                    <li class="breadcrumb-item"><a href="${ctx}/products">Products</a></li>
                    <li class="breadcrumb-item active" aria-current="page">Edit Product</li>
                </ol>
            </nav>
            <div class="page-header">
                <div>
                    <h1 class="page-title mb-1">Edit Product</h1>
                    <p class="text-muted mb-0">Update the details for <strong><c:out value="${product.name}"/></strong>.</p>
                </div>
            </div>

            <c:if test="${not empty error}">
                <div class="alert alert-danger alert-dismissible fade show" role="alert">
                    <i class="bi bi-exclamation-triangle me-2" aria-hidden="true"></i>
                    <strong>Changes were not saved.</strong> <c:out value="${error}"/>
                    <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close message"></button>
                </div>
            </c:if>

            <div class="card dashboard-card">
                <div class="card-body p-3 p-md-4">
                    <form action="${ctx}/products/edit/${product.id}" method="post" id="editProductForm" data-product-form novalidate>
                        <jsp:include page="common/product-form-fields.jsp"/>
                        <hr class="my-4">
                        <div class="form-actions">
                            <a href="${ctx}/products" class="btn btn-outline-secondary">
                                <i class="bi bi-x-circle me-1" aria-hidden="true"></i>Cancel
                            </a>
                            <button type="submit" class="btn btn-primary">
                                <i class="bi bi-check-circle me-1" aria-hidden="true"></i>Update Product
                            </button>
                        </div>
                    </form>
                </div>
            </div>
        </div>
    </div>
</div>

<script src="${ctx}/js/product-form.js" defer></script>
<jsp:include page="common/footer.jsp"/>
