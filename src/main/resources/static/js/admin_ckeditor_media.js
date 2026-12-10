let activeEditor = '#editorDescription';
let activeMediaTarget = null; // Lưu thông tin ô input ảnh đại diện khi mở từ input file
let modalMediaList = [];
let modalSelectedUrls = new Set();

// Hàm dùng chung để khởi tạo CKEditor và gắn sự kiện mở Popup
function initCustomEditor(selector) {
    const element = document.querySelector(selector);
    if (!element) return;

    ClassicEditor
        .create(element, {
            licenseKey: 'GPL',
            image: {
                insert: {
                    type: 'block'
                },
                resizeUnit: '%',
                resizeOptions: [
                    { name: 'resizeImage:original', value: null, label: 'Original' },
                    { name: 'resizeImage:25', value: '25', label: '25%' },
                    { name: 'resizeImage:50', value: '50', label: '50%' },
                    { name: 'resizeImage:75', value: '75', label: '75%' }
                ],
                toolbar: [
                    'imageStyle:alignLeft', 
                    'imageStyle:alignCenter', 
                    'imageStyle:alignRight',  
                    'imageStyle:block',     
                    '|',
                    'resizeImage',
                    '|',
                    'toggleImageCaption',
                    'imageTextAlternative'
                ]
            }
        })
        .then(editor => {
            editor.editing.view.change(writer => {
                writer.setStyle('min-height', "250px", editor.editing.view.document.getRoot());
            });

            const toolbarEl = editor.ui.view.toolbar.element;

            // Bắt sự kiện khi bấm vào nút Insert Media hoặc Insert Image
            const mediaButtons = toolbarEl.querySelectorAll(
                'button[data-cke-tooltip-text="media" i], button[data-cke-tooltip-text*="phương tiện" i], .ck-file-dialog-button'
            );

            mediaButtons.forEach(btn => {
                btn.addEventListener('click', (e) => {
                    e.preventDefault();
                    e.stopPropagation();
                    activeMediaTarget = null; // Reset target input file vì đang mở từ CKEditor
                    activeEditor = editor;
                    openMediaModal();
                }, true);
            });
        })
        .catch(error => console.error('Lỗi khởi tạo CKEditor:', error));
}

// Khởi tạo cho cả 2 ô mô tả trong form
document.addEventListener('DOMContentLoaded', () => {
    initCustomEditor('#editorShort');      
    initCustomEditor('#editorDescription');
});

// --- HÀM MỞ MEDIA GALLERY TỪ INPUT FILE (ẢNH ĐẠI DIỆN / THUMBNAIL) ---
function openMediaGalleryForField(hiddenInputId, previewImgId, previewBoxId, fileNameTextId, defaultFolder = null) {
    activeMediaTarget = {
        inputId: hiddenInputId,
        imgId: previewImgId,
        boxId: previewBoxId,
        textId: fileNameTextId,
        folder: defaultFolder
    };
    openMediaModal(defaultFolder);
}

// --- HÀM XÓA ẢNH ĐÃ CHỌN Ở Ô INPUT FILE ---
function clearSelectedMedia(hiddenInputId, previewBoxId, fileNameTextId) {
    const hiddenInput = document.getElementById(hiddenInputId);
    const previewBox = document.getElementById(previewBoxId);
    const fileNameText = document.getElementById(fileNameTextId);

    if (hiddenInput) hiddenInput.value = '';
    if (previewBox) previewBox.classList.add('hidden');
    if (fileNameText) fileNameText.textContent = 'Chưa chọn tệp nào';
}

// --- CÁC HÀM XỬ LÝ POPUP MEDIA GALLERY ---
async function openMediaModal(folderName = null) {
    const modal = document.getElementById('mediaGalleryModal');
    modal.classList.remove('hidden');
    modal.classList.add('flex');
    
    modalSelectedUrls.clear();
    updateModalSelectionUI();

    try {
        // Nếu có truyền folderName -> gọi API lọc theo đúng thư mục Category
        const apiUrl = folderName 
            ? `/api/media?folder=${encodeURIComponent(folderName)}` 
            : '/api/media';
            
        const res = await fetch(apiUrl);
        modalMediaList = await res.json();
        renderModalGrid();
    } catch (err) {
        console.error('Lỗi tải danh sách ảnh:', err);
    }
}

function closeMediaModal() {
    const modal = document.getElementById('mediaGalleryModal');
    modal.classList.add('hidden');
    modal.classList.remove('flex');
    activeMediaTarget = null; // Luôn reset target khi đóng modal
}

