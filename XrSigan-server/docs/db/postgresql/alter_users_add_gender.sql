-- users 表增加性别（0 女，1 男）
ALTER TABLE users ADD COLUMN gender INTEGER NULL;
COMMENT ON COLUMN users.gender IS '性别：0女，1男';
