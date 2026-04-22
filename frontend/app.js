const API = "http://localhost:8080/api";

const productsEl = document.getElementById("products");
const cartEl = document.getElementById("cart");
const cartTotalEl = document.getElementById("cartTotal");
const ordersEl = document.getElementById("orders");
const messageEl = document.getElementById("message");

async function request(path, options = {}) {
    const res = await fetch(`${API}${path}`, {
        headers: { "Content-Type": "application/json" },
        ...options
    });
    const data = await res.json();
    if (!res.ok) throw new Error(data.error || "请求失败");
    return data;
}

function money(v) {
    return `￥${v.toFixed(2)}`;
}

async function loadProducts() {
    const products = await request("/products");
    productsEl.innerHTML = products.map(p => `
        <div class="card">
            <h3>${p.name}</h3>
            <p>${p.description}</p>
            <p>价格: ${money(p.price)}</p>
            <p>库存: ${p.stock}</p>
            <button onclick="addToCart(${p.id})">加入购物车</button>
        </div>
    `).join("");
}

async function loadCart() {
    const cart = await request("/cart");
    if (cart.length === 0) {
        cartEl.innerHTML = "<p>购物车为空</p>";
        cartTotalEl.textContent = "合计: ￥0.00";
        return;
    }
    let total = 0;
    cartEl.innerHTML = cart.map(item => {
        const line = item.product.price * item.quantity;
        total += line;
        return `
            <div class="card">
                <strong>${item.product.name}</strong> x ${item.quantity}
                <p>${money(line)}</p>
                <button class="danger" onclick="removeFromCart(${item.product.id})">删除</button>
            </div>
        `;
    }).join("");
    cartTotalEl.textContent = `合计: ${money(total)}`;
}

async function loadOrders() {
    const orders = await request("/orders");
    if (orders.length === 0) {
        ordersEl.innerHTML = "<p>暂无订单</p>";
        return;
    }
    ordersEl.innerHTML = orders.map(order => `
        <div class="card">
            <h4>订单号 #${order.id}</h4>
            <p>收货人: ${order.customerName}</p>
            <p>地址: ${order.address}</p>
            <p>金额: ${money(order.totalAmount)}</p>
            <small>时间: ${order.createdAt.replace("T", " ")}</small>
        </div>
    `).join("");
}

async function addToCart(productId) {
    try {
        await request("/cart", {
            method: "POST",
            body: JSON.stringify({ productId, quantity: 1 })
        });
        await Promise.all([loadCart(), loadProducts()]);
    } catch (e) {
        messageEl.textContent = e.message;
    }
}

async function removeFromCart(productId) {
    await request(`/cart/${productId}`, { method: "DELETE" });
    await loadCart();
}

document.getElementById("clearCartBtn").addEventListener("click", async () => {
    await request("/cart", { method: "DELETE" });
    await loadCart();
});

document.getElementById("checkoutForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    messageEl.textContent = "";
    const customerName = document.getElementById("customerName").value.trim();
    const address = document.getElementById("address").value.trim();
    try {
        const order = await request("/checkout", {
            method: "POST",
            body: JSON.stringify({ customerName, address })
        });
        messageEl.textContent = `下单成功，订单号: #${order.id}`;
        e.target.reset();
        await Promise.all([loadCart(), loadOrders(), loadProducts()]);
    } catch (err) {
        messageEl.textContent = err.message;
    }
});

window.addToCart = addToCart;
window.removeFromCart = removeFromCart;

Promise.all([loadProducts(), loadCart(), loadOrders()]);
