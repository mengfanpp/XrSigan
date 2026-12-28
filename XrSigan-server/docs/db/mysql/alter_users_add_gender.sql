-- users 表增加性别（0 女，1 男）
ALTER TABLE users ADD COLUMN gender TINYINT NULL COMMENT '性别：0女，1男' AFTER phone;
