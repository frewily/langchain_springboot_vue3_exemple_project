-- 插入管理员用户 (密码: admin123)
INSERT INTO sys_user (username, password, nickname, email, phone, avatar, status) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt', '超级管理员', 'admin@example.com', '13800138000', 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png', 1),
('user', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt', '普通用户', 'user@example.com', '13800138001', 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png', 1);

-- 插入角色
INSERT INTO sys_role (role_name, role_code, description, status) VALUES
('超级管理员', 'ADMIN', '系统超级管理员，拥有所有权限', 1),
('普通用户', 'USER', '普通用户，拥有基本权限', 1);

-- 用户角色关联
INSERT INTO sys_user_role (user_id, role_id) VALUES
(1, 1),
(2, 2);

-- 插入菜单
INSERT INTO sys_menu (parent_id, menu_name, path, component, icon, sort_order, menu_type, visible, status) VALUES
(0, '首页', '/dashboard', 'dashboard/index', 'HomeFilled', 1, 2, 1, 1),
(0, '系统管理', '/system', '', 'Setting', 2, 1, 1, 1),
(2, '用户管理', '/system/user', 'system/user/index', 'User', 1, 2, 1, 1),
(2, '角色管理', '/system/role', 'system/role/index', 'UserFilled', 2, 2, 1, 1),
(2, '菜单管理', '/system/menu', 'system/menu/index', 'Menu', 3, 2, 1, 1);
