-- 若依单体版菜单：执行后刷新缓存即可在左侧看到「PDF 盖章」
-- 如果想挂到「工具」目录下，把 parent_id 的 0 改成对应目录的 menu_id 即可。
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
values ('PDF盖章', 0, 9, 'pdfseal', 'pdfseal/seal', '1', '0', 'C', '0', '0', 'pdfseal:seal:list', 'fa fa-file-text-o', 'admin', sysdate(), 'PDF 可视化盖章工具');
