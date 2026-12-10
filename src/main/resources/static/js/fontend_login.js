
// Dang nhap, dang ky
const authModal = document.getElementById("auth-modal");
const authModalCard = document.getElementById("auth-modal-card");
const openLoginBtn = document.getElementById("open-login-btn");
const closeAuthBtn = document.getElementById("close-auth-btn");
const formLogin = document.getElementById("form-login");
const formRegister = document.getElementById("form-register");
const tabLoginBtn = document.getElementById("tab-login-btn");
const tabRegisterBtn = document.getElementById("tab-register-btn");

function openAuthModal(tab = "login") {
    switchTab(tab);
    authModal.classList.remove("invisible", "opacity-0");
    authModal.classList.add("visible", "opacity-100");
    authModalCard.classList.remove("scale-95");
    authModalCard.classList.add("scale-100");
}

function closeAuthModal() {
    authModal.classList.remove("visible", "opacity-100");
    authModal.classList.add("invisible", "opacity-0");
    authModalCard.classList.remove("scale-100");
    authModalCard.classList.add("scale-95");
}

/*
function switchTab(tab) {
  const loginForm = document.getElementById('form-login');
  const registerForm = document.getElementById('form-register');
  const title = document.getElementById('modal-title');
  const subtitle = document.getElementById('modal-subtitle');

  if (tab === 'register') {
    loginForm.classList.add('hidden');
    registerForm.classList.remove('hidden');
    title.textContent = 'Đăng ký';
    subtitle.textContent = 'Đăng ký tài khoản mới để trở thành Thành Viên của nhà vpasound.';
  } else {
    registerForm.classList.add('hidden');
    loginForm.classList.remove('hidden');
    title.textContent = 'Đăng nhập';
    subtitle.textContent = 'Đăng nhập để mua hàng nhanh hơn, quản lý đơn hàng và nhận các ưu đãi của thành viên.';
  }
}
*/

openLoginBtn?.addEventListener("click", () => openAuthModal("login"));
closeAuthBtn?.addEventListener("click", closeAuthModal);
authModal?.addEventListener("click", (e) => {
    if (e.target === authModal) closeAuthModal();
});



function openAuthModal(defaultTab = 'login') {
    const modal = document.getElementById('auth-modal');
    const card = document.getElementById('auth-modal-card');
    switchTab(defaultTab);
    modal.classList.remove('invisible', 'opacity-0');
    card.classList.remove('scale-95');
}

function closeAuthModal() {
    const modal = document.getElementById('auth-modal');
    const card = document.getElementById('auth-modal-card');
    modal.classList.add('invisible', 'opacity-0');
    card.classList.add('scale-95');
}

function switchTab(tab) {
    const alertBox = document.getElementById('auth-alert-box');
    alertBox.classList.add('hidden');
    if (tab === 'register') {
        document.getElementById('form-login').classList.add('hidden');
        document.getElementById('form-register').classList.remove('hidden');
        document.getElementById('modal-title').textContent = 'Đăng ký';
        document.getElementById('modal-subtitle').textContent = 'Tạo tài khoản thành viên VPA Sound nhanh chóng.';
    } else {
        document.getElementById('form-register').classList.add('hidden');
        document.getElementById('form-login').classList.remove('hidden');
        document.getElementById('modal-title').textContent = 'Đăng nhập';
        document.getElementById('modal-subtitle').textContent = 'Đăng nhập để mua hàng nhanh hơn và quản lý đơn hàng.';
    }
}

function showAuthAlert(msg, isError = true) {
    const box = document.getElementById('auth-alert-box');
    box.textContent = msg;
    box.className = isError
        ? 'mb-3 px-3 py-2 text-xs font-semibold border bg-red-50 border-red-200 text-red-700'
        : 'mb-3 px-3 py-2 text-xs font-semibold border bg-emerald-50 border-emerald-200 text-emerald-700';
}

function submitFrontendLogin(e) {
    e.preventDefault();
    const btn = document.getElementById('btn-login-submit');
    btn.disabled = true;
    btn.textContent = 'Đang xử lý...';

    fetch('/api/public/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            email: document.getElementById('login-email').value.trim(),
            password: document.getElementById('login-password').value
        })
    })
    .then(async res => {
        const data = await res.json();
        if (!res.ok) throw new Error(data.message || 'Đăng nhập thất bại');
        return data;
    })
    .then(data => {
        showAuthAlert('Xin chào ' + data.fullName + '! Đang tải lại trang...', false);
        setTimeout(() => window.location.reload(), 600);
    })
    .catch(err => showAuthAlert(err.message, true))
    .finally(() => {
        btn.disabled = false;
        btn.textContent = 'Đăng nhập';
    });
}

function submitFrontendRegister(e) {
    e.preventDefault();
    const btn = document.getElementById('btn-reg-submit');
    btn.disabled = true;
    btn.textContent = 'Đang tạo tài khoản...';

    fetch('/api/public/auth/register', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            fullName: document.getElementById('reg-fullname').value.trim(),
            email: document.getElementById('reg-email').value.trim(),
            password: document.getElementById('reg-password').value
        })
    })
    .then(async res => {
        const data = await res.json();
        if (!res.ok) throw new Error(data.message || 'Đăng ký thất bại');
        return data;
    })
    .then(data => {
        showAuthAlert('Đăng ký thành công! Xin chào ' + data.fullName, false);
        setTimeout(() => window.location.reload(), 600);
    })
    .catch(err => showAuthAlert(err.message, true))
    .finally(() => {
        btn.disabled = false;
        btn.textContent = 'Đăng ký';
    });
}