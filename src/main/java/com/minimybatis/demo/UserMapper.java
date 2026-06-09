package com.minimybatis.demo;

import java.util.List;

/**
 * 用户 Mapper 接口
 * 
 * 【MyBatis 原理】
 * Mapper 接口只需定义方法，不需要实现类！
 * MyBatis 通过动态代理自动生成实现。
 * 
 * 规则：
 * - 接口全限定名 = XML 中的 namespace
 * - 方法名 = XML 中的 statement id
 * - 方法参数 = SQL 中的 #{param} 参数
 * - 返回类型 = resultType 指定的类型
 */
public interface UserMapper {

    /** 根据 ID 查询用户 */
    User selectById(Integer id);

    /** 查询所有用户 */
    List<User> selectAll();

    /** 插入用户 */
    int insertUser(User user);

    /** 更新用户 */
    int updateUser(User user);

    /** 删除用户 */
    int deleteUser(Integer id);
}
