-- ==========================================================
-- 表名：sys_config (系统参数表)
-- 作用：供超级管理员动态配置系统参数（如：成果类型下拉框数据、系统名称等）。
-- 约束设计：
-- 1. 主码：id
-- 2. 唯一约束：config_key (参数键名必须唯一)
-- ==========================================================
-- ==========================================================
-- 表名：sys_config (系统参数与字典表)
-- 作用：统一管理系统的一对一全局参数，以及一对多的下拉框分组选项。
-- ==========================================================
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `config_key` VARCHAR(50) NOT NULL COMMENT '参数键名/分组标识(如: fund_type 或 achievement_type)',
  `config_label` VARCHAR(100) NOT NULL COMMENT '前端显示文本(如: 差旅费 或 学术论文)',
  `config_value` VARCHAR(500) NOT NULL COMMENT '具体的参数值或代码(如: travel 或 paper)',
  `sort_order` INT DEFAULT 0 COMMENT '排序号(数字越小越靠前)',
  `status` TINYINT DEFAULT 1 COMMENT '状态: 1-正常, 0-停用',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  INDEX `idx_config_key` (`config_key`) -- 核心优化：提升后端根据 key 查列表的性能
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置与字典表';


INSERT INTO `sys_config` (`config_key`, `config_label`, `config_value`, `sort_order`) VALUES 
('fund_type', '差旅交通费', 'travel', 1),
('fund_type', '设备与耗材费', 'equipment', 2),
('fund_type', '会议与出版费', 'meeting', 3),
('fund_type', '专家咨询费', 'consult', 4),
('fund_type', '劳务费', 'labor', 5),
('fund_type', '其他直接费用', 'other', 99);

INSERT INTO `sys_config` (`config_key`, `config_label`, `config_value`, `sort_order`) VALUES 
('achievement_type', '学术论文', 'paper', 1),
('achievement_type', '发明专利', 'patent', 2),
('achievement_type', '软件著作权', 'software', 3),
('achievement_type', '科技奖项', 'award', 4),
('achievement_type', '研究报告', 'report', 5),
('achievement_type', '其他成果', 'other', 99);

INSERT INTO `sys_config` (`config_key`, `config_label`, `config_value`, `sort_order`) VALUES 
('achievement_quality', 'A类成果 (国家级/顶级期刊/国际专利等)', 'A', 1),
('achievement_quality', 'B类成果 (省部级/核心期刊/国内发明等)', 'B', 2),
('achievement_quality', 'C类成果 (市厅级/普通期刊/软著等)', 'C', 3),
('achievement_quality', 'D类成果 (校级及其他)', 'D', 4);