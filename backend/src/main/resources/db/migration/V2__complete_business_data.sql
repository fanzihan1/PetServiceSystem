ALTER TABLE users
    ADD COLUMN address VARCHAR(255);

ALTER TABLE pets
    ADD COLUMN weight VARCHAR(30);

ALTER TABLE grooming_services
    ADD COLUMN category VARCHAR(80) NOT NULL DEFAULT '日常护理',
    ADD COLUMN color VARCHAR(20) NOT NULL DEFAULT '#8bbf9f',
    ADD COLUMN popular BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE appointments
    ADD COLUMN store_name VARCHAR(120) NOT NULL DEFAULT '滨江旗舰店',
    ADD COLUMN price DECIMAL(10, 2) NOT NULL DEFAULT 0;

CREATE TABLE stores (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL UNIQUE,
    address VARCHAR(255) NOT NULL,
    phone VARCHAR(30),
    distance VARCHAR(30),
    rating DECIMAL(2, 1),
    slots VARCHAR(50)
);

UPDATE grooming_services
SET name = '基础洗护',
    description = '温和洗浴、吹干、基础梳理与耳部清洁。',
    category = '日常护理',
    color = '#8bbf9f',
    popular = TRUE,
    duration_minutes = 60,
    price = 98.00
WHERE name = 'Bath & Brush';

UPDATE grooming_services
SET name = '精致造型',
    description = '根据毛发状态定制修剪，打造清爽精致造型。',
    category = '美容造型',
    color = '#e6a45c',
    popular = TRUE,
    duration_minutes = 90,
    price = 168.00
WHERE name = 'Full Groom';

UPDATE grooming_services
SET name = '基础修甲',
    description = '快速、温和地完成爪部修剪与基础护理。',
    category = '日常护理',
    color = '#8a9cc3',
    popular = FALSE,
    duration_minutes = 20,
    price = 58.00
WHERE name = 'Nail Trim';

INSERT INTO grooming_services (name, description, duration_minutes, price, active, category, color, popular)
SELECT '猫咪安心洗护', '低应激环境下完成洗护、剪甲和毛发护理。', 75, 138.00, TRUE, '猫咪护理', '#d18d91', TRUE
WHERE NOT EXISTS (SELECT 1 FROM grooming_services WHERE name = '猫咪安心洗护');

UPDATE users SET full_name = '林店长' WHERE email = 'admin@petservice.local' AND full_name = 'System Admin';
UPDATE users SET full_name = '周小满' WHERE email = 'user@petservice.local' AND full_name = 'Demo User';
UPDATE pets SET name = '豆豆', species = '狗狗', breed = '比熊', age_years = 3, weight = '6.8 kg',
    notes = '怕吹风机高档，喜欢鸡肉冻干'
WHERE name = 'Mochi' AND species = 'Dog';

INSERT INTO stores (name, address, phone, distance, rating, slots)
SELECT '滨江旗舰店', '滨江区江南大道 188 号', '0571-8888-2098', '1.2 km', 4.9, '今日余 6'
WHERE NOT EXISTS (SELECT 1 FROM stores WHERE name = '滨江旗舰店');

INSERT INTO stores (name, address, phone, distance, rating, slots)
SELECT '城西生活馆', '西湖区文三路 68 号', '0571-8888-2098', '3.8 km', 4.8, '今日余 3'
WHERE NOT EXISTS (SELECT 1 FROM stores WHERE name = '城西生活馆');

INSERT INTO stores (name, address, phone, distance, rating, slots)
SELECT '东站宠物空间', '上城区新塘路 555 号', '0571-8888-2098', '5.1 km', 4.7, '明日可约'
WHERE NOT EXISTS (SELECT 1 FROM stores WHERE name = '东站宠物空间');

UPDATE appointments a
JOIN grooming_services s ON s.id = a.service_id
SET a.price = s.price
WHERE a.price = 0;
