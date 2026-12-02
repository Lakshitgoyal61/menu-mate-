# Menu Mate (core Java + JDBC + MySQL)

A QR code restaurant ordering system built only with **core Java, JDBC, MySQL, HTML, CSS and JavaScript**.
No framework: Java's built-in web server (`com.sun.net.httpserver`) answers the browser.

## How to run

1. Open **database.sql** in MySQL Workbench and run it (lightning button). This creates the `menumate` database.
2. Open **config.properties** and write your MySQL password in `db.password=`.
3. Double-click **run.bat**. It compiles the code with `javac` and opens http://localhost:8081.

| Staff login          | Password    | Screen  |
|----------------------|-------------|---------|
| luckygoyal@gmail.com | lucky123    | Manager |
| geetansh@gmail.com   | geetansh123 | Waiter  |
| shreshth@gmail.com   | shreshth123 | Kitchen |

## Where everything is

```
menu-mate-java/
├── database.sql        DATABASE: all CREATE TABLE + INSERT (open in MySQL Workbench)
├── config.properties   MySQL login, port, web address
├── run.bat             compile + run
├── lib/                mysql-connector-j (JDBC driver), core-3.5.3 (QR codes)
├── src/                BACKEND (Java)
│   ├── Main.java          starts the web server, sends each request to the right class
│   ├── GuestApi.java      guest requests: menu, place order, my orders, bill, pay
│   ├── StaffApi.java      login/logout, kitchen queue, waiter
│   ├── AdminApi.java      edit menu, table QR codes
│   ├── Database.java      opens the JDBC connection
│   ├── MenuDao.java       SQL for menu_item
│   ├── TableDao.java      SQL for dining_table
│   ├── OrderDao.java      SQL for orders + order_item (transaction, optimistic locking)
│   ├── StaffDao.java      SQL for staff (login, SHA-256 password hash)
│   ├── MenuItem, DiningTable, Order, OrderItem   one class per table row
│   ├── Kitchen.java       priority score + PriorityQueue
│   ├── Bill.java          GST, service charge, exact split
│   ├── QrCode.java        draws the QR picture
│   ├── Http.java          read forms, send JSON, send files
│   ├── Config.java        reads environment variables, .env, then config.properties
│   └── AppException.java  error with an HTTP status code
└── web/                FRONTEND (HTML + CSS + JavaScript)
    ├── index.html      home page (tables + menu)
    ├── menu.html       guest menu + cart (cart kept in localStorage)
    ├── orders.html     guest order tracking (refreshes every 5 s)
    ├── bill.html       bill and split
    ├── login.html      staff login
    ├── kitchen.html    kitchen queue
    ├── waiter.html     ready orders
    ├── admin.html      edit menu + QR codes
    ├── style.css       design
    └── app.js          shared JavaScript (fetch helpers)
```

## How one request travels

Guest clicks **Place order** → `menu.html` JavaScript calls `fetch('/api/guest/order')`
→ `Main.java` → `GuestApi.placeOrder()` → `OrderDao.placeOrder()` runs the SQL `INSERT INTO orders` and `INSERT INTO order_item`
in one transaction (commit / rollback) → MySQL → JSON answer back to the page.

## Viva points

- **JDBC:** `DriverManager.getConnection`, `PreparedStatement` with `?` (stops SQL injection), `ResultSet`, try-with-resources.
- **Transaction:** `setAutoCommit(false)`, `commit()`, `rollback()` in `OrderDao.placeOrder`.
- **Optimistic locking:** `UPDATE orders ... WHERE id = ? AND version = ?`; 0 rows changed means someone else was faster.
- **Kitchen priority:** `score = 2 × minutes waiting + 15 if VIP + (30 − prep minutes)`, sorted with `java.util.PriorityQueue`.
- **Exact bill split:** money in paise with `BigDecimal`: 287.50 ÷ 3 = 95.84 + 95.83 + 95.83.
- **Security:** passwords stored as SHA-256 hashes; a session cookie remembers who logged in; each role can open only its own pages.
- **Threads:** the server uses a pool of 10 threads, so many phones can order at the same time.
