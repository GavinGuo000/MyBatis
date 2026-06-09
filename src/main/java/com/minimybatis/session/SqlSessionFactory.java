package com.minimybatis.session;

/**
 * SqlSession 工厂接口
 * 
 * 【MyBatis 原理】
 * 工厂模式：通过 SqlSessionFactory 创建 SqlSession。
 * 通常在应用启动时创建一次，整个应用生命周期复用。
 */
public interface SqlSessionFactory {

    /**
     * 创建一个新的 SqlSession
     */
    SqlSession openSession();
}
