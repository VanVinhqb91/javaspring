document.addEventListener("DOMContentLoaded", function() {
    const categorySelect = document.getElementById("categorySelect");
    const specsContainer = document.getElementById("dynamic-specs-container");

    categorySelect.addEventListener("change", function() {
        const selectedIds = Array.from(this.selectedOptions).map(opt => opt.value);

        if (selectedIds.length === 0) {
            specsContainer.innerHTML = '<div class="col-12 text-muted font-italic">Vui lòng chọn danh mục để nhập thông số.</div>';
            return;
        }

        const existingData = {};
        specsContainer.querySelectorAll('.spec-item').forEach(item => {
            const attrId = item.querySelector('.spec-attr-id')?.value;
            const rowId = item.querySelector('.spec-row-id')?.value || "";
            const val = item.querySelector('.spec-val')?.value || "";
            if (attrId) {
                existingData[attrId] = { rowId: rowId, val: val };
            }
        });

        specsContainer.innerHTML = '<div class="col-12 text-info">Đang tải bộ thông số...</div>';

        fetch(`/api/admin/categories/attributes?ids=${selectedIds.join(',')}`)
            .then(response => response.json())
            .then(attributes => {
                specsContainer.innerHTML = "";

                if (attributes.length === 0) {
                    specsContainer.innerHTML = '<div class="col-12 text-muted font-italic">Danh mục này chưa cấu hình thông số nổi bật.</div>';
                    return;
                }

                attributes.forEach((attr, index) => {
                    const saved = existingData[attr.id] || { rowId: "", val: "" };
                    const rowIdInput = saved.rowId 
                        ? `<input type="hidden" class="spec-row-id" name="attributeValues[${index}].id" value="${saved.rowId}" />` 
                        : '';

                    const fieldHtml = `
                        <div class="form-group col-md-6 spec-item">
                            <label>${attr.attrName}</label>
                            ${rowIdInput}
                            <input type="hidden" class="spec-attr-id" name="attributeValues[${index}].attribute.id" value="${attr.id}" />
                            <input type="text" 
                                   class="form-control spec-val"
                                   name="attributeValues[${index}].attrValue" 
                                   value="${saved.val}"
                                   placeholder="Nhập ${attr.attrName.toLowerCase()}..." />
                        </div>
                    `;
                    specsContainer.insertAdjacentHTML("beforeend", fieldHtml);
                });
            })
            .catch(error => {
                console.error("Lỗi tải thuộc tính:", error);
                specsContainer.innerHTML = '<div class="col-12 text-danger">Có lỗi xảy ra khi tải thông số.</div>';
            }
        );
    });
});