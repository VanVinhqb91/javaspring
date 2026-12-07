document.addEventListener("DOMContentLoaded", function () {
    const searchInput = document.getElementById("elastic-search-input");
    const suggestionBox = document.getElementById("elastic-suggestion-box");
    const searchForm = searchInput ? searchInput.closest("form") : null;

    if (!searchInput || !suggestionBox) return;

    // 1. Hàm chuyển tiếng Việt có dấu & khoảng trắng thành URL thân thiện (VD: "cục đẩy công suất" -> "cuc-day-cong-suat")
    function toFriendlySlug(str) {
        return str.toLowerCase()
            .normalize("NFD").replace(/[\u0300-\u036f]/g, "")
            .replace(/đ/g, "d")
            .replace(/[^a-z0-9\s-]/g, "")
            .trim()
            .replace(/\s+/g, "-")
            .replace(/-+/g, "-");
    }

    // 2. Hàm lưu từ khóa cuối cùng khi khách bấm chọn sản phẩm trong danh sách gợi ý
    function logKeywordAndRedirect(finalKeyword, resultCount, productUrl) {
        const cleanKw = (finalKeyword || "").trim().replace(/\s+/g, " ");
        if (cleanKw.length < 2) {
            window.location.href = productUrl;
            return;
        }

        const params = new URLSearchParams({
            keyword: cleanKw,
            resultCount: resultCount || 0
        });

        fetch("/api/public/search/log", {
            method: "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded" },
            body: params.toString(),
            keepalive: true
        })
        .catch(() => {})
        .finally(() => {
            window.location.href = productUrl;
        });
    }

    // 3. Hàm Debounce chống gọi API liên tục khi đang gõ
    function debounce(func, delay) {
        let timeoutId;
        return function (...args) {
            if (timeoutId) clearTimeout(timeoutId);
            timeoutId = setTimeout(() => func.apply(this, args), delay);
        };
    }

    // 4. Gọi API gợi ý sản phẩm từ Elasticsearch
    function getAutocomplete(keyword) {
        if (keyword.length < 2) {
            suggestionBox.style.display = "none";
            return;
        }

        fetch(`/api/public/products/suggest?keyword=${encodeURIComponent(keyword)}`)
            .then((response) => response.json())
            .then((products) => {
                suggestionBox.innerHTML = "";

                if (products && products.length > 0) {
                    products.forEach((product) => {
                        const li = document.createElement("li");
                        li.className =
                            "flex items-center justify-between px-4 py-3 hover:bg-zinc-50 cursor-pointer border-b border-zinc-100 last:border-b-0 transition-colors";

                        li.innerHTML = `
                            <div class="flex flex-col pr-2">
                                <span class="text-xs font-semibold text-zinc-800 tracking-wide truncate max-w-[180px]">${product.name}</span>
                                <span class="text-[10px] text-zinc-400">Thiết bị âm thanh</span>
                            </div>
                            <span class="text-[11px] font-bold text-black bg-zinc-100 px-2 py-0.5 flex-shrink-0">
                                ${product.price ? product.price.toLocaleString("vi-VN") + " đ" : "Liên hệ"}
                            </span>
                        `;

                        // Bắt sự kiện mousedown để lấy đúng từ khóa khách gõ trước khi chuyển sang trang sản phẩm
                        li.addEventListener("mousedown", function (e) {
                            e.preventDefault();
                            const typedKeyword = searchInput.value.trim();
                            const productUrl = `/san-pham/${product.slug}-sid${product.id}.html`;

                            suggestionBox.style.display = "none";
                            logKeywordAndRedirect(typedKeyword, products.length, productUrl);
                        });

                        suggestionBox.appendChild(li);
                    });
                    suggestionBox.style.display = "block";
                } else {
                    suggestionBox.style.display = "none";
                }
            })
            .catch((error) => console.error("Lỗi gợi ý Elastic:", error));
    }

    // Lắng nghe sự kiện gõ phím
    searchInput.addEventListener(
        "input",
        debounce(function () {
            getAutocomplete(this.value.trim());
        }, 300)
    );

    // 5. Khi bấm nút Tìm kiếm HOẶC nhấn Enter -> Chuyển thẳng sang URL thân thiện /tim-kiem/{slug}
    if (searchForm) {
        searchForm.addEventListener("submit", function (e) {
            e.preventDefault();
            const rawKw = searchInput.value.trim();
            if (!rawKw) return;

            const slug = toFriendlySlug(rawKw) || rawKw.replace(/\s+/g, "-");
            window.location.href = `/tim-kiem/${encodeURIComponent(slug)}`;
        });
    }

    // Đóng hộp gợi ý khi click ra ngoài
    document.addEventListener("click", function (e) {
        if (!searchInput.contains(e.target) && !suggestionBox.contains(e.target)) {
            suggestionBox.style.display = "none";
        }
    });

    // Mở lại hộp gợi ý khi focus lại ô input
    searchInput.addEventListener("focus", function () {
        if (this.value.trim().length >= 2 && suggestionBox.children.length > 0) {
            suggestionBox.style.display = "block";
        }
    });
});
