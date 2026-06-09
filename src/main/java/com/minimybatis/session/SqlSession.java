package com.minimybatis.session;

import java.util.List;

/**
 * SQL 会话接口
 * 
 * 【MyBatis 原理】
 * SqlSession 是 MyBatis 对外提供的核心 API，所有数据库操作都通过它完成。
 * 
 * 使用方式：
 * 1. 直接调用 selectOne / selectList / insert / update / delete
 * 2. 通过 getMapper() 获取 Mapper 接口的代理对象
 * 
 * SqlSession 不是线程安全的，每次请求应该创建新的 SqlSession。
 */
public interface SqlSession {

    /**
     * 查询单条记录
     * @param statement MappedStatement 的 id
     * @param parameter 参数
     * @param <T> 返回类型
     */
    <T> T selectOne(String statement, Object parameter);

    /**
     * 查询多条记录
     */
    <T> List<T> selectList(String statement, Object parameter);

    /**
     * 插入操作
     * @return 影响行数
     */
    int insert(String statement, Object parameter);

    /**
     * 更新操作
     */
    int update(String statement, Object parameter);

    /**
     * 删除操作
     */
    int delete(String statement, Object parameter);

    /**
     * 获取 Mapper 接口的代理对象
     * 
     * 【核心原理 - 动态代理】
     * 这是 MyBatis 最核心的设计，通过 JDK 动态代理生成 Mapper 接口的实现：
     * - 用户只需定义接口和 XML 映射
     * - MyBatis 自动生成代理对象
     * - 调用代理方法时，自动找到对应的 SQL 并执行
     */
    <T> T getMapper(Class<T> type);

    /**
     * 关闭会话
     */
    void close();
}
