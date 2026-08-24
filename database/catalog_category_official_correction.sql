-- 正式分類主檔補齊與錯置代碼隔離。請在分類去重完成後執行，可重複執行。

INSERT INTO product_categories(category_code,category_name,category_level,parent_id,active) VALUES
 ('A001','巧克力',1,NULL,TRUE),('A002','生產包材',1,NULL,TRUE),
 ('A003','清潔用品',1,NULL,TRUE),('A004','生產原料',1,NULL,TRUE),
 ('A005','耗材',1,NULL,TRUE),('A006','食品原料',1,NULL,TRUE),
 ('A007','設備用品',1,NULL,TRUE),('A008','其他',1,NULL,TRUE)
ON DUPLICATE KEY UPDATE category_name=VALUES(category_name),active=TRUE;

INSERT INTO product_categories(category_code,category_name,category_level,parent_id,active) VALUES
 ('A101','停用',2,NULL,FALSE),('B001','可可粉',2,NULL,TRUE),
 ('B002','白巧克力',2,NULL,TRUE),('B003','黑巧克力',2,NULL,TRUE),
 ('B004','液態',2,NULL,TRUE),('B005','固態',2,NULL,TRUE),
 ('B006','海綿類',2,NULL,TRUE),('B007','高脂',2,NULL,TRUE),
 ('B008','中脂',2,NULL,TRUE),('B009','衣物',2,NULL,TRUE),
 ('B010','手套類',2,NULL,TRUE),('B011','清潔用品',2,NULL,TRUE),
 ('B012','堅果類',2,NULL,TRUE),('B013','茶類',2,NULL,TRUE),
 ('B014','包材類',2,NULL,TRUE),('B015','設備類',2,NULL,TRUE),
 ('B016','其他',2,NULL,TRUE)
ON DUPLICATE KEY UPDATE category_name=VALUES(category_name),active=VALUES(active);

INSERT INTO product_categories(category_code,category_name,category_level,parent_id,active) VALUES
 ('C001','國產',3,NULL,TRUE),('C002','進口',3,NULL,TRUE)
ON DUPLICATE KEY UPDATE category_name=VALUES(category_name),active=TRUE;

-- 中分類中不屬於正式清單的代碼不刪除，以免舊商品外鍵中斷；改為停用並明確標記。
UPDATE product_categories
SET active=FALSE,
    category_name=CONCAT('⚠ 原始資料錯置（',category_code,'）')
WHERE category_level=2
  AND category_code NOT IN
      ('A101','B001','B002','B003','B004','B005','B006','B007','B008',
       'B009','B010','B011','B012','B013','B014','B015','B016');

-- 含錯置或停用分類的組合不可再供新增商品選擇。
UPDATE catalog_category_paths path
JOIN product_categories one_value ON one_value.id=path.level_one_id
JOIN product_categories two_value ON two_value.id=path.level_two_id
JOIN product_categories three_value ON three_value.id=path.level_three_id
SET path.active=FALSE
WHERE one_value.active=FALSE OR two_value.active=FALSE OR three_value.active=FALSE;
