-- ============================================================
-- V6: Full-Stack Platform Upgrade
-- - Store operational metadata (business hours, groomer capacity, manager, active flag, description)
-- - Pet detailed profile fields (age_months, gender, sterilized)
-- - Appointment full lifecycle, groomer care report, and customer 5-star review system
-- - AI chat message TEXT capacity expansion
-- - Composite performance indexes & idempotent service catalog enrichment
-- ============================================================

ALTER TABLE stores
    ADD COLUMN business_hours VARCHAR(40) NOT NULL DEFAULT '09:00-19:00',
    ADD COLUMN capacity INT NOT NULL DEFAULT 3,
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN manager_name VARCHAR(80),
    ADD COLUMN description VARCHAR(500);

UPDATE stores
SET business_hours = '09:00-19:00',
    capacity = 4,
    active = TRUE,
    phone = '0571-8888-2098',
    manager_name = '林知夏',
    description = '配备独立猫咪低应激洗护舱、恒温静音烘干房与全景透明观察窗，支持全品类洗护造型。'
WHERE name = '滨江旗舰店';

UPDATE stores
SET business_hours = '09:00-19:00',
    capacity = 3,
    active = TRUE,
    phone = '0571-8765-3312',
    manager_name = '许清禾',
    description = '社区友好型绿植护理空间，主打草本精油SPA与老年犬猫温柔慢节奏洗护专席。'
WHERE name = '城西生活馆';

UPDATE stores
SET business_hours = '09:00-19:00',
    capacity = 3,
    active = TRUE,
    phone = '0571-8602-7790',
    manager_name = '王砚礼',
    description = '毗邻枢纽交通，设有宽敞主宠休息区、独立消毒操作台与小型宠轻柔护理专区。'
WHERE name = '东站宠物空间';

ALTER TABLE pets
    ADD COLUMN age_months INT,
    ADD COLUMN gender VARCHAR(20),
    ADD COLUMN sterilized BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE pets
SET gender = '弟弟',
    sterilized = TRUE,
    age_months = 4
WHERE name = '豆豆' AND gender IS NULL;

UPDATE pets
SET gender = '妹妹',
    sterilized = TRUE,
    age_months = 2
WHERE name = '年糕' AND gender IS NULL;

ALTER TABLE appointments
    ADD COLUMN groomer_note VARCHAR(500),
    ADD COLUMN rating INT,
    ADD COLUMN review_comment VARCHAR(500),
    ADD COLUMN reviewed_at TIMESTAMP NULL;

CREATE INDEX idx_appt_store_status_sched ON appointments(store_name, status, scheduled_at);
CREATE INDEX idx_appt_user_sched ON appointments(user_id, scheduled_at);

ALTER TABLE ai_chat_messages
    MODIFY COLUMN content TEXT NOT NULL;

-- Idempotently ensure complete grooming service catalog on both upgraded and fresh databases
INSERT INTO grooming_services (name, description, duration_minutes, price, active, category, color, popular)
SELECT '基础洗护', '温和氨基酸香波洗浴、恒温柔风吹干、全身毛发梳理与耳道基础清洁。', 60, 98.00, TRUE, '日常护理', '#1f715b', TRUE
WHERE NOT EXISTS (SELECT 1 FROM grooming_services WHERE name = '基础洗护');

INSERT INTO grooming_services (name, description, duration_minutes, price, active, category, color, popular)
SELECT '精致造型', '根据犬种骨相与毛发状态定制全身手剪造型，含基础洗护、修甲与清耳。', 90, 168.00, TRUE, '美容造型', '#d99429', TRUE
WHERE NOT EXISTS (SELECT 1 FROM grooming_services WHERE name = '精致造型');

INSERT INTO grooming_services (name, description, duration_minutes, price, active, category, color, popular)
SELECT '基础修甲', '快速、温和完成指甲修剪磨圆、脚底毛修整与肉垫滋润护理。', 25, 58.00, TRUE, '日常护理', '#5c88b5', FALSE
WHERE NOT EXISTS (SELECT 1 FROM grooming_services WHERE name = '基础修甲');

INSERT INTO grooming_services (name, description, duration_minutes, price, active, category, color, popular)
SELECT '猫咪安心洗护', '独立低应激猫房费洛蒙安抚，完成无麻醉温和洗护、剪甲与去浮毛护理。', 75, 138.00, TRUE, '猫咪护理', '#d47479', TRUE
WHERE NOT EXISTS (SELECT 1 FROM grooming_services WHERE name = '猫咪安心洗护');

INSERT INTO grooming_services (name, description, duration_minutes, price, active, category, color, popular)
SELECT '草本精油SPA奢护', '天然植物精油微泡按摩浴，深层舒缓敏感肌、亮泽被毛并持久留香。', 75, 198.00, TRUE, 'SPA奢护', '#2a9d8f', TRUE
WHERE NOT EXISTS (SELECT 1 FROM grooming_services WHERE name = '草本精油SPA奢护');

INSERT INTO grooming_services (name, description, duration_minutes, price, active, category, color, popular)
SELECT '洁齿护爪清爽套餐', '植物酵素口腔抑菌清洁搭配足底修毛、甲缘精修与乳木果肉垫养护。', 35, 78.00, TRUE, '专项护理', '#6d9886', FALSE
WHERE NOT EXISTS (SELECT 1 FROM grooming_services WHERE name = '洁齿护爪清爽套餐');
