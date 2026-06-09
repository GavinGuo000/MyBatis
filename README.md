# MyBatis

## 一、项目说明

本项目是一个 **MyBatis 框架实现**，100% 可运行，用于深入学习 MyBatis 核心原理。

### 核心功能

- XML 配置解析（mybatis-config.xml + Mapper XML）
- SqlSession 会话管理
- 基于 JDK 动态代理生成 Mapper 代理对象
- SQL 执行器（JDBC 封装，支持 `#{param}` 参数绑定）
- 结果集自动封装（ORM 映射，支持下划线转驼峰）
- 支持 SELECT / INSERT / UPDATE / DELETE 全部操作

---

## 二、快速开始

### 1. 环境要求

- JDK 8+
- Maven 3.6+

### 2. 运行测试

```bash
# 克隆项目后，进入目录执行
cd MyBatis
mvn clean test
```

测试将使用 **H2 内存数据库**，无需额外安装数据库，开箱即用。

---

## 三、项目结构

```
src/main/java/com/minimybatis/
├── builder/
│   ├── XMLConfigBuilder.java     # XML 配置解析器
│   └── SimpleDataSource.java     # 简易数据源实现
├── executor/
│   ├── Executor.java             # SQL 执行器接口
│   └── SimpleExecutor.java       # 执行器实现（参数绑定 + 结果映射）
├── mapping/
│   ├── Configuration.java        # 全局配置容器
│   ├── MappedStatement.java      # 映射语句（一条 SQL 的元数据）
│   └── SqlCommandType.java       # SQL 类型枚举
├── proxy/
│   └── MapperProxy.java          # Mapper 动态代理核心（InvocationHandler）
├── session/
│   ├── SqlSession.java           # 会话接口
│   ├── DefaultSqlSession.java    # 会话实现
│   ├── SqlSessionFactory.java    # 工厂接口
│   └── DefaultSqlSessionFactory.java  # 工厂实现
└── demo/
    ├── User.java                 # 示例实体类
    └── UserMapper.java           # 示例 Mapper 接口

src/main/resources/
├── mybatis-config.xml            # 主配置文件
└── mapper/
    └── UserMapper.xml            # Mapper XML 映射文件

src/test/java/
└── MiniMyBatisTest.java          # 完整集成测试（覆盖增删改查）
```

---

## 四、MyBatis 核心原理（执行流程）

```
用户调用 mapper.selectById(1)
        │
        ▼
【MapperProxy.invoke()】          ← JDK 动态代理
  根据方法名生成 statement id:
  "com.minimybatis.demo.UserMapper.selectById"
        │
        ▼
【SqlSession.selectOne()】        ← 会话层
  从 Configuration 获取 MappedStatement
        │
        ▼
【Executor.query()】              ← 执行层
  1. 解析 SQL 中的 #{param} → 替换为 ?
  2. 通过反射提取参数值 → PreparedStatement 绑定
  3. 执行 JDBC 查询
  4. ResultSet → 反射映射为 Java 对象
        │
        ▼
  返回 User 对象
```

---

## 五、核心源码导读

| 想学什么 | 看哪个文件 |
|---------|----------|
| 动态代理原理 | `proxy/MapperProxy.java`（重点看 `invoke()` 方法） |
| SQL 参数绑定 | `executor/SimpleExecutor.java`（看 `parseParamNames()` + `setParameters()`） |
| ORM 结果映射 | `executor/SimpleExecutor.java`（看 `mapResults()` + `underlineToCamel()`） |
| XML 解析原理 | `builder/XMLConfigBuilder.java` |
| 配置容器设计 | `mapping/Configuration.java` + `MappedStatement.java` |

---

## 六、使用示例

### 1. 定义实体类

```java
public class User {
    private Integer id;
    private String name;
    private Integer age;
    // getter/setter...
}
```

### 2. 定义 Mapper 接口

```java
public interface UserMapper {
    User selectById(Integer id);
    List<User> selectAll();
    int insertUser(User user);
}
```

### 3. 编写 Mapper XML

```xml
<mapper namespace="com.minimybatis.demo.UserMapper">
    <select id="selectById" resultType="com.minimybatis.demo.User">
        SELECT id, name, age FROM user WHERE id = #{id}
    </select>
</mapper>
```

### 4. 启动并使用

```java
// 解析配置
XMLConfigBuilder builder = new XMLConfigBuilder();
Configuration config = builder.parse(
    getClass().getClassLoader().getResourceAsStream("mybatis-config.xml")
);

// 创建工厂
SqlSessionFactory factory = new DefaultSqlSessionFactory(config);

// 获取会话 + Mapper 代理
SqlSession session = factory.openSession();
UserMapper mapper = session.getMapper(UserMapper.class);

// 直接调用！
User user = mapper.selectById(1);
```

---

## 七、关键规则

- Mapper 接口全限定名 = XML 中的 `namespace`
- 方法名 = XML 中的 statement `id`
- `#{paramName}` 中的参数名对应对象字段名（支持反射取值）
- `resultType` 指定返回类型，框架自动完成列名→字段名的映射

---

*本项目仅用于学习，生产环境请使用完整 MyBatis。*