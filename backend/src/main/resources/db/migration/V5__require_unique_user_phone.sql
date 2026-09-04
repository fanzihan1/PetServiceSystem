UPDATE users
SET phone = CONCAT('130', LPAD(id, 8, '0'))
WHERE phone IS NULL OR TRIM(phone) = '';

UPDATE users duplicate_user
JOIN users first_user
  ON duplicate_user.phone = first_user.phone
 AND duplicate_user.id > first_user.id
SET duplicate_user.phone = CONCAT('130', LPAD(duplicate_user.id, 8, '0'));

ALTER TABLE users
    MODIFY COLUMN phone VARCHAR(20) NOT NULL;

CREATE UNIQUE INDEX uk_users_phone ON users(phone);
