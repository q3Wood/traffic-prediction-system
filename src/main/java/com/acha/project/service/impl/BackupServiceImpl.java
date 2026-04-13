package com.acha.project.service.impl;

import com.acha.project.mapper.*;
import com.acha.project.model.entity.*;
import com.acha.project.service.BackupService;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.StringJoiner;

@Service
public class BackupServiceImpl implements BackupService {

    @Resource
    private UserMapper userMapper;

    @Resource
    private ProjectInfoMapper projectInfoMapper;

    @Resource
    private ProjectMemberMapper projectMemberMapper;

    @Resource
    private ProjectTaskMapper projectTaskMapper;

    @Resource
    private ProjectFundRecordMapper projectFundRecordMapper;

    @Resource
    private ProjectAchievementMapper projectAchievementMapper;

    private final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    @Override
    /**
     * 导出数据库备份SQL脚本
     * @return SQL备份脚本内容
     */
    public String exportSql() {
        StringBuilder sb = new StringBuilder();

        // 关闭外键检查，便于导入
        sb.append("SET FOREIGN_KEY_CHECKS=0;\n\n");

        // 导出顺序（按外键依赖简单考虑）
        exportTableWithDdl(sb, userMapper.selectList(null), com.acha.project.model.entity.User.class);
        exportTableWithDdl(sb, projectInfoMapper.selectList(null), ProjectInfo.class);
        exportTableWithDdl(sb, projectMemberMapper.selectList(null), com.acha.project.model.entity.ProjectMember.class);
        // 使用实体的 selectList 导出 task 表
        exportTableWithDdl(sb, projectTaskMapper.selectList(null), com.acha.project.model.entity.ProjectTask.class);
        exportTableWithDdl(sb, projectFundRecordMapper.selectList(null), com.acha.project.model.entity.ProjectFundRecord.class);
        exportTableWithDdl(sb, projectAchievementMapper.selectList(null), com.acha.project.model.entity.ProjectAchievement.class);
        // 尝试导出 sys_config（如果 Mapper 可用）
        try {
            SysConfigMapper scm = null;
            try {
                java.lang.reflect.Field f = this.getClass().getDeclaredField("sysConfigMapper");
                f.setAccessible(true);
                Object o = f.get(this);
                if (o instanceof SysConfigMapper) scm = (SysConfigMapper) o;
            } catch (NoSuchFieldException ignored) {}
            if (scm != null) exportTableWithDdl(sb, scm.selectList(null), com.acha.project.model.entity.SysConfig.class);
        } catch (Exception ignored) {}

        sb.append("\nSET FOREIGN_KEY_CHECKS=1;\n");
        return sb.toString();
    }

    // 包含 DDL 的导出：先写 DROP/CREATE，再写批量 INSERT
    private void exportTableWithDdl(StringBuilder sb, List<?> entities, Class<?> entityClass) {
        String tableName = resolveTableName(entityClass);
        if (tableName == null || tableName.isEmpty()) {
            tableName = camelToSnake(entityClass.getSimpleName());
        }

        // DROP TABLE
        sb.append("DROP TABLE IF EXISTS `").append(tableName).append("`;\n");

        // CREATE TABLE
        sb.append("CREATE TABLE `").append(tableName).append("` (\n");
        String pk = null;
        java.util.List<String> colDefs = new java.util.ArrayList<>();
        for (Field f : entityClass.getDeclaredFields()) {
            try {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                TableField tf = f.getAnnotation(TableField.class);
                if (tf != null && !tf.exist()) continue;
                String col = null;
                if (tf != null && tf.value() != null && !tf.value().isEmpty()) col = tf.value();
                if (f.isAnnotationPresent(TableId.class)) {
                    TableId tid = f.getAnnotation(TableId.class);
                    if (tid != null && tid.value() != null && !tid.value().isEmpty()) col = tid.value();
                    if (col == null) col = camelToSnake(f.getName());
                    pk = col;
                }
                if (col == null) col = camelToSnake(f.getName());
                String sqlType = javaTypeToSqlType(f.getType());
                colDefs.add("  `" + col + "` " + sqlType);
            } catch (Exception ignored) {}
        }
        if (colDefs.isEmpty()) {
            // fallback minimal
            sb.append("  `id` BIGINT NOT NULL\n");
        } else {
            sb.append(String.join(",\n", colDefs));
            if (pk != null) sb.append(",\n  PRIMARY KEY (`").append(pk).append("`)");
            sb.append('\n');
        }
        sb.append(") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;\n\n");

        // INSERTs: batch
        if (entities == null || entities.isEmpty()) {
            return;
        }
        // collect column order from entity fields
        java.util.List<Field> fields = new java.util.ArrayList<>();
        java.util.List<String> cols = new java.util.ArrayList<>();
        for (Field f : entityClass.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            TableField tf = f.getAnnotation(TableField.class);
            if (tf != null && !tf.exist()) continue;
            String col = null;
            if (tf != null && tf.value() != null && !tf.value().isEmpty()) col = tf.value();
            if (f.isAnnotationPresent(TableId.class)) {
                TableId tid = f.getAnnotation(TableId.class);
                if (tid != null && tid.value() != null && !tid.value().isEmpty()) col = tid.value();
            }
            if (col == null) col = camelToSnake(f.getName());
            fields.add(f);
            cols.add("`" + col + "`");
        }

        sb.append("INSERT INTO `").append(tableName).append("` (").append(String.join(", ", cols)).append(") VALUES\n");
        boolean firstRow = true;
        for (Object e : entities) {
            StringJoiner vals = new StringJoiner(", ");
            for (Field f : fields) {
                try {
                    f.setAccessible(true);
                    Object v = f.get(e);
                    vals.add(formatValue(v));
                } catch (Exception ex) {
                    vals.add("NULL");
                }
            }
            if (!firstRow) sb.append(",\n");
            sb.append("(").append(vals.toString()).append(")");
            firstRow = false;
        }
        sb.append(";\n\n");
    }

    private String resolveTableName(Class<?> cls) {
        TableName tn = cls.getAnnotation(TableName.class);
        if (tn != null && tn.value() != null && !tn.value().isEmpty()) return tn.value();
        return null;
    }

    private String javaTypeToSqlType(Class<?> t) {
        if (t == Long.class || t == long.class) return "BIGINT";
        if (t == Integer.class || t == int.class) return "INT";
        if (t == Short.class || t == short.class) return "SMALLINT";
        if (t == Boolean.class || t == boolean.class) return "TINYINT(1)";
        if (t == java.math.BigDecimal.class) return "DECIMAL(19,2)";
        if (t == Double.class || t == double.class) return "DOUBLE";
        if (t == Float.class || t == float.class) return "FLOAT";
        if (t == java.util.Date.class || t == java.sql.Timestamp.class) return "DATETIME";
        // default string
        return "VARCHAR(255)";
    }

    private String camelToSnake(String name) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i != 0) result.append('_');
                result.append(Character.toLowerCase(c));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    private String formatValue(Object v) {
        if (v == null) return "NULL";
        if (v instanceof String) {
            String s = (String) v;
            s = s.replace("'", "''");
            return "'" + s + "'";
        }
        if (v instanceof Date) {
            return "'" + sdf.format((Date) v) + "'";
        }
        if (v instanceof Boolean) {
            return ((Boolean) v) ? "1" : "0";
        }
        if (v instanceof Number || v instanceof BigDecimal) {
            return v.toString();
        }
        // 枚举或其它对象，转为字符串
        String s = String.valueOf(v);
        s = s.replace("'", "''");
        return "'" + s + "'";
    }
}
