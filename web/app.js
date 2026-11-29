// Helpers used by every page. The pages talk to the Java backend with fetch().

// GET request that returns JSON. Throws an Error with the server's message if something is wrong.
async function getJson(url) {
    const response = await fetch(url);
    const data = await response.json();
    if (response.status === 401) {   // not logged in (staff pages only)
        location.href = '/login.html';
    }
    if (!response.ok) throw new Error(data.error || 'Something went wrong');
    return data;
}

// POST a form (key=value&key=value) and get JSON back.
async function postForm(url, values) {
    const response = await fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: new URLSearchParams(values)
    });
    const data = await response.json();
    if (!response.ok) throw new Error(data.error || 'Something went wrong');
    return data;
}

// Makes text safe to put inside HTML (so a guest name like <script> cannot run).
function esc(text) {
    return String(text).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

function rupees(amount) {
    return '₹' + Number(amount).toFixed(2);
}

function showMessage(text, isError) {
    const box = document.getElementById('message');
    box.textContent = text;
    box.className = isError ? 'msg error' : 'msg ok';
}

// ?table=xxxx from the address bar (the code inside the QR code)
function tableToken() {
    return new URLSearchParams(location.search).get('table');
}

// { "Starters": [dish, dish], "Desserts": [...] }
function groupByCategory(items) {
    const groups = {};
    for (const item of items) {
        if (!groups[item.category]) groups[item.category] = [];
        groups[item.category].push(item);
    }
    return groups;
}

// Top bar for guest pages
async function guestTopBar() {
    const token = tableToken();
    const table = await getJson('/api/guest/table?token=' + encodeURIComponent(token));
    const t = encodeURIComponent(token);
    document.getElementById('topbar').innerHTML = `
        <div class="container">
            <span class="brand">Menu Mate <span class="badge-table">Table ${table.number}</span></span>
            <nav>
                <a href="/menu.html?table=${t}">Menu</a>
                <a href="/orders.html?table=${t}">My orders</a>
                <a href="/bill.html?table=${t}">Bill</a>
            </nav>
        </div>`;
    return table;
}

// Top bar for staff pages (links depend on the role)
async function staffTopBar() {
    const me = await getJson('/api/staff/me');
    let links = '';
    if (me.role === 'KITCHEN' || me.role === 'ADMIN') links += '<a href="/kitchen.html">Kitchen</a>';
    if (me.role === 'WAITER' || me.role === 'ADMIN') links += '<a href="/waiter.html">Waiter</a>';
    if (me.role === 'ADMIN') links += '<a href="/admin.html">Admin</a>';
    document.getElementById('topbar').innerHTML = `
        <div class="container">
            <span class="brand">Menu Mate</span>
            <nav>${links}<button onclick="logout()">Log out</button></nav>
        </div>`;
    return me;
}

async function logout() {
    await postForm('/api/staff/logout', {});
    location.href = '/';
}
