<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%--
    Shared product form fields used by add-product.jsp and edit-product.jsp.
    Field names match ProductController's request parameters exactly:
      name, description, price, gstPercentage, stockQuantity
    Limits mirror schema.sql (name VARCHAR(150), price DECIMAL(10,2),
    gst_percentage DECIMAL(5,2), stock_quantity INT) and the rules in
    ProductService.validateProduct(). Inline messages are shown by js/product-form.js.
--%>
<div class="alert alert-danger form-error-summary" role="alert" hidden></div>

<p class="small text-muted mb-3">Fields marked <span class="text-danger" aria-hidden="true">*</span><span class="visually-hidden">with an asterisk</span> are required.</p>

<div class="mb-3">
    <label for="name" class="form-label fw-semibold">
        Product Name <span class="text-danger" aria-hidden="true">*</span>
    </label>
    <input type="text" class="form-control" id="name" name="name"
           value="${fn:escapeXml(product.name)}" placeholder="e.g. Wireless Mouse"
           required maxlength="150" pattern=".*\S.*" autocomplete="off"
           aria-describedby="nameHelp"
           data-msg-required="Product name is required."
           data-msg-pattern="Product name cannot be only spaces."
           data-msg-maxlength="Product name must be 150 characters or fewer.">
    <div id="nameHelp" class="form-text">Up to 150 characters.</div>
</div>

<div class="mb-3">
    <label for="description" class="form-label fw-semibold">
        Description <span class="text-muted fw-normal small">(optional)</span>
    </label>
    <textarea class="form-control" id="description" name="description" rows="3"
              placeholder="Short description, brand, size or model"
              maxlength="1000" aria-describedby="descriptionHelp"
              data-msg-maxlength="Description must be 1000 characters or fewer.">${fn:escapeXml(product.description)}</textarea>
    <div id="descriptionHelp" class="form-text">Shown in the product list to help identify the item.</div>
</div>

<div class="row g-3 mb-3">
    <div class="col-sm-6 col-md-4">
        <label for="price" class="form-label fw-semibold">
            Price <span class="text-danger" aria-hidden="true">*</span>
        </label>
        <div class="input-group has-validation">
            <span class="input-group-text" aria-hidden="true">&#8377;</span>
            <input type="number" class="form-control" id="price" name="price"
                   value="${product.price}" step="0.01" min="0.01" max="99999999.99"
                   inputmode="decimal" placeholder="0.00" required
                   aria-describedby="priceHelp"
                   data-msg-required="Price is required."
                   data-msg-type="Enter the price as a number, e.g. 499.00."
                   data-msg-min="Price must be greater than zero."
                   data-msg-max="Price is too large (maximum &#8377;99,999,999.99)."
                   data-msg-step="Price can have at most 2 decimal places.">
        </div>
        <div id="priceHelp" class="form-text">Selling price per unit, before GST.</div>
    </div>

    <div class="col-sm-6 col-md-4">
        <label for="gstPercentage" class="form-label fw-semibold">
            GST Rate <span class="text-danger" aria-hidden="true">*</span>
        </label>
        <div class="input-group has-validation">
            <input type="number" class="form-control" id="gstPercentage" name="gstPercentage"
                   value="${empty product.gstPercentage ? '18' : product.gstPercentage}"
                   step="0.01" min="0" max="100" inputmode="decimal" required list="gstRates"
                   aria-describedby="gstHelp"
                   data-msg-required="GST rate is required (use 0 for exempt items)."
                   data-msg-type="Enter the GST rate as a number, e.g. 18."
                   data-msg-min="GST rate cannot be negative."
                   data-msg-max="GST rate cannot be more than 100%."
                   data-msg-step="GST rate can have at most 2 decimal places.">
            <span class="input-group-text" aria-hidden="true">%</span>
        </div>
        <datalist id="gstRates">
            <option value="0"></option>
            <option value="5"></option>
            <option value="12"></option>
            <option value="18"></option>
            <option value="28"></option>
        </datalist>
        <div id="gstHelp" class="form-text">Common slabs: 0, 5, 12, 18, 28.</div>
    </div>

    <div class="col-sm-6 col-md-4">
        <label for="stockQuantity" class="form-label fw-semibold">
            Stock Quantity <span class="text-danger" aria-hidden="true">*</span>
        </label>
        <input type="number" class="form-control" id="stockQuantity" name="stockQuantity"
               value="${product.stockQuantity}" step="1" min="0" max="2147483647"
               inputmode="numeric" required aria-describedby="stockHelp"
               data-msg-required="Stock quantity is required (use 0 if none in stock)."
               data-msg-type="Enter the stock as a whole number."
               data-msg-min="Stock quantity cannot be negative."
               data-msg-max="Stock quantity is too large."
               data-msg-step="Stock must be a whole number (no decimals).">
        <div id="stockHelp" class="form-text">Units currently available. Fewer than 10 is flagged as low stock.</div>
    </div>
</div>
