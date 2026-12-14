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
		const message = (data && typeof data === "object" && (data.message || data.error))
			|| (typeof data === "string" && data)
			|| ("Request failed with status " + response.status);
		throw new Error(message);
	}

	return data;
}

function logout() {
	sessionStorage.clear();
	window.location.href = "/index.html";
}
