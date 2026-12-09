# Product Management UI – Phase 1

Frontend for the Product module: product list, Add Product and Edit Product.
The backend (`ProductController`, `ProductService`, `ProductDAO`) is unchanged.

## Files

| File | Purpose |
| ---- | ------- |
| `WEB-INF/views/products.jsp` | Product list: search, stock filter, table, delete confirmation |
| `WEB-INF/views/add-product.jsp` | Add Product page |
| `WEB-INF/views/edit-product.jsp` | Edit Product page |
| `WEB-INF/views/common/product-form-fields.jsp` | Form fields shared by Add and Edit |
| `css/products.css` | Styles for the three product pages |
| `js/product-form.js` | Inline validation for `<form data-product-form>` |

The product pages still use the shared `header.jsp`, `sidebar.jsp` and `footer.jsp`, which are not
modified. `products.css` and `product-form.js` are loaded only by the product pages, so the other
screens are unaffected.

## Product list (`/products`)

- **Search** by name (server-side, `?search=`). While a search is active, the page shows
  "Showing results for …" with a **Clear search** link.
- **Stock level filter** (client-side): All, Low (under 10), In stock (10 or more).
  `?stock=low` or `?stock=ok` selects the filter when the page loads. A screen-reader live region
  announces "Showing X of Y products".
- **Readability:** sticky header, zebra rows, right-aligned price and GST columns, and the description
  shown under the product name (cut off with "…"; the full text is in the tooltip). The Added column
  is hidden on small screens.
- **Stock badges** show text as well as colour: Out of stock (0), Low (1–9), Limited (10–24),
  In stock (25+).
- **Empty states:** no products yet, no search results, and nothing in the selected stock level.
- **Delete** opens a confirmation dialog. Product names are passed in `data-` attributes, which fixes
  the old JavaScript error when a name contains an apostrophe (for example `Men's Shirt`). If
  Bootstrap fails to load, the page falls back to `confirm()`.
- **Escaping:** product names, descriptions, the search term and flash messages are escaped with
  `<c:out>` / `fn:escapeXml`, so text containing HTML is shown as plain text, not run as markup.

## Add / Edit Product form

Field names match `ProductController` exactly: `name`, `description`, `price`,
`gstPercentage`, `stockQuantity`.

| Field | Rule | Message |
| ----- | ---- | ------- |
| Product Name | required, not only spaces, ≤ 150 chars (`VARCHAR(150)`) | "Product name is required." |
| Description | optional, ≤ 1000 chars | "Description must be 1000 characters or fewer." |
| Price (₹) | required, > 0, ≤ 99,999,999.99, at most 2 decimals (`DECIMAL(10,2)`) | "Price must be greater than zero." |
| GST Rate (%) | required, 0–100, at most 2 decimals; suggests 0/5/12/18/28 | "GST rate cannot be negative." / "…more than 100%." |
| Stock Quantity | required, whole number ≥ 0 | "Stock quantity cannot be negative." / "Stock must be a whole number (no decimals)." |

Behaviour:
- Messages appear under each field (no pop-up `alert()`), after the user leaves a field or submits.
- On submit, a summary at the top gives the number of fields to fix, and focus moves to the first
  invalid field.
- Fields get `aria-invalid` and `aria-describedby` pointing to their help text and error message.
- The submit button is disabled after a valid submit, so the product can't be saved twice.
- Server-side errors from `ProductService` (`${error}`) appear in a red alert above the form.
- Add and Edit pages have breadcrumbs (Products › Add Product).

## Out of scope (other members)

- Dashboard, sidebar, header/footer, billing and the global `style.css` / `app.js` belong to the
  frontend-dashboard work (Member 3).
- Authentication pages belong to Member 1.
