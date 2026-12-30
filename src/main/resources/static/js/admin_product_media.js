// media-gallery.js: popup thư viện ảnh dùng chung (CKEditor, ảnh đại diện, lưới ảnh sản phẩm)

const media = {
    mode: 'editor',          // 'editor' | 'field' | 'product'
    target: null,            // editor, hoặc thông tin ô nhận ảnh
    folder: null,
    list: [],
    selected: new Set()
};
// Dùng khi xóa ảnh trong lưới mà chưa mở popup lần nào
let productTarget = { containerId: 'productGalleryContainer', mainInputId: 'thumbnailUrlInput' };

/* ---------- CKEditor ---------- */
function initCustomEditor(selector) {
    const element = document.querySelector(selector);
    if (!element) return;

    ClassicEditor
        .create(element, {
            licenseKey: 'GPL',
            image: {
                insert: { type: 'block' },
                resizeUnit: '%',
                resizeOptions: [
                    { name: 'resizeImage:original', value: null, label: 'Original' },
                    { name: 'resizeImage:25', value: '25', label: '25%' },
                    { name: 'resizeImage:50', value: '50', label: '50%' },
                    { name: 'resizeImage:75', value: '75', label: '75%' }
                ],
                toolbar: [
                    'imageStyle:alignLeft', 'imageStyle:alignCenter', 'imageStyle:alignRight', 'imageStyle:block',
                    '|', 'resizeImage', '|', 'toggleImageCaption', 'imageTextAlternative'
                ]
            }
        })
        .then(editor => {
            editor.editing.view.change(writer => {
                writer.setStyle('min-height', '250px', editor.editing.view.document.getRoot());
            });

            editor.ui.view.toolbar.element.querySelectorAll(
                'button[data-cke-tooltip-text="media" i], button[data-cke-tooltip-text*="phương tiện" i], .ck-file-dialog-button'
            ).forEach(btn => {
                btn.addEventListener('click', e => {
                    e.preventDefault();
                    e.stopPropagation();
                    showMediaModal('editor', editor, null);
                }, true);
            });
        })
        .catch(error => console.error('Lỗi khởi tạo CKEditor:', error));
}

document.addEventListener('DOMContentLoaded', () => {
    initCustomEditor('#editorShort');
    initCustomEditor('#editorDescription');
});

/* ---------- Các cách mở popup ---------- */
function openMediaGalleryForField(inputId, imgId, boxId, textId, folder = null) {
    showMediaModal('field', { inputId, imgId, boxId, textId }, folder);
}

function openMultiMediaGallery(containerId = 'productGalleryContainer', mainInputId = 'thumbnailUrlInput', folder = 'products') {
    productTarget = { containerId, mainInputId };
    showMediaModal('product', productTarget, folder);
}

async function showMediaModal(mode, target, folder) {
    const modal = document.getElementById('mediaGalleryModal');
    if (!modal) return console.error('Không tìm thấy #mediaGalleryModal trên trang!');

    Object.assign(media, { mode, target, folder, list: [] });
    media.selected.clear();
    modal.classList.remove('hidden');
    modal.classList.add('flex');
    updateModalSelectionUI();
    renderModalGrid();
    await loadMediaList();
}

function closeMediaModal() {
    const modal = document.getElementById('mediaGalleryModal');
    if (!modal) return;
    modal.classList.add('hidden');
    modal.classList.remove('flex');
}

/* ---------- Danh sách ảnh ---------- */
async function loadMediaList() {
    const folder = media.folder;
    const url = folder ? `/api/media?folder=${encodeURIComponent(folder)}` : '/api/media';
    try {
        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const list = await res.json();
        if (folder !== media.folder) return; // popup đã chuyển sang thư mục khác
        media.list = list;
        renderModalGrid();
    } catch (err) {
        console.error('Lỗi tải danh sách ảnh:', err);
    }
}

function el(tag, className, text) {
    const node = document.createElement(tag);
    node.className = className;
    if (text !== undefined) node.textContent = text;
    return node;
}

function renderModalGrid() {
    const grid = document.getElementById('modalMediaGrid');
    if (!grid) return;
    const keyword = (document.getElementById('modalSearchInput')?.value || '').toLowerCase();

    grid.replaceChildren(...media.list
        .filter(item => (item.title || '').toLowerCase().includes(keyword))
        .map(item => {
            const selected = media.selected.has(item.url);
            const card = el('div', 'cursor-pointer bg-white border-2 overflow-hidden transition ' +
                (selected ? 'border-orange-600 ring-2 ring-orange-200' : 'border-slate-200 hover:border-slate-400'));
            card.addEventListener('click', () => toggleModalImage(item.url));

            const frame = el('div', 'aspect-square bg-slate-100 relative flex items-center justify-center overflow-hidden');
            const img = el('img', 'object-cover w-full h-full');
            img.loading = 'lazy';
            img.src = item.url;
            img.alt = item.title || '';
            const check = el('input', 'absolute top-2 left-2 w-4 h-4 pointer-events-none accent-orange-600');
            check.type = 'checkbox';
            check.checked = selected;
            frame.append(img, check);

            const info = el('div', 'p-2');
            const title = el('div', 'text-xs font-medium text-slate-700 truncate', item.title || 'Không tiêu đề');
            title.title = item.title || '';
            info.append(title, el('div', 'text-[11px] text-slate-400',
                `${item.format || ''} • ${item.width || 0}x${item.height || 0}`));

            card.append(frame, info);
            return card;
        }));
}

