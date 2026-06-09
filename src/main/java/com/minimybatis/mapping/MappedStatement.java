package com.minimybatis.mapping;

/**
 * 映射语句（MappedStatement）
 * 
 * 【MyBatis 原理】
 * 每个 <select|insert|update|delete> 标签对应一个 MappedStatement，
 * 它是 MyBatis 的核心数据结构，保存了：
 * - SQL 语句
 * - SQL 类型（查询/更新）
 * - 返回类型
 * - 参数类型
 * - statement id（namespace + id）
 */
public class MappedStatement {

    /** 全局唯一标识，格式：namespace.id，如 com.example.UserMapper.selectById */
    private String id;

    /** SQL 语句 */
    private String sql;

    /** SQL 命令类型 */
    private SqlCommandType sqlCommandType;

    /** 返回类型的 Class 对象 */
    private Class<?> resultType;

    /** 参数类型的 Class 对象 */
    private Class<?> parameterType;

    public MappedStatement() {}

    public MappedStatement(String id, String sql, SqlCommandType sqlCommandType,
                           Class<?> resultType, Class<?> parameterType) {
        this.id = id;
        this.sql = sql;
        this.sqlCommandType = sqlCommandType;
        this.resultType = resultType;
        this.parameterType = parameterType;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSql() { return sql; }
    public void setSql(String sql) { this.sql = sql; }

    public SqlCommandType getSqlCommandType() { return sqlCommandType; }
    public void setSqlCommandType(SqlCommandType sqlCommandType) { this.sqlCommandType = sqlCommandType; }

    public Class<?> getResultType() { return resultType; }
    public void setResultType(Class<?> resultType) { this.resultType = resultType; }

    public Class<?> getParameterType() { return parameterType; }
    public void setParameterType(Class<?> parameterType) { this.parameterType = parameterType; }

    @Override
    public String toString() {
        return "MappedStatement{id='" + id + "', sql='" + sql + "', type=" + sqlCommandType + "}";
    }
}
