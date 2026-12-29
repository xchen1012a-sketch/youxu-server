-- MySQL 8 存量库，串行执行。按业务键补缺，保留已有名称、排序和停用状态。
START TRANSACTION;

INSERT INTO system_dict_type (name, type, status)
SELECT seed.name, seed.type, 0
FROM (
    SELECT '菜单类型' AS name, 'system_menu_type' AS type
    UNION ALL SELECT '数据权限范围', 'system_data_scope'
) seed
WHERE NOT EXISTS (
    SELECT 1 FROM system_dict_type t WHERE t.type = seed.type AND t.deleted = 0
);

INSERT INTO system_dict_data (sort, label, `value`, dict_type, status, color_type, css_class)
SELECT seed.sort, seed.label, seed.val, seed.dict_type, 0, '', ''
FROM (
    SELECT 1 AS sort, '目录' AS label, '1' AS val, 'system_menu_type' AS dict_type
    UNION ALL SELECT 2, '菜单', '2', 'system_menu_type'
    UNION ALL SELECT 3, '按钮', '3', 'system_menu_type'
    UNION ALL SELECT 1, '全部数据权限', '1', 'system_data_scope'
    UNION ALL SELECT 2, '指定部门数据权限', '2', 'system_data_scope'
    UNION ALL SELECT 3, '本部门数据权限', '3', 'system_data_scope'
    UNION ALL SELECT 4, '本部门及下级部门数据权限', '4', 'system_data_scope'
    UNION ALL SELECT 5, '仅本人数据权限', '5', 'system_data_scope'
) seed
WHERE NOT EXISTS (
    SELECT 1 FROM system_dict_data d
    WHERE d.dict_type = seed.dict_type AND d.`value` = seed.val AND d.deleted = 0
);

COMMIT;
