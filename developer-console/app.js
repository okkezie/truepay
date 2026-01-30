// API base URL
const API_BASE = 'http://localhost:8081';

// Store JWT token
let jwtToken = localStorage.getItem('jwtToken') || '';

// DOM elements
const appsBtn = document.getElementById('appsBtn');
const logsBtn = document.getElementById('logsBtn');
const appsSection = document.getElementById('appsSection');
const logsSection = document.getElementById('logsSection');
const appsList = document.getElementById('appsList');
const logsTableBody = document.getElementById('logsTableBody');
const pagination = document.getElementById('pagination');
const filterLogsBtn = document.getElementById('filterLogsBtn');
const startDateInput = document.getElementById('startDate');
const endDateInput = document.getElementById('endDate');
const appForm = document.getElementById('appForm');
const appNameInput = document.getElementById('appName');
const permissionsContainer = document.getElementById('permissionsContainer');
const addPermissionBtn = document.getElementById('addPermissionBtn');
const saveAppBtn = document.getElementById('saveAppBtn');

// Current state
let currentView = 'apps';
let editingApp = null;
let currentPage = 0;

// Event listeners
appsBtn.addEventListener('click', () => switchView('apps'));
logsBtn.addEventListener('click', () => switchView('logs'));
filterLogsBtn.addEventListener('click', loadLogs);
addPermissionBtn.addEventListener('click', addPermissionField);
saveAppBtn.addEventListener('click', saveApp);

// Initialize
document.addEventListener('DOMContentLoaded', () => {
    if (!jwtToken) {
        // For demo, assume token is set or prompt for login
        alert('Please set JWT token in localStorage as "jwtToken"');
    }
    loadApps();
});

// Switch view
function switchView(view) {
    currentView = view;
    if (view === 'apps') {
        appsSection.classList.remove('d-none');
        logsSection.classList.add('d-none');
        appsBtn.classList.remove('btn-secondary');
        appsBtn.classList.add('btn-primary');
        logsBtn.classList.remove('btn-primary');
        logsBtn.classList.add('btn-secondary');
    } else {
        appsSection.classList.add('d-none');
        logsSection.classList.remove('d-none');
        logsBtn.classList.remove('btn-secondary');
        logsBtn.classList.add('btn-primary');
        appsBtn.classList.remove('btn-primary');
        appsBtn.classList.add('btn-secondary');
        loadLogs();
    }
}

// API helper
async function apiCall(url, options = {}) {
    const headers = {
        'Content-Type': 'application/json',
        ...options.headers
    };
    if (jwtToken) {
        headers.Authorization = `Bearer ${jwtToken}`;
    }
    const response = await fetch(`${API_BASE}${url}`, {
        ...options,
        headers
    });
    if (!response.ok) {
        throw new Error(`HTTP ${response.status}: ${response.statusText}`);
    }
    return response.json();
}

// Load apps
async function loadApps() {
    try {
        const data = await apiCall('/api/v1/developer/client-apps');
        renderApps(data.data);
    } catch (error) {
        alert('Failed to load apps: ' + error.message);
    }
}

// Render apps
function renderApps(apps) {
    appsList.innerHTML = '';
    apps.forEach(app => {
        const col = document.createElement('div');
        col.className = 'col-md-6 mb-3';
        col.innerHTML = `
            <div class="card">
                <div class="card-body">
                    <h5 class="card-title">${app.name}</h5>
                    <p class="card-text">Secret: ${app.secret}</p>
                    <p class="card-text">Permissions: ${app.permissions ? app.permissions.join(', ') : 'None'}</p>
                    <button class="btn btn-sm btn-outline-primary me-2" onclick="editApp('${app.id}')">Edit</button>
                    <button class="btn btn-sm btn-outline-danger" onclick="deleteApp('${app.id}')">Delete</button>
                </div>
            </div>
        `;
        appsList.appendChild(col);
    });
}

