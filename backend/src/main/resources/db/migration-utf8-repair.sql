USE aidaogou;
SET NAMES utf8mb4;

-- 修复曾被错误按 latin1 导入的 UTF-8 中文。只处理含典型双重编码字节序列的
-- CHAR/VARCHAR/TEXT 列，正常 UTF-8 内容和 JSON/二进制数据不会被改动。
DROP PROCEDURE IF EXISTS repair_utf8_mojibake;
DELIMITER $$
CREATE PROCEDURE repair_utf8_mojibake()
BEGIN
  DECLARE done BOOLEAN DEFAULT FALSE;
  DECLARE table_name_value VARCHAR(64);
  DECLARE column_name_value VARCHAR(64);
  DECLARE column_cursor CURSOR FOR
    SELECT table_name, column_name
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND data_type IN ('char', 'varchar', 'text', 'mediumtext', 'longtext');
  DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = TRUE;

  OPEN column_cursor;
  repair_loop: LOOP
    FETCH column_cursor INTO table_name_value, column_name_value;
    IF done THEN
      LEAVE repair_loop;
    END IF;
    SET @repair_sql = CONCAT(
      'UPDATE `', table_name_value, '` SET `', column_name_value,
      '` = CONVERT(BINARY CONVERT(`', column_name_value,
      '` USING latin1) USING utf8mb4) WHERE HEX(`', column_name_value,
      "`) REGEXP 'C3(A[0-9A-F]|B[0-9A-F])C2' AND CONVERT(BINARY CONVERT(`",
      column_name_value, '` USING latin1) USING utf8mb4) IS NOT NULL'
    );
    PREPARE repair_statement FROM @repair_sql;
    EXECUTE repair_statement;
    DEALLOCATE PREPARE repair_statement;
  END LOOP;
  CLOSE column_cursor;
END$$
DELIMITER ;
CALL repair_utf8_mojibake();
DROP PROCEDURE repair_utf8_mojibake;
