package com.minimybatis.executor;

import com.minimybatis.mapping.MappedStatement;

import javax.sql.DataSource;
import java.lang.reflect.Field;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 简单 SQL 执行器实现
 * 
 * 【MyBatis 原理 - 核心执行流程】
 * 1. 获取数据库连接
 * 2. 解析 SQL 中的 #{param} 占位符，替换为 ? 
 * 3. 创建 PreparedStatement 并设置参数
 * 4. 执行 SQL
 * 5. 将 ResultSet 映射为 Java 对象（结果映射）
 * 6. 返回结果
 * 
 * 结果映射原理：
 * - 通过 ResultSetMetaData 获取列名
 * - 通过反射将列值设置到目标对象的对应字段
 * - 支持字段名与列名的驼峰/下划线映射
 */
public class SimpleExecutor implements Executor {

    private final DataSource dataSource;

    /** #{param} 占位符的正则表达式 */
    private static final Pattern PARAM_PATTERN = Pattern.compile("#\\{([^}]+)}");

    public SimpleExecutor(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> List<T> query(MappedStatement ms, Object parameter) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = dataSource.getConnection();

            // 1. 解析 SQL，将 #{param} 替换为 ?
            String sql = ms.getSql();
            List<String> paramNames = parseParamNames(sql);
            String parsedSql = parseSql(sql);

            System.out.println("[MiniMyBatis] 执行查询: " + parsedSql);

            // 2. 创建 PreparedStatement
            pstmt = conn.prepareStatement(parsedSql);

            // 3. 设置参数
            setParameters(pstmt, paramNames, parameter);

            // 4. 执行查询
            rs = pstmt.executeQuery();

            // 5. 结果映射
            return mapResults(rs, ms.getResultType());

        } catch (Exception e) {
            throw new RuntimeException("SQL 查询执行失败: " + ms.getId(), e);
        } finally {
            closeResources(rs, pstmt, conn);
        }
    }

    @Override
    public int update(MappedStatement ms, Object parameter) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = dataSource.getConnection();

            String sql = ms.getSql();
            List<String> paramNames = parseParamNames(sql);
            String parsedSql = parseSql(sql);

            System.out.println("[MiniMyBatis] 执行更新: " + parsedSql);

            pstmt = conn.prepareStatement(parsedSql);
            setParameters(pstmt, paramNames, parameter);

            int rows = pstmt.executeUpdate();
            System.out.println("[MiniMyBatis] 影响行数: " + rows);
            return rows;

        } catch (Exception e) {
            throw new RuntimeException("SQL 更新执行失败: " + ms.getId(), e);
        } finally {
            closeResources(null, pstmt, conn);
        }
    }

    @Override
    public void close() {
        // SimpleExecutor 无需特殊清理
    }

    // ======================== 参数处理 ========================

    /**
     * 解析 SQL 中的 #{paramName} 占位符，返回参数名列表
     * 例如："SELECT * FROM user WHERE id = #{id} AND name = #{name}"
     * 返回：["id", "name"]
     */
    private List<String> parseParamNames(String sql) {
        List<String> names = new ArrayList<>();
        Matcher matcher = PARAM_PATTERN.matcher(sql);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    /**
     * 将 SQL 中的 #{param} 替换为 JDBC 的 ? 占位符
     */
    private String parseSql(String sql) {
        return PARAM_PATTERN.matcher(sql).replaceAll("?");
    }

    /**
     * 设置 PreparedStatement 参数
     * 
     * 【参数映射原理】
     * - 如果参数是基本类型或 String，直接使用
     * - 如果参数是对象，通过反射获取对应字段值
     */
    private void setParameters(PreparedStatement pstmt, List<String> paramNames,
                                Object parameter) throws Exception {
        for (int i = 0; i < paramNames.size(); i++) {
            String paramName = paramNames.get(i);
            Object value = getParameterValue(parameter, paramName);
            pstmt.setObject(i + 1, value);
        }
    }

    /**
     * 从参数对象中提取指定字段的值
     * 
     * 支持：
     * - 基本类型直接返回
     * - 对象类型通过反射获取字段值
     */
    private Object getParameterValue(Object parameter, String paramName) throws Exception {
        if (parameter == null) return null;

        // 基本类型或 String 直接返回
        if (parameter instanceof String || parameter instanceof Number
                || parameter instanceof Boolean) {
            return parameter;
        }

        // 对象类型：通过反射获取字段值
        Field field = getFieldFromClass(parameter.getClass(), paramName);
        if (field != null) {
            field.setAccessible(true);
            return field.get(parameter);
        }

        throw new RuntimeException("无法获取参数值: " + paramName);
    }

    // ======================== 结果映射 ========================

    /**
     * 将 ResultSet 映射为 Java 对象列表
     * 
     * 【结果映射原理】
     * 1. 通过 ResultSetMetaData 获取列名和列数
     * 2. 为每一行数据创建目标对象实例
     * 3. 通过列名找到对象中对应的字段（支持下划线转驼峰）
     * 4. 通过反射设置字段值
     */
    @SuppressWarnings("unchecked")
    private <T> List<T> mapResults(ResultSet rs, Class<?> resultType) throws Exception {
        List<T> results = new ArrayList<>();
        if (resultType == null) return results;

        ResultSetMetaData metaData = rs.getMetaData();
        int columnCount = metaData.getColumnCount();

        while (rs.next()) {
            // 如果是基本类型，直接取第一列
            if (isPrimitiveType(resultType)) {
                results.add((T) rs.getObject(1));
                continue;
            }

            // 创建对象实例
            Object obj = resultType.getDeclaredConstructor().newInstance();

            // 遍历每一列，映射到对象字段
            for (int i = 1; i <= columnCount; i++) {
                String columnName = metaData.getColumnLabel(i);
                Object columnValue = rs.getObject(i);

                // H2 等数据库返回全大写列名（如 "ID"），需转为小写再匹配 Java 字段
                String normalizedColumnName = columnName.toLowerCase();

                // 将下划线命名转为驼峰命名：user_name -> userName
                String fieldName = underlineToCamel(normalizedColumnName);

                Field field = getFieldFromClass(resultType, fieldName);
                if (field != null) {
                    field.setAccessible(true);
                    field.set(obj, columnValue);
                }
            }
            results.add((T) obj);
        }
        return results;
    }

    /**
     * 下划线命名转驼峰命名
     * 例如：user_name -> userName, create_time -> createTime
     */
    private String underlineToCamel(String name) {
        StringBuilder sb = new StringBuilder();
        boolean upperNext = false;
        for (char c : name.toCharArray()) {
            if (c == '_') {
                upperNext = true;
            } else {
                sb.append(upperNext ? Character.toUpperCase(c) : c);
                upperNext = false;
            }
        }
        return sb.toString();
    }

    /**
     * 从类及其父类中获取字段（支持继承）
     */
    private Field getFieldFromClass(Class<?> clazz, String fieldName) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    private boolean isPrimitiveType(Class<?> type) {
        return type == String.class || type == Integer.class || type == Long.class
                || type == Double.class || type == Float.class || type == Boolean.class
                || type.isPrimitive();
    }

    private void closeResources(ResultSet rs, Statement stmt, Connection conn) {
        try { if (rs != null) rs.close(); } catch (SQLException ignored) {}
        try { if (stmt != null) stmt.close(); } catch (SQLException ignored) {}
        try { if (conn != null) conn.close(); } catch (SQLException ignored) {}
    }
}
