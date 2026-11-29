-- =====================================================================
--  Menu Mate - database
--  Open this file in MySQL Workbench and run it (lightning button).
--  It creates the "menumate" database, its 5 tables and the demo data.
--  Running it again resets everything to the demo data.
-- =====================================================================

DROP DATABASE IF EXISTS menumate;
CREATE DATABASE menumate;
USE menumate;

-- Staff who can log in. Passwords are stored as SHA-256 hashes, never as plain text.
CREATE TABLE staff (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    email         VARCHAR(100) NOT NULL UNIQUE,
    password_hash CHAR(64)     NOT NULL,
    role          VARCHAR(20)  NOT NULL          -- ADMIN, KITCHEN or WAITER
);

-- Dishes on the menu.
CREATE TABLE menu_item (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(100)  NOT NULL,
    category     VARCHAR(50)   NOT NULL,
    price        DECIMAL(10,2) NOT NULL,
    prep_minutes INT           NOT NULL,         -- how long the kitchen needs
    available    BOOLEAN       NOT NULL DEFAULT TRUE
);

-- Restaurant tables. qr_token is the secret code inside each table's QR code.
CREATE TABLE dining_table (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    table_number INT         NOT NULL UNIQUE,
    vip          BOOLEAN     NOT NULL DEFAULT FALSE,
    qr_token     VARCHAR(20) NOT NULL UNIQUE
);

-- One order placed from a table.
-- status goes PLACED -> PREPARING -> READY -> SERVED -> PAID
-- version is used for optimistic locking (see OrderDao.changeStatus)
CREATE TABLE orders (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    table_id   INT         NOT NULL,
    guest_name VARCHAR(50) NOT NULL,
    status     VARCHAR(20) NOT NULL DEFAULT 'PLACED',
    created_at DATETIME    NOT NULL,
    version    INT         NOT NULL DEFAULT 0,
    FOREIGN KEY (table_id) REFERENCES dining_table(id)
);

-- The dishes inside an order. price is copied at order time.
CREATE TABLE order_item (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    order_id     INT           NOT NULL,
    menu_item_id INT           NOT NULL,
    quantity     INT           NOT NULL,
    price        DECIMAL(10,2) NOT NULL,
    FOREIGN KEY (order_id)     REFERENCES orders(id),
    FOREIGN KEY (menu_item_id) REFERENCES menu_item(id)
);

-- ---------------------------------------------------------------- demo data

-- passwords: lucky123, geetansh123, shreshth123 (SHA-256 hashes)
INSERT INTO staff (email, password_hash, role) VALUES
('luckygoyal@gmail.com', '4760283fb359d1b37c7f5154d665b477c44219e0206be9dd1cc5c3f06fda2f27', 'ADMIN'),
('geetansh@gmail.com',   'b62b4e2e79341725a775422935313cc03d11631663f3eaf3b75eb2ae88c7fabb', 'KITCHEN'),
('shreshth@gmail.com',   '161920c961a2f9d1f5c34076b7ad95086356e1f85fc36a1a22ebd996514ce8f0', 'WAITER');

INSERT INTO dining_table (table_number, vip, qr_token) VALUES
(1,  FALSE, 'k3x9p2m7'),
(2,  FALSE, 'q8w2e5r1'),
(3,  FALSE, 'z4n7b1v6'),
(4,  FALSE, 'h2j5l8c3'),
(5,  FALSE, 'u9y3t6r4'),
(6,  FALSE, 'm1n4b7v2'),
(7,  FALSE, 'p5o8i2u6'),
(8,  FALSE, 'a3s6d9f1'),
(9,  TRUE,  'g7h1j4k8'),
(10, TRUE,  'x2c5v8b4');

INSERT INTO menu_item (name, category, price, prep_minutes, available) VALUES
('Paneer Tikka',         'Starters',      260, 15, TRUE),
('Hara Bhara Kabab',     'Starters',      200, 12, TRUE),
('Veg Spring Rolls',     'Starters',      180, 10, TRUE),
('Samosa (2 pcs)',       'Starters',       80,  6, TRUE),
('Aloo Tikki Chaat',     'Starters',      110,  8, TRUE),
('French Fries',         'Starters',      140,  8, TRUE),
('Chilli Mushroom',      'Starters',      220, 12, FALSE),
('Paneer Butter Masala', 'Main Course',   320, 20, TRUE),
('Dal Makhani',          'Main Course',   260, 18, TRUE),
('Kadai Paneer',         'Main Course',   300, 18, TRUE),
('Malai Kofta',          'Main Course',   290, 20, TRUE),
('Chole Bhature',        'Main Course',   220, 15, TRUE),
('Veg Biryani',          'Main Course',   280, 25, TRUE),
('Butter Naan',          'Breads & Rice',  60,  5, TRUE),
('Tandoori Roti',        'Breads & Rice',  30,  4, TRUE),
('Garlic Naan',          'Breads & Rice',  70,  5, TRUE),
('Jeera Rice',           'Breads & Rice', 150, 10, TRUE),
('Gulab Jamun (2 pcs)',  'Desserts',      110,  3, TRUE),
('Rasmalai (2 pcs)',     'Desserts',      140,  3, TRUE),
('Gajar Halwa',          'Desserts',      130,  5, TRUE),
('Masala Chai',          'Beverages',      50,  4, TRUE),
('Filter Coffee',        'Beverages',      70,  4, TRUE),
('Mango Lassi',          'Beverages',     120,  3, TRUE),
('Fresh Lime Soda',      'Beverages',      90,  3, TRUE),
('Coca-Cola',            'Beverages',      60,  1, TRUE);

-- Useful queries to look at the data:
-- SELECT * FROM menu_item;
-- SELECT * FROM orders;
-- SELECT o.id, t.table_number, o.guest_name, o.status, m.name, oi.quantity, oi.price
--   FROM orders o
--   JOIN dining_table t ON t.id = o.table_id
--   JOIN order_item oi  ON oi.order_id = o.id
--   JOIN menu_item m    ON m.id = oi.menu_item_id;
