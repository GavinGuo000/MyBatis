package com.minimybatis.session;

import com.minimybatis.executor.Executor;
import com.minimybatis.mapping.Configuration;
import com.minimybatis.mapping.MappedStatement;
import com.minimybatis.proxy.MapperProxy;

import java.lang.reflect.Proxy;
import java.util.List;

/**
 * SqlSession 默认实现
 * 
 * 【MyBatis 原理】
 * DefaultSqlSession 是 SqlSession 的默认实现，它：
 * - 持有 Configuration 和 Executor
 * - 将 selectOne/selectList 委托给 Executor 执行
 * - 通过动态代理创建 Mapper 接口的实现
 * 
 * 调用流程：
 * SqlSession.selectOne("UserMapper.selectById", 1)
 *   -> Configuration.getMappedStatement("UserMapper.selectById")
 *   -> Executor.query(ms, parameter)
 *   -> 返回结果
 */
public class DefaultSqlSession implements SqlSession {

    private final Configuration configuration;
    private final Executor executor;

    public DefaultSqlSession(Configuration configuration, Executor executor) {
        this.configuration = configuration;
        this.executor = executor;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T selectOne(String statement, Object parameter) {
        List<T> list = selectList(statement, parameter);
        if (list.size() == 1) {
            return list.get(0);
        } else if (list.size() > 1) {
            throw new RuntimeException(
                    "查询结果不唯一，期望 1 条，实际 " + list.size() + " 条。statement: " + statement);
        }
        return null;
    }

    @Override
    public <T> List<T> selectList(String statement, Object parameter) {
        MappedStatement ms = configuration.getMappedStatement(statement);
        return executor.query(ms, parameter);
    }

    @Override
    public int insert(String statement, Object parameter) {
        return update(statement, parameter);
    }

    @Override
    public int update(String statement, Object parameter) {
        MappedStatement ms = configuration.getMappedStatement(statement);
        return executor.update(ms, parameter);
    }

    @Override
    public int delete(String statement, Object parameter) {
        return update(statement, parameter);
    }

    /**
     * 获取 Mapper 代理对象
     * 
     * 【动态代理核心代码】
     * 1. 创建 MapperProxy（InvocationHandler）
     * 2. 使用 Proxy.newProxyInstance() 生成代理对象
     * 3. 代理对象实现 Mapper 接口的所有方法
     * 4. 调用任何方法都会转发到 MapperProxy.invoke()
     */
    @Override
    @SuppressWarnings("unchecked")
    public <T> T getMapper(Class<T> type) {
        // 检查 Mapper 是否已注册
        if (!configuration.hasMapper(type)) {
            throw new RuntimeException("Mapper 未注册: " + type.getName());
        }

        // 创建代理
        MapperProxy<T> mapperProxy = new MapperProxy<>(this, type);
        return (T) Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class[]{type},
                mapperProxy
        );
    }

    @Override
    public void close() {
        executor.close();
    }

    public Configuration getConfiguration() {
        return configuration;
    }
}
