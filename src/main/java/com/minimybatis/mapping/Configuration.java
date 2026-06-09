package com.minimybatis.mapping;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

/**
 * 全局配置类（Configuration）
 * 
 * 【MyBatis 原理】
 * Configuration 是 MyBatis 的核心配置容器，保存：
 * - 数据源信息
 * - 所有 MappedStatement（以 id 为 key 的 Map）
 * - 所有 Mapper 接口的注册信息
 * 
 * 在真实 MyBatis 中，Configuration 还保存 typeAliases、plugins、settings 等。
 */
public class Configuration {

    /** 数据源 */
    private DataSource dataSource;

    /** 
     * 所有 MappedStatement 的注册表
     * key = "namespace.id"，如 "com.example.UserMapper.selectById"
     */
    private final Map<String, MappedStatement> mappedStatements = new HashMap<>();

    /**
     * 已注册的 Mapper 接口集合
     * key = Mapper 接口的 Class 对象
     */
    private final Map<Class<?>, String> mapperRegistry = new HashMap<>();

    public DataSource getDataSource() { return dataSource; }
    public void setDataSource(DataSource dataSource) { this.dataSource = dataSource; }

    public void addMappedStatement(String id, MappedStatement ms) {
        if (mappedStatements.containsKey(id)) {
            throw new RuntimeException("Duplicate MappedStatement: " + id);
        }
        mappedStatements.put(id, ms);
    }

    public MappedStatement getMappedStatement(String id) {
        MappedStatement ms = mappedStatements.get(id);
        if (ms == null) {
            throw new RuntimeException("No MappedStatement found for id: " + id);
        }
        return ms;
    }

    public boolean hasMappedStatement(String id) {
        return mappedStatements.containsKey(id);
    }

    /**
     * 注册 Mapper 接口，关联其 namespace
     */
    public void addMapper(Class<?> mapperInterface, String namespace) {
        mapperRegistry.put(mapperInterface, namespace);
    }

    public String getMapperNamespace(Class<?> mapperInterface) {
        return mapperRegistry.get(mapperInterface);
    }

    public boolean hasMapper(Class<?> mapperInterface) {
        return mapperRegistry.containsKey(mapperInterface);
    }

    public Map<String, MappedStatement> getMappedStatements() { return mappedStatements; }
}
