// Config tailwin background
tailwind.config = {
    theme: {
        extend: {
            fontFamily: {
                //sans: ['Inter', 'sans-serif'],
                mono: ['Roboto Mono', 'monospace']
                //sans: ['"CPN", "Be Vietnam Pro"', 'sans-serif'],
            },
            colors: {
                brand: {
                    dark: '#0f172a',
                    darker: '#090d16',
                    red: '#d91e2a',
                    redhover: '#b8141f',
                    gold: '#f59e0b',
                    gray: '#f4f6f9'
                }
            },
            maxWidth: {
                '7xl': '76rem',
            }
        }
    }
}

document.addEventListener("DOMContentLoaded", function () {
    const sortSelect = document.getElementById("sortSelect");
    if (sortSelect) {
        sortSelect.addEventListener("change", function () {
            const url = new URL(window.location.href);
            url.searchParams.set('sort', this.value);
            url.searchParams.set('page', '0');
            window.location.href = url.toString();
        });
    }
});

// 1. Hàm tự động định dạng số thành chuẩn VNĐ (VD: 1500000 -> 1.500.000)
function formatVndInput(input) {
    // Xóa bỏ tất cả ký tự không phải là số
    let rawValue = input.value.replace(/\D/g, '');
    if (!rawValue) {
        input.value = '';
        return;
    }
    // Định dạng dấu chấm phân cách hàng nghìn theo chuẩn Việt Nam
    input.value = Number(rawValue).toLocaleString('vi-VN');
}

// 2. Hàm xử lý bước nhảy 500.000 khi bấm phím Mũi tên Lên / Xuống & Enter
function handlePriceStep(event, input, step) {
    if (event.key === 'ArrowUp' || event.key === 'ArrowDown') {
        event.preventDefault(); // Ngăn con trỏ chuột chạy về đầu/cuối dòng

        let currentVal = parseInt(input.value.replace(/\D/g, ''), 10) || 0;
        if (event.key === 'ArrowUp') {
            currentVal += step;
        } else {
            currentVal = Math.max(0, currentVal - step); // Không cho nhỏ hơn 0
        }

        input.value = currentVal > 0 ? currentVal.toLocaleString('vi-VN') : '';
    } else if (event.key === 'Enter') {
        event.preventDefault();
        applyFilters();
    }
}

// Hàm xử lý khi click nút ▲ / ▼ để tăng hoặc giảm 500.000đ
function adjustPrice(inputId, delta) {
    const input = document.getElementById(inputId);
    if (!input) return;

    // Lấy giá trị số hiện tại (bỏ dấu chấm), nếu trống thì tính là 0
    let currentVal = parseInt(input.value.replace(/\D/g, ''), 10) || 0;

    // Cộng hoặc trừ bước nhảy (không cho nhỏ hơn 0)
    let newVal = Math.max(0, currentVal + delta);

    // Định dạng lại theo tiền VNĐ (nếu về 0 thì trả về ô trống)
    input.value = newVal > 0 ? newVal.toLocaleString('vi-VN') : '';
}

// 3. Cập nhật hàm applyFilters() để lọc bỏ dấu chấm trước khi gửi số nguyên lên Server
function applyFilters() {
    const url = new URL(window.location.href);

    // Gom danh mục
    url.searchParams.delete('categoryIds');
    document.querySelectorAll('input[name="categoryIds"]:checked').forEach(cb => {
        url.searchParams.append('categoryIds', cb.value);
    });

    // Gom thương hiệu
    url.searchParams.delete('brandIds');
    document.querySelectorAll('input[name="brandIds"]:checked').forEach(cb => {
        url.searchParams.append('brandIds', cb.value);
    });

    // Gom khoảng giá (Xóa sạch dấu chấm để lấy số nguyên thuần gửi về Spring Boot)
    const rawMin = document.getElementById('minPriceInput')?.value.replace(/\D/g, '');
    const rawMax = document.getElementById('maxPriceInput')?.value.replace(/\D/g, '');

    if (rawMin && parseInt(rawMin, 10) > 0) {
        url.searchParams.set('minPrice', rawMin);
    } else {
        url.searchParams.delete('minPrice');
    }

    if (rawMax && parseInt(rawMax, 10) > 0) {
        url.searchParams.set('maxPrice', rawMax);
    } else {
        url.searchParams.delete('maxPrice');
    }

    url.searchParams.set('page', '0');
    window.location.href = url.toString();
}

function applySort(sortValue) {
    const url = new URL(window.location.href);
    url.searchParams.set('sort', sortValue);
    url.searchParams.set('page', '0');
    window.location.href = url.toString();
}

