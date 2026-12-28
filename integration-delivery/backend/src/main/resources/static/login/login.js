"use strict";

const signInPanel = document.getElementById("sign-in");
const registrationPanel = document.getElementById("registration");
const accountPanel = document.getElementById("account");
const accountHeading = document.getElementById("account-heading");
const form = document.getElementById("login-form");
const username = document.getElementById("username");
const password = document.getElementById("password");
const reveal = document.getElementById("reveal");
const loginButton = document.getElementById("login-button");
const loginLabel = document.getElementById("login-label");
const loginError = document.getElementById("login-error");
const openRegistration = document.getElementById("open-registration");
const backToLogin = document.getElementById("back-to-login");
const registerForm = document.getElementById("register-form");
const registerUsername = document.getElementById("register-username");
const registerPassword = document.getElementById("register-password");
const registerConfirm = document.getElementById("register-confirm");
const registerButton = document.getElementById("register-button");
const registerLabel = document.getElementById("register-label");
const registerError = document.getElementById("register-error");
const testControls = document.getElementById("test-controls");
const testStatus = document.getElementById("test-status");
const testResponse = document.getElementById("test-response");
const workIdInput = document.getElementById("test-work-id");
const imageInput = document.getElementById("test-image");
const recognizeButton = testControls.querySelector('[data-test="recognize"]');
const roles = new Map([
  ["admin", "管理员"],
  ["designer", "设计师"],
  ["expert", "专家"],
  ["visitor", "访客"],
]);

let session = null;
let uploadedImage = "";

function showMessage(element, message) {
  element.textContent = message;
  element.hidden = !message;
}

function updatePasswordVisibility(visible) {
  password.type = visible ? "text" : "password";
  reveal.textContent = visible ? "隐藏密码" : "显示密码";
}

function showLogin(message = "") {
  session = null;
  resetTests();
  password.value = "";
  updatePasswordVisibility(false);
  accountPanel.hidden = true;
  registrationPanel.hidden = true;
  signInPanel.hidden = false;
  showMessage(loginError, message);
  username.focus();
}

function showAccount(account, heading) {
  session = account;
  accountHeading.textContent = heading;
  document.getElementById("account-name").textContent = account.username;
  document.getElementById("account-id").textContent = account.userId;
  document.getElementById("account-role").textContent = roles.get(account.role) ?? account.role;
  signInPanel.hidden = true;
  registrationPanel.hidden = true;
  accountPanel.hidden = false;
  accountHeading.focus();
}

function sendCredentials(endpoint, credentials) {
  return fetch(endpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(credentials),
  });
}

reveal.addEventListener("click", () => updatePasswordVisibility(password.type === "password"));

openRegistration.addEventListener("click", () => {
  registerForm.reset();
  showMessage(registerError, "");
  password.value = "";
  updatePasswordVisibility(false);
  signInPanel.hidden = true;
  registrationPanel.hidden = false;
  registerUsername.focus();
});

backToLogin.addEventListener("click", () => {
  registerForm.reset();
  showLogin();
});

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (loginButton.disabled) return;

  const credentials = { username: username.value.trim(), password: password.value };
  if (!credentials.username) {
    showMessage(loginError, "请输入用户名。");
    username.focus();
    return;
  }

  showMessage(loginError, "");
  loginButton.disabled = true;
  openRegistration.disabled = true;
  loginLabel.textContent = "正在登录…";
  try {
    const response = await sendCredentials("/api/auth/login", credentials);

    if (response.status === 401) {
      showMessage(loginError, "用户名或密码错误，请重试。");
      password.focus();
      password.select();
      return;
    }
    if (response.status === 403) {
      showMessage(loginError, "此账号已停用。");
      return;
    }
    if (!response.ok) {
      showMessage(loginError, "登录服务暂不可用，请稍后重试。");
      return;
    }

    showAccount(await response.json(), "登录成功");
    password.value = "";
    updatePasswordVisibility(false);
  } catch {
    showMessage(loginError, "无法完成登录，请确认后端已启动后重试。");
  } finally {
    loginButton.disabled = false;
    openRegistration.disabled = false;
    loginLabel.textContent = "登 录";
  }
});

registerForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (registerButton.disabled) return;

  const credentials = { username: registerUsername.value.trim(), password: registerPassword.value };
  if (credentials.username.length < 3) {
    showMessage(registerError, "用户名至少需要 3 个字符。");
    registerUsername.focus();
    return;
  }
  if (!credentials.password.trim()) {
    showMessage(registerError, "密码不能全为空白。");
    registerPassword.focus();
    return;
  }
  if (credentials.password !== registerConfirm.value) {
    showMessage(registerError, "两次输入的密码不一致。");
    registerConfirm.focus();
    return;
  }

  showMessage(registerError, "");
  registerButton.disabled = true;
  backToLogin.disabled = true;
  registerLabel.textContent = "正在创建账号…";
  try {
    const response = await sendCredentials("/api/auth/register", credentials);
    if (response.status === 409) {
      showMessage(registerError, "这个用户名已被使用，请换一个。");
      registerUsername.focus();
      registerUsername.select();
      return;
    }
    if (response.status === 400) {
      showMessage(registerError, "请检查用户名和密码是否符合要求。");
      return;
    }
    if (!response.ok) throw new Error("Registration request failed");

    const account = await response.json();
    username.value = account.username;
    registerForm.reset();
    showAccount(account, "注册成功");
  } catch {
    showMessage(registerError, "暂时无法注册，请稍后重试。");
  } finally {
    registerButton.disabled = false;
    backToLogin.disabled = false;
    registerLabel.textContent = "创建账号";
  }
});

