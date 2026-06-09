package com.minimybatis;

// ===== 框架核心类导入 =====
import com.minimybatis.builder.XMLConfigBuilder;       // XML 配置解析器，负责解析 mybatis-config.xml
import com.minimybatis.demo.User;                       // 用户实体类（ORM 映射目标）
import com.minimybatis.demo.UserMapper;                 // 用户 Mapper 接口（无实现类，由动态代理生成）
import com.minimybatis.mapping.Configuration;           // 全局配置对象，存储数据源、MappedStatement 等
import com.minimybatis.session.SqlSession;               // SQL 会话接口，提供 selectOne/selectList/insert 等 API
import com.minimybatis.session.SqlSessionFactory;        // 会话工厂，用于创建 SqlSession
import com.minimybatis.session.DefaultSqlSessionFactory; // 会话工厂默认实现

// ===== JUnit 测试框架导入 =====
import org.junit.Before;  // 标记初始化方法，在每个 @Test 方法执行前自动调用
import org.junit.Test;     // 标记测试方法

import java.sql.Connection;  // JDBC 连接
import java.sql.Statement;   // JDBC 语句执行器
import java.util.List;

import static org.junit.Assert.*;  // 静态导入断言方法（assertEquals、assertNotNull 等）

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

    /** 全局会话工厂，在 setUp() 中初始化，供所有测试方法共用 */
    private SqlSessionFactory sqlSessionFactory;

    /**
     * 测试初始化方法（每个 @Test 执行前自动调用）
     *
     * 【执行流程】
     * 1. XMLConfigBuilder 解析 mybatis-config.xml
     *    -> 读取 <dataSource> 配置，创建数据库连接池
     *    -> 读取 <mappers> 配置，解析 UserMapper.xml 中的 SQL 语句
     *    -> 将每条 SQL 封装为 MappedStatement，注册到 Configuration 中
     * 2. 用 Configuration 创建 SqlSessionFactory（工厂模式）
     * 3. 初始化 H2 内存数据库的测试数据
     */
    @Before
    public void setUp() throws Exception {
        // ===== 第一步：解析配置 =====
        // XMLConfigBuilder 是配置解析的入口，类似于真实 MyBatis 中的 XMLConfigBuilder
        // 它通过 ClassLoader 从 classpath 加载 mybatis-config.xml 文件
        System.out.println("========== 1. 解析 XML 配置 ==========");
        XMLConfigBuilder builder = new XMLConfigBuilder();
        Configuration configuration = builder.parse(
                getClass().getClassLoader().getResourceAsStream("mybatis-config.xml")
        );

        // 打印已注册的 MappedStatement，验证 XML 解析是否正确
        // MappedStatement 是 MyBatis 对一条 SQL 语句的完整封装（包含 SQL、参数类型、返回类型等）
        // 其 id 格式为 "namespace.statementId"，如 "com.minimybatis.demo.UserMapper.selectById"
        System.out.println("已注册的 MappedStatement:");
        configuration.getMappedStatements().forEach((id, ms) ->
                System.out.println("  - " + id + " -> " + ms.getSql()));

        // ===== 第二步：创建 SqlSessionFactory =====
        // DefaultSqlSessionFactory 持有 Configuration 引用
        // 后续通过 openSession() 创建 SqlSession 时，会将 Configuration 传递给 SqlSession
        System.out.println("\n========== 2. 创建 SqlSessionFactory ==========");
        sqlSessionFactory = new DefaultSqlSessionFactory(configuration);

        // ===== 初始化测试数据（建表 + 插入） =====
        // 使用 H2 内存数据库，数据在 JVM 生命周期内有效
        initTestData(configuration);
    }

    /**
     * 初始化测试数据
     *
     * 【说明】
     * 绕过 MyBatis 框架，直接使用 JDBC 原生 API 建表和插入数据。
     * 这是因为初始化逻辑简单，不需要走完整的 MyBatis 流程。
     * 从 Configuration 中获取 DataSource，再获取 Connection 执行 DDL/DML。
     *
     * @param configuration 全局配置对象（包含 DataSource 数据源）
     */
    private void initTestData(Configuration configuration) throws Exception {
        // 从配置中获取数据源，再获取 JDBC 连接
        Connection conn = configuration.getDataSource().getConnection();
        Statement stmt = conn.createStatement();
        // CREATE TABLE IF NOT EXISTS：幂等建表，避免重复执行报错
        stmt.execute("CREATE TABLE IF NOT EXISTS users (id INT PRIMARY KEY, name VARCHAR(100), age INT)");
        stmt.execute("DELETE FROM users");  // 先清空表数据，保证每个测试用例数据独立
        // 插入 3 条测试数据，供后续查询、更新、删除测试使用
        stmt.execute("INSERT INTO users VALUES (1, '张三', 25)");
        stmt.execute("INSERT INTO users VALUES (2, '李四', 30)");
        stmt.execute("INSERT INTO users VALUES (3, '王五', 28)");
        // 关闭 Statement 和 Connection，释放 JDBC 资源
        stmt.close();
        conn.close();
        System.out.println("\n========== 测试数据已初始化 ==========\n");
    }

    /**
     * 测试：通过 Mapper 代理查询单条记录
     *
     * 【完整调用链路】
     * mapper.selectById(1)
     *   -> MapperProxy.invoke()           （JDK 动态代理拦截方法调用）
     *     -> 拼接 statementId = "com.minimybatis.demo.UserMapper.selectById"
     *     -> 判断方法名以 "select" 开头 -> 调用 sqlSession.selectOne()
     *       -> DefaultSqlSession.selectOne()
     *         -> Configuration.getMappedStatement(statementId) 获取 SQL 映射
     *         -> Executor.query()          （执行器执行 JDBC 查询）
     *           -> PreparedStatement 设置参数、执行 SQL
     *           -> ResultSet 结果集映射为 User 对象
     */
    @Test
    public void testSelectById() {
        System.out.println("========== 测试 selectById ==========");
        // 从工厂创建一个新的 SqlSession（每次操作应使用独立 Session，因为 SqlSession 非线程安全）
        SqlSession session = sqlSessionFactory.openSession();
        try {
            // 获取 Mapper 代理对象
            // 内部原理：Proxy.newProxyInstance() 创建 JDK 动态代理
            // 代理对象实现 UserMapper 接口，所有方法调用都被 MapperProxy.invoke() 拦截
            UserMapper mapper = session.getMapper(UserMapper.class);
            System.out.println("Mapper 代理类型: " + mapper.getClass().getName());

            // 调用 selectById(1)：
            // 参数 1 会被设置到 SQL 的 #{id} 占位符中
            // 返回的 User 对象由 Executor 从 ResultSet 自动映射而来
            User user = mapper.selectById(1);
            System.out.println("查询结果: " + user);

            // 断言：验证查询结果不为空，且字段值与插入的测试数据一致
            assertNotNull(user);
            assertEquals("张三", user.getName());
            assertEquals(Integer.valueOf(25), user.getAge());
        } finally {
            // 必须在 finally 中关闭 Session，防止连接泄漏
            session.close();
        }
    }

    /**
     * 测试：通过 Mapper 代理查询多条记录
     *
     * 【调用链路】
     * mapper.selectAll()
     *   -> MapperProxy.invoke()
     *     -> 检测返回类型为 List -> 调用 sqlSession.selectList()
     *       -> Executor.query() 执行 SQL，遍历 ResultSet 映射为 List<User>
     *
     * 【与 selectById 的区别】
     * MapperProxy 通过反射检测 method.getReturnType() 是否为 List 的子类，
     * 若是则调用 selectList()，否则调用 selectOne()。
     */
    @Test
    public void testSelectAll() {
        System.out.println("========== 测试 selectAll ==========");
        SqlSession session = sqlSessionFactory.openSession();
        try {
            UserMapper mapper = session.getMapper(UserMapper.class);
            // selectAll 无参数，MapperProxy 中 args 为空，parameter 为 null
            // SQL 为 "SELECT * FROM users"，不带 WHERE 条件
            List<User> users = mapper.selectAll();

            System.out.println("查询到 " + users.size() + " 条记录:");
            users.forEach(u -> System.out.println("  " + u));

            // 验证返回 3 条记录（与 initTestData 中插入的数据量一致）
            assertEquals(3, users.size());
        } finally {
            session.close();
        }
    }

    /**
     * 测试：插入数据
     *
     * 【调用链路】
     * mapper.insertUser(newUser)
     *   -> MapperProxy.invoke()
     *     -> 方法名以 "insert" 开头 -> 调用 sqlSession.insert()
     *       -> DefaultSqlSession.insert() -> Executor.update()
     *         -> PreparedStatement 设置 User 对象的各属性为 SQL 参数
     *         -> 执行 INSERT 语句，返回影响行数
     *
     * 【注意】
     * 本迷你框架未实现事务管理（无 commit/rollback），
     * H2 默认自动提交（autoCommit=true），所以插入立即生效。
     */
    @Test
    public void testInsert() {
        System.out.println("========== 测试 insertUser ==========");
        SqlSession session = sqlSessionFactory.openSession();
        try {
            UserMapper mapper = session.getMapper(UserMapper.class);

            // 构造待插入的 User 对象
            User newUser = new User(4, "赵六", 22);
            // insertUser 返回影响行数（JDBC executeUpdate 的返回值）
            int rows = mapper.insertUser(newUser);
            System.out.println("插入影响行数: " + rows);
            assertEquals(1, rows);

            // 通过查询验证插入是否成功（再次走 selectById 完整链路）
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
     *
     * 【调用链路】
     * mapper.updateUser(user)
     *   -> MapperProxy.invoke()
     *     -> 方法名以 "update" 开头 -> 调用 sqlSession.update()
     *       -> Executor.update() 执行 UPDATE 语句
     *
     * 【测试策略】
     * 将 id=1 的用户从 "张三/25岁" 更新为 "张三丰/100岁"，
     * 再通过 selectById(1) 查询验证更新结果。
     */
    @Test
    public void testUpdate() {
        System.out.println("========== 测试 updateUser ==========");
        SqlSession session = sqlSessionFactory.openSession();
        try {
            UserMapper mapper = session.getMapper(UserMapper.class);

            // 构造更新数据：将 id=1 的用户名改为 "张三丰"，年龄改为 100
            User user = new User(1, "张三丰", 100);
            int rows = mapper.updateUser(user);
            System.out.println("更新影响行数: " + rows);
            assertEquals(1, rows);

            // 查询更新后的记录，验证 name 和 age 均已变更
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
     *
     * 【调用链路】
     * mapper.deleteUser(3)
     *   -> MapperProxy.invoke()
     *     -> 方法名以 "delete" 开头 -> 调用 sqlSession.delete()
     *       -> Executor.update() 执行 DELETE 语句（delete 底层也走 update 方法）
     *
     * 【测试策略】
     * 删除 id=3 的用户（王五），再通过 selectById(3) 查询，应返回 null。
     */
    @Test
    public void testDelete() {
        System.out.println("========== 测试 deleteUser ==========");
        SqlSession session = sqlSessionFactory.openSession();
        try {
            UserMapper mapper = session.getMapper(UserMapper.class);

            // 删除 id=3 的记录（王五）
            int rows = mapper.deleteUser(3);
            System.out.println("删除影响行数: " + rows);
            assertEquals(1, rows);

            // 再次查询已删除的记录，selectOne 无结果时返回 null
            User deleted = mapper.selectById(3);
            System.out.println("验证删除结果（应为null）: " + deleted);
            assertNull(deleted);
        } finally {
            session.close();
        }
    }

    /**
     * 测试：直接使用 SqlSession API（不通过 Mapper 代理）
     *
     * 【说明】
     * 这是 MyBatis 的另一种使用方式——直接通过 statement id 调用，
     * 跳过了 Mapper 动态代理层，直接操作 SqlSession API。
     *
     * 【对比两种方式】
     * 方式一（Mapper 代理）：mapper.selectById(1)
     *   -> 编译期类型安全，IDE 可跳转，推荐方式
     * 方式二（直接 API）：session.selectOne("com.minimybatis.demo.UserMapper.selectById", 2)
     *   -> 需要手写 statement id 字符串，无类型检查，但更灵活
     *
     * 【调用链路】
     * session.selectOne(statementId, parameter)
     *   -> Configuration.getMappedStatement(statementId) 查找 SQL 映射
     *   -> Executor.query() 执行 JDBC 查询并映射结果
     */
    @Test
    public void testSqlSessionDirectApi() {
        System.out.println("========== 测试直接使用 SqlSession API ==========");
        SqlSession session = sqlSessionFactory.openSession();
        try {
            // 直接通过 statement id 调用，跳过 Mapper 代理层
            // statement id 必须与 UserMapper.xml 中 <select id="selectById"> 的全限定名一致
            User user = session.selectOne("com.minimybatis.demo.UserMapper.selectById", 2);
            System.out.println("直接 API 查询结果: " + user);

            // 验证查询到 id=2 的用户（李四）
            assertNotNull(user);
            assertEquals("李四", user.getName());
        } finally {
            session.close();
        }
    }
}
