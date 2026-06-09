package com.minimybatis.proxy;

import com.minimybatis.mapping.SqlCommandType;
import com.minimybatis.session.SqlSession;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;

/**
 * Mapper 接口的动态代理处理器
 * 
 * 【MyBatis 原理 - 动态代理（最核心部分）】
 * 
 * 这是 MyBatis 最精妙的设计！用户只需定义 Mapper 接口，不需要写实现类。
 * MyBatis 通过 JDK 动态代理自动生成代理对象，代理逻辑如下：
 * 
 * 当调用 userMapper.selectById(1) 时：
 * 1. 进入 MapperProxy.invoke() 方法
 * 2. 根据方法名生成 statement id：namespace + "." + methodName
 *    例如：com.example.UserMapper.selectById
 * 3. 根据方法的返回类型判断是查询还是更新操作
 * 4. 调用 sqlSession.selectOne() 或 sqlSession.update() 执行实际 SQL
 * 5. 返回结果
 * 
 * 这就是为什么 Mapper 接口的方法名必须与 XML 中的 id 一致！
 */
public class MapperProxy<T> implements InvocationHandler {

    private final SqlSession sqlSession;
    private final Class<T> mapperInterface;

    public MapperProxy(SqlSession sqlSession, Class<T> mapperInterface) {
        this.sqlSession = sqlSession;
        this.mapperInterface = mapperInterface;
    }

    /**
     * 代理方法调用的核心逻辑
     * 
     * @param proxy 代理对象
     * @param method 被调用的方法
     * @param args 方法参数
     */
    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        // Object 方法直接执行（如 toString、equals）
        if (Object.class.equals(method.getDeclaringClass())) {
            return method.invoke(this, args);
        }

        // 获取参数（取第一个参数，简化处理）
        Object parameter = (args != null && args.length > 0) ? args[0] : null;

        // 生成 statement id = "接口全限定名.方法名"
        String statementId = mapperInterface.getName() + "." + method.getName();

        System.out.println("[MiniMyBatis] 调用 Mapper 方法: " + statementId
                + "，参数: " + parameter);

        // 根据返回类型判断操作类型
        Class<?> returnType = method.getReturnType();

        // 如果返回类型是 List，执行 selectList
        if (java.util.List.class.isAssignableFrom(returnType)) {
            return sqlSession.selectList(statementId, parameter);
        }

        // 如果方法名以 select/find/get/query 开头，执行 selectOne
        String methodName = method.getName().toLowerCase();
        if (methodName.startsWith("select") || methodName.startsWith("find")
                || methodName.startsWith("get") || methodName.startsWith("query")) {
            return sqlSession.selectOne(statementId, parameter);
        }

        // 如果方法名以 insert 开头，执行 insert
        if (methodName.startsWith("insert")) {
            return sqlSession.insert(statementId, parameter);
        }

        // 如果方法名以 update 开头，执行 update
        if (methodName.startsWith("update")) {
            return sqlSession.update(statementId, parameter);
        }

        // 如果方法名以 delete 开头，执行 delete
        if (methodName.startsWith("delete")) {
            return sqlSession.delete(statementId, parameter);
        }

        // 默认当作查询处理
        return sqlSession.selectOne(statementId, parameter);
    }
}
