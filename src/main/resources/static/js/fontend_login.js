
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

function switchTab(tab) {
    if (tab === "login") {
        formLogin.classList.remove("hidden");
        formRegister.classList.add("hidden");
        tabLoginBtn.className =
            "pb-3 text-sm font-extrabold uppercase tracking-wider border-b-2 border-black text-black w-1/2 text-center transition-colors";
        tabRegisterBtn.className =
            "pb-3 text-sm font-extrabold uppercase tracking-wider border-b-2 border-transparent text-zinc-400 hover:text-black w-1/2 text-center transition-colors";
    } else {
        formLogin.classList.add("hidden");
        formRegister.classList.remove("hidden");
        tabRegisterBtn.className =
            "pb-3 text-sm font-extrabold uppercase tracking-wider border-b-2 border-black text-black w-1/2 text-center transition-colors";
        tabLoginBtn.className =
            "pb-3 text-sm font-extrabold uppercase tracking-wider border-b-2 border-transparent text-zinc-400 hover:text-black w-1/2 text-center transition-colors";
    }
}

openLoginBtn?.addEventListener("click", () => openAuthModal("login"));
closeAuthBtn?.addEventListener("click", closeAuthModal);
authModal?.addEventListener("click", (e) => {
    if (e.target === authModal) closeAuthModal();
});