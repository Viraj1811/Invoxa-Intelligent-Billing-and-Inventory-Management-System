/**
 * Invoxa - Product form validation (Add / Edit Product)
 *
 * Applies to any <form data-product-form>. Uses the browser's built-in
 * constraint validation (required, min, max, step, maxlength, pattern) but
 * shows inline messages under each field instead of pop-up alerts.
 * Messages come from data attributes on each field:
 *   data-msg-required, data-msg-min, data-msg-max, data-msg-step,
 *   data-msg-pattern, data-msg-type, data-msg-maxlength
 * Rules mirror ProductService.validateProduct() and schema.sql.
 */
(function () {
    'use strict';

    function messageFor(field) {
        var v = field.validity;
        var d = field.dataset;
        if (v.valueMissing) return d.msgRequired || 'This field is required.';
        if (v.badInput || v.typeMismatch) return d.msgType || 'Please enter a valid value.';
        if (v.rangeUnderflow) return d.msgMin || ('Value must be at least ' + field.min + '.');
        if (v.rangeOverflow) return d.msgMax || ('Value must be at most ' + field.max + '.');
        if (v.stepMismatch) return d.msgStep || 'Please enter a valid amount.';
        if (v.tooLong) return d.msgMaxlength || ('Please use at most ' + field.maxLength + ' characters.');
        if (v.patternMismatch) return d.msgPattern || d.msgRequired || 'Please enter a valid value.';
        return field.validationMessage || 'Please check this field.';
    }

    function feedbackFor(field) {
        var id = field.id + 'Error';
        var el = document.getElementById(id);
        if (!el) {
            el = document.createElement('div');
            el.id = id;
            el.className = 'invalid-feedback';
            var anchor = field.closest('.input-group') || field;
            anchor.parentNode.insertBefore(el, anchor.nextSibling);
        }
        return el;
    }

    function addDescribedBy(field, id) {
        var ids = (field.getAttribute('aria-describedby') || '').split(/\s+/).filter(Boolean);
        if (ids.indexOf(id) === -1) ids.push(id);
        field.setAttribute('aria-describedby', ids.join(' '));
    }

    function validateField(field) {
        // Trim text so a name made only of spaces counts as empty.
        if ((field.type === 'text' || field.tagName === 'TEXTAREA') && field.value !== field.value.trim()) {
            field.value = field.value.trim();
        }
        var feedback = feedbackFor(field);
        if (field.checkValidity()) {
            field.classList.remove('is-invalid');
            field.removeAttribute('aria-invalid');
            feedback.textContent = '';
            return true;
        }
        field.classList.add('is-invalid');
        field.setAttribute('aria-invalid', 'true');
        feedback.textContent = messageFor(field);
        addDescribedBy(field, feedback.id);
        return false;
    }

    function init(form) {
        form.setAttribute('novalidate', '');
        var fields = Array.prototype.filter.call(
            form.querySelectorAll('input:not([type=hidden]), select, textarea'),
            function (f) { return f.id && !f.disabled; });
        var summary = form.querySelector('.form-error-summary');

        fields.forEach(function (field) {
            // Validate when the user leaves a field, then live while they fix it.
            field.addEventListener('blur', function () {
                if (field.value !== '' || field.classList.contains('is-invalid')) validateField(field);
            });
            field.addEventListener('input', function () {
                if (field.classList.contains('is-invalid')) validateField(field);
            });
        });

        form.addEventListener('submit', function (e) {
            var invalid = fields.filter(function (f) { return !validateField(f); });
            if (invalid.length) {
                e.preventDefault();
                if (summary) {
                    summary.textContent = invalid.length === 1
                        ? 'Please correct the highlighted field below.'
                        : 'Please correct the ' + invalid.length + ' highlighted fields below.';
                    summary.hidden = false;
                }
                invalid[0].focus();
                return;
            }
            if (summary) summary.hidden = true;
            // Prevent double submission.
            var btn = form.querySelector('[type=submit]');
            if (btn) {
                btn.disabled = true;
                btn.setAttribute('aria-busy', 'true');
            }
        });
    }

    // Re-enable the submit button if the user returns with the Back button.
    window.addEventListener('pageshow', function () {
        Array.prototype.forEach.call(
            document.querySelectorAll('form[data-product-form] [type=submit][aria-busy]'),
            function (btn) { btn.disabled = false; btn.removeAttribute('aria-busy'); });
    });

    function start() {
        Array.prototype.forEach.call(document.querySelectorAll('form[data-product-form]'), init);
    }
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', start);
    } else {
        start();
    }
})();
