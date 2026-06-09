package com.minimybatis.session;

import com.minimybatis.executor.Executor;
import com.minimybatis.executor.SimpleExecutor;
import com.minimybatis.mapping.Configuration;

/**
 * SqlSessionFactory 默认实现
 * 
 * 【MyBatis 原理】
 * 每次 openSession() 都会创建新的 Executor 和 SqlSession，
 * 这就是为什么 MyBatis 默认是非自动提交模式。
 * 
 * 构建流程（完整版本）：
 * InputStream -> XMLConfigBuilder.parse() -> Configuration
 * Configuration -> SqlSessionFactoryBuilder.build() -> SqlSessionFactory
 */
public class DefaultSqlSessionFactory implements SqlSessionFactory {

    private final Configuration configuration;

    public DefaultSqlSessionFactory(Configuration configuration) {
        this.configuration = configuration;
    }

    @Override
    public SqlSession openSession() {
        // 创建执行器（每次创建新的，对应非缓存模式）
        Executor executor = new SimpleExecutor(configuration.getDataSource());
        // 创建 SqlSession
        return new DefaultSqlSession(configuration, executor);
    }
}
