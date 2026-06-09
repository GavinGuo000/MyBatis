package com.minimybatis.executor;

import com.minimybatis.mapping.MappedStatement;

import java.util.List;

/**
 * SQL 执行器接口
 * 
 * 【MyBatis 原理】
 * Executor 是 MyBatis 的核心执行层，负责实际的 SQL 执行。
 * MyBatis 中有多种 Executor 实现：
 * - SimpleExecutor：简单执行器，每次执行创建新 Statement
 * - ReuseExecutor：复用 Statement
 * - BatchExecutor：批量执行
 * 
 * 还有 CachingExecutor 装饰器实现二级缓存。
 */
public interface Executor {

    /**
     * 执行查询
     * @param ms 映射语句
     * @param parameter 参数
     * @param <T> 返回类型
     * @return 查询结果列表
     */
    <T> List<T> query(MappedStatement ms, Object parameter);

    /**
     * 执行更新（insert/update/delete）
     * @param ms 映射语句
     * @param parameter 参数
     * @return 影响行数
     */
    int update(MappedStatement ms, Object parameter);

    /**
     * 关闭执行器，释放资源
     */
    void close();
}
