const state = { token: null, username: null, role: null };

function api(path, opts = {}) {
  const headers = Object.assign({ "Content-Type": "application/json" }, opts.headers || {});
  if (state.token) headers["Authorization"] = "Bearer " + state.token;
  return fetch(path, Object.assign({}, opts, { headers })).then(async (res) => {
    const isJson = res.headers.get("content-type")?.includes("application/json");
    const body = isJson ? await res.json() : await res.text();
    if (!res.ok) {
      const message = (body && body.message) ? body.message : (typeof body === "string" ? body : "Request failed");
      throw new Error(message);
    }
    return body;
  });
}

// ---------- Auth ----------

document.querySelectorAll(".tab-btn").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".tab-btn").forEach((b) => b.classList.remove("active"));
    document.querySelectorAll(".tab-content").forEach((c) => c.classList.remove("active"));
    btn.classList.add("active");
    document.getElementById(btn.dataset.tab + "-form").classList.add("active");
  });
});

document.getElementById("login-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const body = {
      username: document.getElementById("login-username").value,
      password: document.getElementById("login-password").value,
    };
    const res = await api("/api/auth/login", { method: "POST", body: JSON.stringify(body) });
    onAuthSuccess(res);
  } catch (err) {
    alert("Login failed: " + err.message);
  }
});

document.getElementById("register-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const body = {
      username: document.getElementById("reg-username").value,
      password: document.getElementById("reg-password").value,
      dietaryPreference: document.getElementById("reg-pref").value || null,
      weeklyBudget: parseFloat(document.getElementById("reg-budget").value || "60"),
      householdSize: parseInt(document.getElementById("reg-household").value || "1", 10),
    };
    const res = await api("/api/auth/register", { method: "POST", body: JSON.stringify(body) });
    onAuthSuccess(res);
  } catch (err) {
    alert("Registration failed: " + err.message);
  }
});

document.getElementById("logout-btn").addEventListener("click", () => {
  state.token = null;
  state.username = null;
  state.role = null;
  localStorage.removeItem("foodapp_token");
  document.getElementById("app").hidden = true;
  document.getElementById("auth-panel").hidden = false;
});

function onAuthSuccess(res) {
  state.token = res.token;
  state.username = res.username;
  state.role = res.role;
  localStorage.setItem("foodapp_token", res.token);
  document.getElementById("auth-panel").hidden = true;
  document.getElementById("app").hidden = false;
  document.getElementById("whoami").textContent = res.username + " (" + res.role + ")";
  document.getElementById("admin-card").hidden = res.role !== "ADMIN";
  loadProfile();
  loadAlerts();
  if (res.role === "ADMIN") loadIngredientsForAdmin();
}

// Auto-resume session if a token is already stored (per-browser convenience only).
(function tryResume() {
  const token = localStorage.getItem("foodapp_token");
  if (!token) return;
  state.token = token;
  api("/api/users/me").then((user) => {
    state.username = user.username;
    state.role = user.role;
    document.getElementById("auth-panel").hidden = true;
    document.getElementById("app").hidden = false;
    document.getElementById("whoami").textContent = user.username + " (" + user.role + ")";
    document.getElementById("admin-card").hidden = user.role !== "ADMIN";
    renderProfile(user);
    loadAlerts();
    if (user.role === "ADMIN") loadIngredientsForAdmin();
  }).catch(() => { localStorage.removeItem("foodapp_token"); });
})();

// ---------- Profile ----------

function loadProfile() {
  api("/api/users/me").then(renderProfile).catch((err) => {
    document.getElementById("profile-view").innerHTML = `<p class="error">${err.message}</p>`;
  });
}

function renderProfile(user) {
  document.getElementById("profile-view").innerHTML = `
    <p><strong>Weekly budget:</strong> $${Number(user.weeklyBudget).toFixed(2)}</p>
    <p><strong>Dietary preference:</strong> ${user.dietaryPreference ? user.dietaryPreference.name : "None"}</p>
    <p><strong>Household size:</strong> ${user.householdSize}</p>
  `;
}

// ---------- Meal plan ----------

document.getElementById("generate-btn").addEventListener("click", async () => {
  const view = document.getElementById("plan-view");
  view.innerHTML = "<p>Generating...</p>";
  try {
    const plan = await api("/api/shopping-lists/generate", { method: "POST", body: JSON.stringify({}) });
    renderPlan(plan);
  } catch (err) {
    view.innerHTML = `<p class="error">${err.message}</p>`;
  }
});

function renderPlan(plan) {
  const meals = plan.selectedMeals.map((m) => `<div class="meal-item">🍽️ ${m.name}</div>`).join("");
  const items = plan.items.map((i) =>
    `<div class="ingredient-row">${i.ingredient.name}: ${Number(i.quantity)} ${i.ingredient.unit} @ $${Number(i.unitPrice).toFixed(2)} (${i.store}) = $${Number(i.lineCost).toFixed(2)}</div>`
  ).join("");

  document.getElementById("plan-view").innerHTML = `
    <h3>Meals selected</h3>
    ${meals || "<p>No meals selected.</p>"}
    <h3>Shopping list</h3>
    ${items}
    <div class="total-row">Total: $${Number(plan.totalCost).toFixed(2)} of $${Number(plan.budget).toFixed(2)} budget</div>
    <div class="explanation">${plan.explanation || ""}</div>
  `;
}

// ---------- Price alerts ----------

document.getElementById("refresh-alerts-btn").addEventListener("click", loadAlerts);

function loadAlerts() {
  const view = document.getElementById("alerts-view");
  api("/api/price-alerts/me").then((alerts) => {
    if (!alerts.length) {
      view.innerHTML = "<p>No alerts yet — generate a plan, then have an admin post a price update.</p>";
      return;
    }
    view.innerHTML = alerts.map((a) => `
      <div class="alert-item ${Number(a.impactScore) >= 5 ? "high-impact" : ""}">
        <strong>${a.ingredient.name}</strong> — ${a.message}
        <div class="hint">impact score: $${Number(a.impactScore).toFixed(2)} ${a.acknowledged ? "(acknowledged)" : ""}</div>
      </div>
    `).join("");
  }).catch((err) => { view.innerHTML = `<p class="error">${err.message}</p>`; });
}

// ---------- Admin: post a price update ----------

function loadIngredientsForAdmin() {
  api("/api/ingredients").then((ingredients) => {
    const select = document.getElementById("price-ingredient");
    select.innerHTML = ingredients.map((i) => `<option value="${i.id}">${i.name} (${i.unit})</option>`).join("");
  });
}

document.getElementById("price-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  const body = {
    ingredientId: parseInt(document.getElementById("price-ingredient").value, 10),
    store: document.getElementById("price-store").value,
    price: parseFloat(document.getElementById("price-value").value),
    promotion: document.getElementById("price-promo").checked,
  };
  try {
    const result = await api("/api/price-records", { method: "POST", body: JSON.stringify(body) });
    document.getElementById("price-result").innerHTML =
      `<p>Saved. Alerts generated for ${result.alertsGenerated.length} user(s).</p>`;
  } catch (err) {
    document.getElementById("price-result").innerHTML = `<p class="error">${err.message}</p>`;
  }
});
