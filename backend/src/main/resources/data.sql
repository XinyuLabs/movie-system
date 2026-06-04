-- 密码都是 123456 的 BCrypt 加密结果
INSERT OR IGNORE INTO user (username, password, nickname, role, create_time, update_time)
VALUES 
('admin', '$2a$10$aHZVIlMmuj1jFFZqN8bbLOnjG8Isb0iTQ/EeJJA421NrfrojBFrhq', '管理员', 'ADMIN', datetime('now','localtime'), datetime('now','localtime')),
('user', '$2a$10$aHZVIlMmuj1jFFZqN8bbLOnjG8Isb0iTQ/EeJJA421NrfrojBFrhq', '测试用户', 'USER', datetime('now','localtime'), datetime('now','localtime'));