function toggleModalImage(url) {
    if (media.selected.has(url)) {
        media.selected.delete(url);
    } else {
        if (media.mode === 'field') media.selected.clear(); // ảnh đại diện chỉ chọn 1
        media.selected.add(url);
    }
    updateModalSelectionUI();
    renderModalGrid();
}

function updateModalSelectionUI() {
    const count = media.selected.size;
    const countEl = document.getElementById('modalSelectedCount');
    const button = document.getElementById('btnInsertSelected');
    if (countEl) countEl.innerText = count;
    if (button) button.disabled = count === 0;
}

/* ---------- Chèn ảnh đã chọn ---------- */
function insertSelectedImagesToEditor() {
    const urls = Array.from(media.selected);
    if (urls.length === 0) return;

    if (media.mode === 'field') insertIntoField(urls[0]);
    else if (media.mode === 'product') insertIntoProductGrid(urls);
    else insertIntoEditor(media.target, urls);

    closeMediaModal();
}

function insertIntoField(url) {
    const { inputId, imgId, boxId, textId } = media.target;
    const input = document.getElementById(inputId);
    const img = document.getElementById(imgId);
    const box = document.getElementById(boxId);
    const text = document.getElementById(textId);
    if (input) input.value = url;
    if (img) img.src = url;
    if (box) box.classList.remove('hidden');
    if (text) text.textContent = url.split('/').pop();
}

function insertIntoEditor(editor, urls) {
    try {
        editor.execute('insertImage', { source: urls });
        editor.editing.view.focus();
    } catch (error) {
        console.error('Lỗi khi chèn ảnh vào CKEditor:', error);
    }
}

function clearSelectedMedia(inputId, boxId, textId) {
    const input = document.getElementById(inputId);
    const box = document.getElementById(boxId);
    const text = document.getElementById(textId);
    if (input) input.value = '';
    if (box) box.classList.add('hidden');
    if (text) text.textContent = 'Chưa chọn tệp nào';
}

/* ---------- Lưới ảnh sản phẩm ---------- */
function insertIntoProductGrid(urls) {
    const container = document.getElementById(productTarget.containerId);
    if (!container) return;

    const existing = new Set(Array.from(container.querySelectorAll('input[name="galleryUrls"]'), i => i.value));
    urls.filter(url => !existing.has(url)).forEach(url => {
        const card = el('div', 'gallery-item-card relative aspect-square border border-slate-300 bg-white p-1.5 flex items-center justify-center group');

        const input = document.createElement('input');
        input.type = 'hidden';
        input.name = 'galleryUrls';
        input.value = url;

        const img = el('img', 'max-w-full max-h-full object-contain');
        img.src = url;
        img.alt = 'Product Media';

        const remove = el('button', 'absolute top-1 right-1 bg-red-600 hover:bg-red-700 text-white text-[10px] font-bold px-1.5 py-0.5 cursor-pointer', '✕');
        remove.type = 'button';
        remove.addEventListener('click', () => removeGalleryItem(remove));

        card.append(input, img, remove);
        container.appendChild(card);
    });

    syncMainProductImage();
}

function removeGalleryItem(btn) {
    btn.closest('.gallery-item-card')?.remove();
    syncMainProductImage();
}

function syncMainProductImage() {
    const container = document.getElementById(productTarget.containerId);
    const mainInput = document.getElementById(productTarget.mainInputId);
    if (!container || !mainInput) return;

    container.querySelectorAll('.main-badge').forEach(b => b.remove());
    const first = container.querySelector('.gallery-item-card');
    mainInput.value = first?.querySelector('input[name="galleryUrls"]')?.value || '';
    first?.appendChild(el('span', 'main-badge absolute bottom-0 left-0 right-0 bg-slate-900/85 text-white text-[10px] font-bold text-center py-0.5 uppercase', 'Ảnh chính'));
}

/* ---------- Upload ---------- */
async function handleModalUpload(event) {
    const files = event.target.files;
    if (!files || files.length === 0) return;

    const formData = new FormData();
    for (const file of files) formData.append('files', file);
    formData.append('folder', media.folder || 'media_gallery');

    try {
        const res = await fetch('/api/media/upload', { method: 'POST', body: formData });
        if (!res.ok) return alert('Upload ảnh thất bại!');
        await loadMediaList();
    } catch (err) {
        console.error('Lỗi upload:', err);
    } finally {
        event.target.value = '';
    }
}
