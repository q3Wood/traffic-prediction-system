-- 删掉那个已经存在的“监控”
DROP TRIGGER IF EXISTS `trg_fund_approve_deduct_balance`;
-- 看看 project_fund_record 这张表到底被谁“监控”着
DELIMITER $$

CREATE TRIGGER trg_fund_approve_deduct_balance
AFTER UPDATE ON project_fund_record
FOR EACH ROW
BEGIN
    IF OLD.status = 0 AND NEW.status = 1 THEN

        -- 余额不足直接报错（关键）
        IF (SELECT balance FROM project_info WHERE id = NEW.project_id) < NEW.amount THEN
            SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = '余额不足';
        END IF;

        -- 扣钱
        UPDATE project_info
        SET balance = balance - NEW.amount
        WHERE id = NEW.project_id;

    END IF;
END$$

DELIMITER ;


-- 查看当前数据库所有的触发器
SHOW TRIGGERS;