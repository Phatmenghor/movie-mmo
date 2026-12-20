"use strict";

const api = "/api/v1/admin/media/projects";
const byId = (id) => document.getElementById(id);
const unlockForm = byId("unlock");
const createForm = byId("create");
const operatorField = byId("operator-key");
const projectCode = byId("code");
const controls = byId("console");
const status = byId("status");
const issued = byId("issued");
const keyField = byId("issued-key");
let operatorKey = "";
let pending = false;

async function request(key, method, body, path = "") {
  const headers = { "X-Storage-Admin-Key": key };
  if (body) headers["Content-Type"] = "application/json";
  const response = await fetch(api + path, {
    method,
    headers,
    body: body && JSON.stringify(body),
    cache: "no-store",
    credentials: "omit",
    redirect: "error",
  });
  if (response.status === 401 || response.status === 403)
    throw new Error("Check your storage operator key.");
  const result = await response.json().catch(() => null);
  if (!response.ok)
    throw new Error(
      result?.message ||
        "Resource Storage could not complete the request. Try again.",
    );
  return result?.data;
}

function renderProjects(projects) {
  const list = byId("projects");
  const rows = projects.map((project) => {
    const row = document.createElement("tr");
    const state = project.deletionRequestedAt
      ? "Deleting"
      : project.keyActive
        ? "Active"
        : "No active key";
    for (const value of [
      project.code,
      project.id,
      project.keyId || "—",
      state,
    ]) {
      const cell = row.insertCell();
      cell.textContent = value;
    }
    const actions = row.insertCell();
    if (project.deploymentManaged) actions.textContent = "Deployment managed";
    else if (!project.deletionRequestedAt) {
      const group = document.createElement("div");
      group.className = "project-actions";
      const options = project.keyActive
        ? [
            ["Rotate key", "rotate"],
            ["Revoke key", "revoke"],
            ["Delete project", "delete"],
          ]
        : [
            ["Issue key", "rotate"],
            ["Delete project", "delete"],
          ];
      for (const [text, action] of options) {
        const control = document.createElement("button");
        control.type = "button";
        control.className = "secondary";
        control.textContent = text;
        control.setAttribute("aria-label", text + " for " + project.code);
        control.addEventListener("click", () => manageProject(project, action));
        group.append(control);
      }
      actions.append(group);
    }
    return row;
  });
  list.replaceChildren(...rows);
  byId("records").hidden = rows.length === 0;
  byId("empty").hidden = rows.length !== 0;
}

function setPending(value) {
  pending = value;
  for (const button of [
    unlockForm.querySelector("button"),
    createForm.querySelector("button"),
    byId("refresh"),
    byId("lock"),
    ...document.querySelectorAll(".project-actions button"),
  ]) {
    button.disabled = value;
  }
}

function showKey(project) {
  byId("issued-code").textContent = project.code;
  byId("issued-id").textContent = project.keyId;
  byId("issued-project-id").textContent = project.projectId;
  keyField.value = project.key;
  issued.hidden = false;
  byId("issued-title").focus();
}

async function refreshAfterMutation() {
  try {
    renderProjects(await request(operatorKey, "GET"));
  } catch {
    status.textContent += " Use Refresh to update the project list.";
  }
}

async function manageProject(project, action) {
  if (pending || !operatorKey) return;
  const path = "/" + encodeURIComponent(project.code);
  const confirmations = {
    rotate:
      "Rotate the key for " +
      project.code +
      "? The current key will stop working.",
    revoke:
      "Revoke the key for " + project.code + "? Its app will lose access.",
    delete:
      "Delete " +
      project.code +
      " and its stored files? This cannot be undone.",
  };
  if (
    (action !== "rotate" || project.keyActive) &&
    !window.confirm(confirmations[action])
  )
    return;
  setPending(true);
  status.textContent = "";
  try {
    const issuedForProject = byId("issued-code").textContent === project.code;
    if (action === "rotate") {
      showKey(await request(operatorKey, "POST", null, path + "/key"));
    } else {
      await request(
        operatorKey,
        "DELETE",
        null,
        action === "revoke" ? path + "/key" : path,
      );
      if (issuedForProject) clearKey();
      status.textContent =
        action === "revoke"
          ? "Project key revoked."
          : "Project deletion queued.";
    }
    await refreshAfterMutation();
  } catch (error) {
    status.textContent = error.message;
  } finally {
    setPending(false);
  }
}

function clearKey() {
  keyField.value = "";
  byId("issued-id").textContent = "";
  byId("issued-project-id").textContent = "";
  byId("issued-code").textContent = "";
  issued.hidden = true;
}

unlockForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (pending) return;
  const key = operatorField.value.trim();
  setPending(true);
  status.textContent = "";
  try {
    renderProjects(await request(key, "GET"));
    operatorKey = key;
    unlockForm.reset();
    unlockForm.hidden = true;
    controls.hidden = false;
    projectCode.focus();
  } catch (error) {
    status.textContent = error.message;
  } finally {
    setPending(false);
  }
});

createForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (pending || !operatorKey) return;
  setPending(true);
  status.textContent = "";
  try {
    const project = await request(operatorKey, "POST", {
      code: projectCode.value,
    });
    showKey(project);
    createForm.reset();
    status.textContent = "Project created.";
    await refreshAfterMutation();
  } catch (error) {
    status.textContent = error.message;
  } finally {
    setPending(false);
  }
});

byId("refresh").addEventListener("click", async () => {
  if (pending || !operatorKey) return;
  setPending(true);
  status.textContent = "";
  try {
    renderProjects(await request(operatorKey, "GET"));
    status.textContent = "Project list updated.";
  } catch (error) {
    status.textContent = error.message;
  } finally {
    setPending(false);
  }
});

byId("copy").addEventListener("click", async () => {
  try {
    await navigator.clipboard.writeText(keyField.value);
    status.textContent = "Project key copied.";
  } catch {
    keyField.select();
    status.textContent = "The key is selected. Copy it with your keyboard.";
  }
});

byId("clear-key").addEventListener("click", () => {
  clearKey();
  projectCode.focus();
  status.textContent = "Project key dismissed.";
});

byId("lock").addEventListener("click", () => {
  operatorKey = "";
  clearKey();
  controls.hidden = true;
  unlockForm.hidden = false;
  byId("projects").replaceChildren();
  createForm.reset();
  status.textContent = "Console locked.";
  operatorField.focus();
});