function scrollToTop() {
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

function scrollToBottom() {
    window.scrollTo({ top: document.documentElement.scrollHeight, behavior: 'smooth' });
}

function toggleVpaChat() {
    document.getElementById('vpa-chat-popup').classList.toggle('hidden');
}

// Đóng khung chat khi click ra ngoài
document.addEventListener('click', function (e) {
    const dock = document.getElementById('vpa-floating-dock');
    const popup = document.getElementById('vpa-chat-popup');
    if (dock && popup && !dock.contains(e.target)) {
        popup.classList.add('hidden');
    }
});


const cartOverlay = document.getElementById('cart-drawer-overlay');
const cartDrawer = document.getElementById('cart-drawer');

// Hàm mở/đóng Popup khớp với onclick="toggleCart(true)" trên Header
function toggleCart(show) {
    if (show) {
        cartOverlay.classList.remove('hidden');
        setTimeout(() => {
            cartOverlay.classList.remove('opacity-0');
            cartDrawer.classList.remove('-translate-x-full');
        }, 10);
    } else {
        cartOverlay.classList.add('opacity-0');
        cartDrawer.classList.add('-translate-x-full');
        setTimeout(() => {
            cartOverlay.classList.add('hidden');
        }, 300);
    }
}

function formatVND(amount) {
    if (!amount || amount <= 0) return 'Liên hệ';
    return Number(amount).toLocaleString('vi-VN') + ' đ';
}

// Cập nhật số lượng trên #cartBadge + Render danh sách sản phẩm trong Popup (Có nút + / -)
function updateCartUI(data) {
    document.getElementById('cartBadge').textContent = data.totalQuantity;
    document.getElementById('drawer-cart-count').textContent = data.totalQuantity;
    document.getElementById('drawer-cart-total').textContent = formatVND(data.totalAmount);

    const container = document.getElementById('cart-drawer-items');
    if (!data.items || data.items.length === 0) {
        container.innerHTML = '<p class="text-center text-sm text-slate-500 py-10">Giỏ hàng của bạn đang trống.</p>';
        return;
    }

    container.innerHTML = data.items.map(item => `
        <div class="flex gap-3 bg-white p-3 border border-slate-200 shadow-sm">
            <img src="${item.urlImage || '/product_image/product_default.png'}" alt="${item.name}"
                 class="w-16 h-16 object-contain border border-slate-100 shrink-0 bg-white p-1">
            <div class="flex-1 min-w-0">
                <a href="/san-pham/${item.slug}-sid${item.productId}.html"
                   class="block text-xs font-bold text-slate-900 hover:text-brand-red line-clamp-2">
                    ${item.name}
                </a>
                <div class="mt-2 flex items-center justify-between gap-2">
                    <span class="text-xs font-extrabold text-brand-red">${formatVND(item.price)}</span>
                    
                    <!-- Bộ nút Tăng / Giảm số lượng -->
                    <div class="flex items-center border border-slate-300 bg-slate-50">
                        <button type="button" onclick="changeCartQty(${item.productId}, ${item.qty - 1})"
                                class="w-6 h-6 flex items-center justify-center text-slate-700 hover:bg-brand-dark hover:text-white font-bold text-xs transition cursor-pointer">
                            −
                        </button>
                        <span class="w-8 text-center font-mono text-xs font-bold text-slate-900 bg-white border-x border-slate-300 py-0.5">
                            ${item.qty}
                        </span>
                        <button type="button" onclick="changeCartQty(${item.productId}, ${item.qty + 1})"
                                class="w-6 h-6 flex items-center justify-center text-slate-700 hover:bg-brand-dark hover:text-white font-bold text-xs transition cursor-pointer">
                            +
                        </button>
                    </div>
                </div>
            </div>
            <button type="button" onclick="removeCartItem(${item.productId})" title="Xóa khỏi giỏ"
                    class="text-slate-400 hover:text-brand-red text-xs self-start px-1 cursor-pointer">
                ✕
            </button>
        </div>
    `).join('');
}

// Hàm gọi API khi bấm nút + hoặc -
function changeCartQty(productId, newQty) {
    fetch(`/api/cart/update?productId=${productId}&qty=${newQty}`, {
        method: 'POST'
    })
    .then(res => res.json())
    .then(data => updateCartUI(data))
    .catch(err => console.error('Lỗi cập nhật số lượng:', err));
}

// Bắt sự kiện click tất cả các nút .btn-add-cart
document.addEventListener('click', function (e) {
    const btn = e.target.closest('.btn-add-cart');
    if (!btn) return;

    const productId = btn.getAttribute('data-id');
    if (!productId) return;

    const originalText = btn.textContent;
    btn.textContent = 'Đang thêm...';
    btn.disabled = true;

    fetch(`/api/cart/add?productId=${productId}&qty=1`, {
        method: 'POST'
    })
    .then(res => res.json())
    .then(data => {
        updateCartUI(data);
        toggleCart(true); // Tự động trượt mở Popup giỏ hàng bên phải
    })
    .catch(err => console.error('Lỗi thêm giỏ hàng:', err))
    .finally(() => {
        btn.textContent = originalText;
        btn.disabled = false;
    });
});

// Xóa sản phẩm trong Popup
function removeCartItem(productId) {
    fetch(`/api/cart/remove?productId=${productId}`, {
        method: 'POST'
    })
    .then(res => res.json())
    .then(data => updateCartUI(data));
}

// Load dữ liệu giỏ hàng hiện tại khi tải trang
document.addEventListener('DOMContentLoaded', () => {
    fetch('/api/cart')
    .then(res => res.json())
    .then(data => updateCartUI(data));
});

// Save search log in to Database
function trackAndGoToProduct(productUrl, currentKeyword, totalResults) {
    if (currentKeyword && currentKeyword.trim().length >= 2) {
        const data = new URLSearchParams({
            keyword: currentKeyword.trim(),
            resultCount: totalResults || 0
        });
        navigator.sendBeacon('/api/search/log', data);
    }
    window.location.href = productUrl;
}

// HomePage
(function () {
    const track = document.getElementById('vpa-hero-track');
    const dots = document.querySelectorAll('.vpa-hero-dot');
    if (!track || dots.length === 0) return;

    let currentIndex = 0;
    const totalSlides = dots.length;

    window.goToHeroSlide = function (index) {
        currentIndex = parseInt(index, 10) || 0;
        track.style.transform = `translateX(-${currentIndex * 100}%)`;

        dots.forEach((btn, idx) => {
            if (idx === currentIndex) {
                btn.classList.remove('bg-slate-800/90', 'border-slate-700', 'text-slate-200', 'hover:bg-slate-700');
                btn.classList.add('bg-white', 'text-black');
            } else {
                btn.classList.remove('bg-white', 'text-black');
                btn.classList.add('bg-slate-800/90', 'border-slate-700', 'text-slate-200', 'hover:bg-slate-700');
            }
        });
    };

    // Tự động chuyển slide mỗi 6 giây (tạm dừng khi di chuột vào)
    if (totalSlides > 1) {
        let timer = setInterval(() => {
            goToHeroSlide((currentIndex + 1) % totalSlides);
        }, 6000);

        const sliderBox = document.getElementById('vpa-hero-slider');
        sliderBox.addEventListener('mouseenter', () => clearInterval(timer));
        sliderBox.addEventListener('mouseleave', () => {
            timer = setInterval(() => {
                goToHeroSlide((currentIndex + 1) % totalSlides);
            }, 6000);
        });
    }
})();

function scrollSlider(sliderId, direction) {
    const container = document.getElementById(sliderId);
    if (!container) return;
    const card = container.querySelector('article');
    const step = card ? card.offsetWidth + 24 : 250;
    const maxScroll = container.scrollWidth - container.clientWidth;
    if (direction === 1 && container.scrollLeft >= maxScroll - 5) {
        container.scrollTo({ left: 0, behavior: 'smooth' });
    } 
    else if (direction === -1 && container.scrollLeft <= 5) {
        container.scrollTo({ left: maxScroll, behavior: 'smooth' });
    } 
    else {
        container.scrollBy({ left: direction * step, behavior: 'smooth' });
    }
}
document.addEventListener('DOMContentLoaded', () => {
    const sliders = document.querySelectorAll('[data-autoplay="true"]');
    sliders.forEach(slider => {
        let isPaused = false;
        const wrapper = slider.parentElement;
        wrapper.addEventListener('mouseenter', () => isPaused = true);
        wrapper.addEventListener('mouseleave', () => isPaused = false);
        wrapper.addEventListener('touchstart', () => isPaused = true, { passive: true });
        wrapper.addEventListener('touchend', () => {
            setTimeout(() => isPaused = false, 2000);
        }, { passive: true });
        setInterval(() => {
            if (!isPaused) {
                scrollSlider(slider.id, 1);
            }
        }, 3000);
    });
});

// YEU CAU BAO GIA - Tự động điền chủ đề khi khách bấm ở khối Giải pháp hoặc Sản phẩm
function submitQuoteFormQ(event) {
    event.preventDefault();
    const btn = document.getElementById('qSubmitBtn');
    const successEl = document.getElementById('quoteSuccess');

    const payload = {
        fullName: document.getElementById('qName').value.trim(),
        phone: document.getElementById('qPhone').value.trim(),
        consultType: document.getElementById('qType').value.trim(),
        note: document.getElementById('qNote').value.trim()
    };

    btn.disabled = true;
    btn.textContent = 'ĐANG GỬI YÊU CẦU...';

    fetch('/api/public/quotes/submit', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    })
    .then(res => {
        if (!res.ok) throw new Error('Lỗi gửi dữ liệu');
        return res.json();
    })
    .then(() => {
        successEl.classList.remove('hidden');
        event.target.reset();
    })
    .catch(() => {
        alert('Có lỗi xảy ra, vui lòng gọi trực tiếp Hotline 0901 139 401 để được hỗ trợ ngay!');
    })
    .finally(() => {
        btn.disabled = false;
        btn.textContent = 'GỬI YÊU CẦU TƯ VẤN NGAY';
    });
}


