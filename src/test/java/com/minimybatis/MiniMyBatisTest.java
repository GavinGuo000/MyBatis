package com.minimybatis;

import com.minimybatis.builder.XMLConfigBuilder;
import com.minimybatis.demo.User;
import com.minimybatis.demo.UserMapper;
import com.minimybatis.mapping.Configuration;
import com.minimybatis.session.SqlSession;
import com.minimybatis.session.SqlSessionFactory;
import com.minimybatis.session.DefaultSqlSessionFactory;
import org.junit.Before;
import org.junit.Test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Mini MyBatis 集成测试
 * 
 * 【完整运行流程演示】
 * 1. 解析 XML 配置 -> Configuration
 * 2. 创建 SqlSessionFactory
 * 3. openSession() 获取 SqlSession
 * 4. getMapper() 获取 Mapper 代理对象
 * 5. 调用 Mapper 方法 -> 动态代理 -> SQL 执行 -> 结果映射
 */
public class MiniMyBatisTest {

    private SqlSessionFactory sqlSessionFactory;

    @Before
    public void setUp() throws Exception {
        // ===== 第一步：解析配置 =====
        System.out.println("========== 1. 解析 XML 配置 ==========");
        XMLConfigBuilder builder = new XMLConfigBuilder();
        Configuration configuration = builder.parse(
                getClass().getClassLoader().getResourceAsStream("mybatis-config.xml")
        );

        // 打印已注册的 MappedStatement
        System.out.println("已注册的 MappedStatement:");
        configuration.getMappedStatements().forEach((id, ms) ->
                System.out.println("  - " + id + " -> " + ms.getSql()));

        // ===== 第二步：创建 SqlSessionFactory =====
        System.out.println("\n========== 2. 创建 SqlSessionFactory ==========");
        sqlSessionFactory = new DefaultSqlSessionFactory(configuration);

        // ===== 初始化测试数据（建表 + 插入） =====
        initTestData(configuration);
    }

    private void initTestData(Configuration configuration) throws Exception {
        Connection conn = configuration.getDataSource().getConnection();
        Statement stmt = conn.createStatement();
        stmt.execute("CREATE TABLE IF NOT EXISTS users (id INT PRIMARY KEY, name VARCHAR(100), age INT)");
        stmt.execute("DELETE FROM users");  // 清空
        stmt.execute("INSERT INTO users VALUES (1, '张三', 25)");
        stmt.execute("INSERT INTO users VALUES (2, '李四', 30)");
        stmt.execute("INSERT INTO users VALUES (3, '王五', 28)");
        stmt.close();
        conn.close();
        System.out.println("\n========== 测试数据已初始化 ==========\n");
    }

    /**
     * 测试：通过 Mapper 代理查询单条记录
     */
    @Test
    public void testSelectById() {
        System.out.println("========== 测试 selectById ==========");
        SqlSession session = sqlSessionFactory.openSession();
        try {
            // 获取 Mapper 代理对象（动态代理）
            UserMapper mapper = session.getMapper(UserMapper.class);
            System.out.println("Mapper 代理类型: " + mapper.getClass().getName());

            // 调用方法 -> MapperProxy.invoke() -> SqlSession.selectOne() -> Executor.query()
            User user = mapper.selectById(1);
            System.out.println("查询结果: " + user);

            assertNotNull(user);
            assertEquals("张三", user.getName());
            assertEquals(Integer.valueOf(25), user.getAge());
        } finally {
            session.close();
        }
    }

    /**
     * 测试：通过 Mapper 代理查询多条记录
     */
    @Test
    public void testSelectAll() {
        System.out.println("========== 测试 selectAll ==========");
        SqlSession session = sqlSessionFactory.openSession();
        try {
            UserMapper mapper = session.getMapper(UserMapper.class);
            List<User> users = mapper.selectAll();

            System.out.println("查询到 " + users.size() + " 条记录:");
            users.forEach(u -> System.out.println("  " + u));

            assertEquals(3, users.size());
        } finally {
            session.close();
        }
    }

    /**
     * 测试：插入数据
     */
    @Test
    public void testInsert() {
        System.out.println("========== 测试 insertUser ==========");
        SqlSession session = sqlSessionFactory.openSession();
        try {
            UserMapper mapper = session.getMapper(UserMapper.class);

            User newUser = new User(4, "赵六", 22);
            int rows = mapper.insertUser(newUser);
            System.out.println("插入影响行数: " + rows);
            assertEquals(1, rows);

            // 验证插入成功
            User inserted = mapper.selectById(4);
            System.out.println("验证插入结果: " + inserted);
            assertNotNull(inserted);
            assertEquals("赵六", inserted.getName());
        } finally {
            session.close();
        }
    }

    /**
     * 测试：更新数据
     */
    @Test
    public void testUpdate() {
        System.out.println("========== 测试 updateUser ==========");
        SqlSession session = sqlSessionFactory.openSession();
        try {
            UserMapper mapper = session.getMapper(UserMapper.class);

            User user = new User(1, "张三丰", 100);
            int rows = mapper.updateUser(user);
            System.out.println("更新影响行数: " + rows);
            assertEquals(1, rows);

            // 验证更新成功
            User updated = mapper.selectById(1);
            System.out.println("验证更新结果: " + updated);
            assertEquals("张三丰", updated.getName());
            assertEquals(Integer.valueOf(100), updated.getAge());
        } finally {
            session.close();
        }
    }

    /**
     * 测试：删除数据
     */
    @Test
    public void testDelete() {
        System.out.println("========== 测试 deleteUser ==========");
        SqlSession session = sqlSessionFactory.openSession();
        try {
            UserMapper mapper = session.getMapper(UserMapper.class);

            int rows = mapper.deleteUser(3);
            System.out.println("删除影响行数: " + rows);
            assertEquals(1, rows);

            // 验证删除成功
            User deleted = mapper.selectById(3);
            System.out.println("验证删除结果（应为null）: " + deleted);
            assertNull(deleted);
        } finally {
            session.close();
        }
    }

    /**
     * 测试：直接使用 SqlSession API（不通过 Mapper 代理）
     */
    @Test
    public void testSqlSessionDirectApi() {
        System.out.println("========== 测试直接使用 SqlSession API ==========");
        SqlSession session = sqlSessionFactory.openSession();
        try {
            // 直接通过 statement id 调用
            User user = session.selectOne("com.minimybatis.demo.UserMapper.selectById", 2);
            System.out.println("直接 API 查询结果: " + user);

            assertNotNull(user);
            assertEquals("李四", user.getName());
        } finally {
            session.close();
        }
    }
}