// Edit app
function editApp(id) {
    // Find app (in real app, fetch by ID)
    // For simplicity, assume we have the data
    alert('Edit not fully implemented without full data. Use create for now.');
}

// Delete app
async function deleteApp(id) {
    if (confirm('Are you sure?')) {
        try {
            await apiCall(`/api/v1/developer/client-apps/${id}`, { method: 'DELETE' });
            loadApps();
        } catch (error) {
            alert('Failed to delete app: ' + error.message);
        }
    }
}

// Add permission field
function addPermissionField() {
    const input = document.createElement('input');
    input.type = 'text';
    input.className = 'form-control mb-2 permission-input';
    input.placeholder = 'Permission';
    permissionsContainer.appendChild(input);
}

// Save app
async function saveApp() {
    const name = appNameInput.value;
    const permissions = Array.from(document.querySelectorAll('.permission-input'))
        .map(input => input.value.trim())
        .filter(val => val);

    if (!name) {
        alert('Name is required');
        return;
    }

    try {
        const data = { name, permissions };
        if (editingApp) {
            await apiCall(`/api/v1/developer/client-apps/${editingApp}`, {
                method: 'PUT',
                body: JSON.stringify(data)
            });
        } else {
            await apiCall('/api/v1/developer/client-apps', {
                method: 'POST',
                body: JSON.stringify(data)
            });
        }
        bootstrap.Modal.getInstance(document.getElementById('createAppModal')).hide();
        appForm.reset();
        permissionsContainer.innerHTML = '<input type="text" class="form-control mb-2 permission-input" placeholder="Permission">';
        editingApp = null;
        loadApps();
    } catch (error) {
        alert('Failed to save app: ' + error.message);
    }
}

// Load logs
async function loadLogs() {
    try {
        const params = new URLSearchParams({
            page: currentPage,
            size: 20
        });
        if (startDateInput.value) params.append('startDate', startDateInput.value);
        if (endDateInput.value) params.append('endDate', endDateInput.value);

        const data = await apiCall(`/api/v1/developer/logs?${params}`);
        renderLogs(data.content);
        renderPagination(data.page);
    } catch (error) {
        alert('Failed to load logs: ' + error.message);
    }
}

// Render logs
function renderLogs(logs) {
    logsTableBody.innerHTML = '';
    logs.forEach(log => {
        const row = document.createElement('tr');
        row.innerHTML = `
            <td>${log.requestMethod}</td>
            <td>${log.requestUri}</td>
            <td>${log.responseStatus}</td>
            <td>${log.duration}</td>
            <td>${new Date(log.timestamp).toLocaleString()}</td>
        `;
        logsTableBody.appendChild(row);
    });
}

// Render pagination
function renderPagination(pageData) {
    pagination.innerHTML = '';
    if (pageData.first) {
        const li = document.createElement('li');
        li.className = 'page-item disabled';
        li.innerHTML = '<span class="page-link">Previous</span>';
        pagination.appendChild(li);
    } else {
        const li = document.createElement('li');
        li.className = 'page-item';
        li.innerHTML = '<a class="page-link" href="#" onclick="changePage(' + (pageData.number - 1) + ')">Previous</a>';
        pagination.appendChild(li);
    }

    for (let i = 0; i < pageData.totalPages; i++) {
        const li = document.createElement('li');
        li.className = `page-item ${i === pageData.number ? 'active' : ''}`;
        li.innerHTML = `<a class="page-link" href="#" onclick="changePage(${i})">${i + 1}</a>`;
        pagination.appendChild(li);
    }

    if (pageData.last) {
        const li = document.createElement('li');
        li.className = 'page-item disabled';
        li.innerHTML = '<span class="page-link">Next</span>';
        pagination.appendChild(li);
    } else {
        const li = document.createElement('li');
        li.className = 'page-item';
        li.innerHTML = '<a class="page-link" href="#" onclick="changePage(' + (pageData.number + 1) + ')">Next</a>';
        pagination.appendChild(li);
    }
}

// Change page
function changePage(page) {
    currentPage = page;
    loadLogs();
}