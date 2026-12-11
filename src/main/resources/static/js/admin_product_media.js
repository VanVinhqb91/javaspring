let productModalMediaList = [];
let productModalSelectedUrls = new Set();
let productTargetContainerId = 'productGalleryContainer';
let productMainInputId = 'thumbnailUrlInput';
let productTargetFolder = 'products';

// 1. Mở Popup Media Gallery ở chế độ chọn nhiều ảnh cho Sản phẩm
async function openMultiMediaGallery(containerId = 'productGalleryContainer', mainInputId = 'thumbnailUrlInput', folder = 'products') {
    productTargetContainerId = containerId;
    productMainInputId = mainInputId;
    productTargetFolder = folder;

    const modal = document.getElementById('mediaGalleryModal');
    if (!modal) {
        console.error('Không tìm thấy #mediaGalleryModal trên trang!');
        return;
    }

    modal.classList.remove('hidden');
    modal.classList.add('flex');

    productModalSelectedUrls.clear();
    updateModalSelectionUI();

    try {
        const apiUrl = folder ? `/api/media?folder=${encodeURIComponent(folder)}` : '/api/media';
        const res = await fetch(apiUrl);
        productModalMediaList = await res.json();
        renderModalGrid();
    } catch (err) {
        console.error('Lỗi tải danh sách ảnh sản phẩm:', err);
    }
}

// 2. Đóng Popup Media Gallery
function closeMediaModal() {
    const modal = document.getElementById('mediaGalleryModal');
    if (modal) {
        modal.classList.add('hidden');
        modal.classList.remove('flex');
    }
}

// 3. Hiển thị lưới ảnh trong Popup
function renderModalGrid() {
    const grid = document.getElementById('modalMediaGrid');
    if (!grid) return;

    const searchInput = document.getElementById('modalSearchInput');
    const keyword = searchInput ? searchInput.value.toLowerCase() : '';

    const filtered = productModalMediaList.filter(item =>
        (item.title || '').toLowerCase().includes(keyword)
    );

    grid.innerHTML = filtered.map(item => {
        const isSelected = productModalSelectedUrls.has(item.url);
        return `
            <div onclick="toggleModalImage('${item.url}')"
                 class="cursor-pointer bg-white border-2 overflow-hidden transition ${isSelected ? 'border-orange-600 ring-2 ring-orange-200' : 'border-slate-200 hover:border-slate-400'}">
                <div class="aspect-square bg-slate-100 relative flex items-center justify-center overflow-hidden">
                    <img src="${item.url}" alt="${item.title || ''}" class="object-cover w-full h-full" loading="lazy">
                    <input type="checkbox" ${isSelected ? 'checked' : ''}
                           class="absolute top-2 left-2 w-4 h-4 pointer-events-none accent-orange-600">
                </div>
                <div class="p-2">
                    <div class="text-xs font-medium text-slate-700 truncate" title="${item.title || ''}">${item.title || 'Không tiêu đề'}</div>
                    <div class="text-[11px] text-slate-400">${item.format || ''} &bull; ${item.width || 0}x${item.height || 0}</div>
                </div>
            </div>
        `;
    }).join('');
}

// 4. Tích chọn / Bỏ chọn nhiều ảnh
function toggleModalImage(url) {
    if (productModalSelectedUrls.has(url)) {
        productModalSelectedUrls.delete(url);
    } else {
        productModalSelectedUrls.add(url);
    }
    updateModalSelectionUI();
    renderModalGrid();
}

// 5. Cập nhật số lượng ảnh đang chọn trên nút xác nhận
function updateModalSelectionUI() {
    const count = productModalSelectedUrls.size;
    const countEl = document.getElementById('modalSelectedCount');
    const insertBtn = document.getElementById('btnInsertSelected');

    if (countEl) countEl.innerText = count;
    if (insertBtn) insertBtn.disabled = (count === 0);
}

// 6. Xác nhận chèn tất cả ảnh đã chọn vào lưới Product Media
function insertSelectedImagesToEditor() {
    if (productModalSelectedUrls.size === 0) return;

    const container = document.getElementById(productTargetContainerId);
    if (!container) return;

    const urls = Array.from(productModalSelectedUrls);
    urls.forEach(url => {
        // Bỏ qua nếu ảnh đã tồn tại trong lưới
        const exists = Array.from(container.querySelectorAll('input[name="galleryUrls"]'))
            .some(inp => inp.value === url);

        if (!exists) {
            const card = document.createElement('div');
            card.className = 'gallery-item-card relative aspect-square border border-slate-300 bg-white p-1.5 flex items-center justify-center group';
            card.innerHTML = `
                <input type="hidden" name="galleryUrls" value="${url}">
                <img src="${url}" alt="Product Media" class="max-w-full max-h-full object-contain">
                <button type="button" onclick="removeGalleryItem(this)"
                        class="absolute top-1 right-1 bg-red-600 hover:bg-red-700 text-white text-[10px] font-bold px-1.5 py-0.5 cursor-pointer">
                    ✕
                </button>
            `;
            container.appendChild(card);
        }
    });

    syncMainProductImage();
    closeMediaModal();
}

// 7. Xóa 1 ảnh khỏi lưới Product Media
function removeGalleryItem(btn) {
    const card = btn.closest('.gallery-item-card');
    if (card) card.remove();
    syncMainProductImage();
}

// 8. Tự động gán ảnh đầu tiên làm Ảnh chính (urlImage)
function syncMainProductImage() {
    const container = document.getElementById(productTargetContainerId);
    const mainInput = document.getElementById(productMainInputId);
    if (!container || !mainInput) return;

    container.querySelectorAll('.main-badge').forEach(b => b.remove());

    const cards = container.querySelectorAll('.gallery-item-card');
    if (cards.length > 0) {
        const firstInput = cards[0].querySelector('input[name="galleryUrls"]');
        if (firstInput) mainInput.value = firstInput.value;

        const badge = document.createElement('span');
        badge.className = 'main-badge absolute bottom-0 left-0 right-0 bg-slate-900/85 text-white text-[10px] font-bold text-center py-0.5 uppercase';
        badge.textContent = 'Ảnh chính';
        cards[0].appendChild(badge);
    } else {
        mainInput.value = '';
    }
}

// 9. Upload nhiều ảnh mới từ máy tính vào thẳng thư mục products
async function handleModalUpload(event) {
    const files = event.target.files;
    if (!files || files.length === 0) return;

    const formData = new FormData();
    for (let file of files) {
        formData.append('files', file);
    }
    formData.append('folder', productTargetFolder);

    try {
        const res = await fetch('/api/media/upload', {
            method: 'POST',
            body: formData
        });
        if (res.ok) {
            const listUrl = productTargetFolder
                ? `/api/media?folder=${encodeURIComponent(productTargetFolder)}`
                : '/api/media';
            const listRes = await fetch(listUrl);
            productModalMediaList = await listRes.json();
            renderModalGrid();
        } else {
            alert('Upload ảnh thất bại!');
        }
    } catch (err) {
        console.error('Lỗi upload:', err);
    } finally {
        event.target.value = '';
    }
}
