const AUTH_EMAIL_KEY = "authEmail";
const AUTH_PASSWORD_KEY = "authPassword";

function saveLogin(email, password) {
	sessionStorage.setItem(AUTH_EMAIL_KEY, email);
	sessionStorage.setItem(AUTH_PASSWORD_KEY, password);
}

function authHeader() {
	const email = sessionStorage.getItem(AUTH_EMAIL_KEY);
	const password = sessionStorage.getItem(AUTH_PASSWORD_KEY);
	if (!email || password === null) {
		return null;
	}
	return "Basic " + btoa(email + ":" + password);
}

async function api(path, options = {}) {
	const headers = new Headers(options.headers || {});
	const header = authHeader();
	if (header) {
		headers.set("Authorization", header);
	}
	if (options.body && !headers.has("Content-Type")) {
		headers.set("Content-Type", "application/json");
	}

	const response = await fetch(path, {
		...options,
		headers
	});

	const text = await response.text();
	let data = null;
	if (text) {
		try {
			data = JSON.parse(text);
		} catch (e) {
			data = text;
		}
	}

	if (!response.ok) {
		if (response.status === 401) {
			const pathName = window.location.pathname;
			const isLoginPage = pathName === "/" || pathName.endsWith("/index.html");
			if (!isLoginPage) {
				logout();
			}
			throw new Error("Invalid email or password");
		}
		const message = (data && typeof data === "object" && (data.message || data.error))
			|| (typeof data === "string" && data)
			|| ("Request failed with status " + response.status);
		throw new Error(message);
	}

	return data;
}

function requireLogin() {
	if (!authHeader()) {
		window.location.href = "/index.html";
	}
}

function logout() {
	sessionStorage.clear();
	window.location.href = "/index.html";
}

function escapeHtml(value) {
	if (value === null || value === undefined) {
		return "";
	}
	return String(value)
		.replace(/&/g, "&amp;")
		.replace(/</g, "&lt;")
		.replace(/>/g, "&gt;")
		.replace(/"/g, "&quot;")
		.replace(/'/g, "&#39;");
}

function formatMoney(value) {
	const num = Number(value);
	if (value === null || value === undefined || Number.isNaN(num)) {
		return "-";
	}
	return new Intl.NumberFormat("en-IN", {
		style: "currency",
		currency: "INR"
	}).format(num);
}

function formatDate(value) {
	if (!value) {
		return "-";
	}
	const date = new Date(value);
	if (Number.isNaN(date.getTime())) {
		return String(value);
	}
	return date.toLocaleString(undefined, {
		dateStyle: "medium",
		timeStyle: "short"
	});
}

function badge(status) {
	const raw = status != null ? String(status) : "-";
	const upper = raw.toUpperCase();
	let variant = "";
	if (upper === "SUCCESS" || upper === "ACTIVE") {
		variant = " success";
	} else if (upper === "FAILED" || upper === "INACTIVE") {
		variant = " failed";
	} else if (upper === "REJECTED") {
		variant = " rejected";
	}
	return "<span class=\"badge" + variant + "\">" + escapeHtml(raw) + "</span>";
}

function toast(message, type = "success") {
	let container = document.getElementById("toastContainer");
	if (!container) {
		container = document.createElement("div");
		container.id = "toastContainer";
		container.className = "toast-container";
		document.body.appendChild(container);
	}

	const item = document.createElement("div");
	const normalized = type === "error" || type === "failed" ? "error" : "success";
	item.className = "toast " + normalized;
	item.textContent = message;
	container.appendChild(item);

	setTimeout(() => {
		item.remove();
	}, 4000);
}

function renderNavbar(role) {
	const isAdmin = String(role || "").toUpperCase() === "ADMIN";
	const links = isAdmin
		? [
			{ label: "Admin", href: "/admin.html" }
		]
		: [
			{ label: "Dashboard", href: "/customer.html" },
			{ label: "History", href: "/history.html" },
			{ label: "Open Account", href: "/open-account.html" }
		];

	const nav = document.createElement("nav");
	nav.className = "navbar";

	const brand = document.createElement("a");
	brand.className = "navbar-brand";
	brand.href = isAdmin ? "/admin.html" : "/customer.html";
	brand.textContent = "SecureBank";
	nav.appendChild(brand);

	const right = document.createElement("div");
	right.className = "navbar-links";

	for (const link of links) {
		const anchor = document.createElement("a");
		anchor.href = link.href;
		anchor.textContent = link.label;
		right.appendChild(anchor);
	}

	const logoutBtn = document.createElement("button");
	logoutBtn.type = "button";
	logoutBtn.className = "btn btn-secondary";
	logoutBtn.textContent = "Logout";
	logoutBtn.addEventListener("click", logout);
	right.appendChild(logoutBtn);

	nav.appendChild(right);

	const target = document.getElementById("navbar");
	if (target) {
		target.replaceChildren(nav);
	} else {
		document.body.prepend(nav);
	}
}