function setTestsBusy(busy) {
  for (const fieldset of testControls.querySelectorAll("fieldset")) {
    fieldset.disabled = busy;
  }
}

function printTestResult(message, kind, result = "") {
  testStatus.textContent = message;
  testStatus.dataset.kind = kind;
  showMessage(testResponse, result);
}

function resetTests() {
  uploadedImage = "";
  recognizeButton.disabled = true;
  imageInput.value = "";
  setTestsBusy(false);
  printTestResult("选择一个接口查看响应。", "");
}

function testRequest(action, userId) {
  const workId = workIdInput.value.trim();
  const work = `/api/works/${workId}`;
  const user = `userId=${encodeURIComponent(userId)}`;
  const needsWork = ["detail", "comments", "like-status", "favorite-status", "like", "favorite", "graph"];
  if (needsWork.includes(action) && !/^[1-9]\d{0,18}$/.test(workId)) {
    throw new Error("请输入有效的作品 ID，例如 1。");
  }

  switch (action) {
    case "works":
      return { path: `/api/works/public?sort=${document.getElementById("test-sort").value}` };
    case "detail":
      return { path: `${work}/detail` };
    case "comments":
      return { path: `${work}/comments` };
    case "like-status":
      return { path: `${work}/like?${user}` };
    case "favorite-status":
      return { path: `${work}/favorite?${user}` };
    case "like":
      return { method: "POST", path: `${work}/like?${user}` };
    case "favorite":
      return { method: "POST", path: `${work}/favorite?${user}` };
    case "statistics":
      return { path: "/api/statistics/taxonomy-public-work-counts" };
    case "graph":
      return { path: `/api/graph/works/${workId}/subgraph?depth=2` };
    case "search": {
      const query = document.getElementById("test-query").value.trim();
      if (!query) throw new Error("请输入知识关键词。");
      return { path: `/api/search/knowledge?q=${encodeURIComponent(query)}` };
    }
    case "history":
      return { path: `/api/users/${encodeURIComponent(userId)}/recognition-history` };
    case "upload": {
      if (!imageInput.files.length) throw new Error("请先选择一张测试图片。");
      const body = new FormData();
      body.append("file", imageInput.files[0]);
      return { method: "POST", path: "/api/upload", body };
    }
    case "recognize":
      return { method: "POST", path: `/api/recognition/upload?imageUrl=${encodeURIComponent(uploadedImage)}` };
    default:
      throw new Error("未找到测试接口。");
  }
}

imageInput.addEventListener("change", () => {
  uploadedImage = "";
  recognizeButton.disabled = true;
});

testControls.addEventListener("click", async (event) => {
  const button = event.target.closest("button[data-test]");
  const activeSession = session;
  if (!button || !activeSession) return;

  const action = button.dataset.test;
  let request;
  try {
    request = testRequest(action, activeSession.userId);
  } catch (error) {
    printTestResult(error.message, "error");
    return;
  }

  const { path, method = "GET", body } = request;
  const requestLabel = `${method} ${path}`;
  setTestsBusy(true);
  printTestResult(`请求中 · ${requestLabel}`, "");
  try {
    const response = await fetch(path, {
      method,
      body,
      headers: { Authorization: `Bearer ${activeSession.token}` },
      signal: AbortSignal.timeout(20000),
    });
    const content = await response.text();
    if (session !== activeSession) return;

    const isJson = response.headers.get("Content-Type")?.includes("application/json");
    const data = isJson && content ? JSON.parse(content) : content;
    if (response.ok && action === "works" && Array.isArray(data) && data.length) {
      if (!data.some((work) => String(work.work_id) === workIdInput.value.trim())) {
        workIdInput.value = data[0].work_id;
      }
    }
    if (response.ok && action === "upload" && data?.url) {
      uploadedImage = data.url;
      recognizeButton.disabled = false;
    }

    const result = isJson && content ? JSON.stringify(data, null, 2) : content;
    printTestResult(`HTTP ${response.status} · ${requestLabel}`, response.ok ? "success" : "error", result);
  } catch (error) {
    if (session === activeSession) {
      const message = error.name === "TimeoutError" ? "请求超时" : "无法读取接口响应";
      printTestResult(`${message} · ${requestLabel}`, "error");
    }
  } finally {
    if (session === activeSession) setTestsBusy(false);
  }
});

document.getElementById("logout").addEventListener("click", () => showLogin());