function renderModalGrid() {
    const grid = document.getElementById('modalMediaGrid');
    const keyword = document.getElementById('modalSearchInput').value.toLowerCase();

    const filtered = modalMediaList.filter(item => 
        item.title.toLowerCase().includes(keyword)
    );

    grid.innerHTML = filtered.map(item => {
        const isSelected = modalSelectedUrls.has(item.url);
        return `
            <div onclick="toggleModalImage('${item.url}')" 
                 class="cursor-pointer bg-white border-2 overflow-hidden transition ${isSelected ? 'border-orange-600 ring-2 ring-orange-200' : 'border-slate-200 hover:border-slate-400'}">
                <div class="aspect-square bg-slate-100 relative flex items-center justify-center overflow-hidden">
                    <img src="${item.url}" alt="${item.title}" class="object-cover w-full h-full" loading="lazy">
                    <input type="checkbox" ${isSelected ? 'checked' : ''} 
                           class="absolute top-2 left-2 w-4 h-4 pointer-events-none accent-orange-600">
                </div>
                <div class="p-2">
                    <div class="text-xs font-medium text-slate-700 truncate" title="${item.title}">${item.title}</div>
                    <div class="text-[11px] text-slate-400">${item.format} &bull; ${item.width}x${item.height}</div>
                </div>
            </div>
        `;
    }).join('');
}

function toggleModalImage(url) {
    if (modalSelectedUrls.has(url)) {
        modalSelectedUrls.delete(url);
    } else {
        // Nếu đang mở từ ô Input Ảnh đại diện -> chỉ cho phép chọn 1 ảnh duy nhất
        if (activeMediaTarget) {
            modalSelectedUrls.clear();
        }
        modalSelectedUrls.add(url);
    }
    updateModalSelectionUI();
    renderModalGrid();
}

function updateModalSelectionUI() {
    const count = modalSelectedUrls.size;
    document.getElementById('modalSelectedCount').innerText = count;
    document.getElementById('btnInsertSelected').disabled = (count === 0);
}

// Xác nhận chèn ảnh: Tự động phân luồng vào Input File hoặc CKEditor
function insertSelectedImagesToEditor() {
    if (modalSelectedUrls.size === 0) return;

    const urls = Array.from(modalSelectedUrls);

    // TRƯỜNG HỢP 1: MỞ TỪ Ô INPUT FILE (ẢNH ĐẠI DIỆN / THUMBNAIL)
    if (activeMediaTarget) {
        const selectedUrl = urls[0];
        const hiddenInput = document.getElementById(activeMediaTarget.inputId);
        const previewImg = document.getElementById(activeMediaTarget.imgId);
        const previewBox = document.getElementById(activeMediaTarget.boxId);
        const fileNameText = document.getElementById(activeMediaTarget.textId);

        if (hiddenInput) hiddenInput.value = selectedUrl;
        if (previewImg) previewImg.src = selectedUrl;
        if (previewBox) previewBox.classList.remove('hidden');
        if (fileNameText) fileNameText.textContent = selectedUrl.split('/').pop();

        closeMediaModal();
        return;
    }

    // TRƯỜNG HỢP 2: MỞ TỪ CKEDITOR 5
    let editor = activeEditor;
    if (!editor) {
        const ckEl = document.querySelector('.ck-editor');
        if (ckEl && ckEl.ckeditorInstance) {
            editor = ckEl.ckeditorInstance;
        }
    }

    if (!editor) {
        alert('Không tìm thấy khung soạn thảo CKEditor!');
        return;
    }

    try {
        if (editor.commands.get('insertImage')) {
            editor.execute('insertImage', { source: urls });
        } else if (editor.commands.get('imageInsert')) {
            editor.execute('imageInsert', { source: urls });
        } else {
            const htmlImages = urls.map(url => `<figure class="image"><img src="${url}" alt="product image"></figure>`).join('');
            const viewFragment = editor.data.processor.toView(htmlImages);
            const modelFragment = editor.data.toModel(viewFragment);
            editor.model.insertContent(modelFragment, editor.model.document.selection);
        }

        editor.editing.view.focus();
    } catch (error) {
        console.error('Lỗi khi chèn ảnh vào CKEditor:', error);
    }

    closeMediaModal();
}

// Upload ảnh mới trực tiếp từ trong Popup lên /api/media/upload
async function handleModalUpload(event) {
    const files = event.target.files;
    if (!files || files.length === 0) return;

    const formData = new FormData();
    for (let file of files) {
        formData.append('files', file);
    }
    formData.append('folder', 'media_gallery');

    try {
        const res = await fetch('/api/media/upload', {
            method: 'POST',
            body: formData
        });
        if (res.ok) {
            const listRes = await fetch('/api/media');
            modalMediaList = await listRes.json();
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
