package com.minimybatis.builder;

import com.minimybatis.mapping.Configuration;
import com.minimybatis.mapping.MappedStatement;
import com.minimybatis.mapping.SqlCommandType;

import javax.sql.DataSource;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import java.io.InputStream;

/**
 * XML 配置构建器
 * 
 * 【MyBatis 原理】
 * 负责解析 mybatis-config.xml 和 Mapper XML 文件，
 * 将 XML 中的配置信息转化为 Configuration 对象。
 * 
 * 真实 MyBatis 中有两个 Builder：
 * - XMLConfigBuilder：解析主配置文件
 * - XMLMapperBuilder：解析 Mapper XML 文件
 * 
 * 这里简化合并为一个类。
 */
public class XMLConfigBuilder {

    private final Configuration configuration;

    public XMLConfigBuilder() {
        this.configuration = new Configuration();
    }

    /**
     * 解析主配置文件 mybatis-config.xml
     * 
     * 示例格式：
     * <configuration>
     *   <dataSource>
     *     <property name="driver" value="org.h2.Driver"/>
     *     <property name="url" value="jdbc:h2:mem:test"/>
     *   </dataSource>
     *   <mappers>
     *     <mapper resource="mapper/UserMapper.xml"/>
     *   </mappers>
     * </configuration>
     */
    public Configuration parse(InputStream inputStream) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(inputStream);
            Element root = doc.getDocumentElement();

            // 1. 解析数据源
            parseDataSource(root);

            // 2. 解析 Mapper XML 文件
            parseMappers(root);

        } catch (Exception e) {
            throw new RuntimeException("解析 mybatis-config.xml 失败", e);
        }
        return configuration;
    }

    private void parseDataSource(Element root) throws Exception {
        NodeList dsNodes = root.getElementsByTagName("dataSource");
        if (dsNodes.getLength() == 0) return;

        Element dsElement = (Element) dsNodes.item(0);
        NodeList props = dsElement.getElementsByTagName("property");

        String driver = null, url = null, username = null, password = null;
        for (int i = 0; i < props.getLength(); i++) {
            Element prop = (Element) props.item(i);
            String name = prop.getAttribute("name");
            String value = prop.getAttribute("value");
            switch (name) {
                case "driver": driver = value; break;
                case "url": url = value; break;
                case "username": username = value; break;
                case "password": password = value; break;
            }
        }

        // 使用简易 DataSource 实现
        configuration.setDataSource(new SimpleDataSource(driver, url, username, password));
    }

    private void parseMappers(Element root) throws Exception {
        NodeList mapperNodes = root.getElementsByTagName("mapper");
        for (int i = 0; i < mapperNodes.getLength(); i++) {
            Element mapperElement = (Element) mapperNodes.item(i);
            String resource = mapperElement.getAttribute("resource");
            parseMapperXml(resource);
        }
    }

    /**
     * 解析单个 Mapper XML 文件
     * 
     * 示例格式：
     * <mapper namespace="com.example.UserMapper">
     *   <select id="selectById" resultType="com.example.User">
     *     SELECT id, name, age FROM user WHERE id = #{id}
     *   </select>
     * </mapper>
     */
    private void parseMapperXml(String resource) throws Exception {
        InputStream is = getClass().getClassLoader().getResourceAsStream(resource);
        if (is == null) {
            throw new RuntimeException("找不到 Mapper 文件: " + resource);
        }

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(is);
        Element root = doc.getDocumentElement();

        // 获取 namespace（对应 Mapper 接口的全限定名）
        String namespace = root.getAttribute("namespace");

        // 尝试注册 Mapper 接口
        try {
            Class<?> mapperClass = Class.forName(namespace);
            configuration.addMapper(mapperClass, namespace);
        } catch (ClassNotFoundException e) {
            // namespace 可能不是接口，忽略
        }

        // 解析 select / insert / update / delete 节点
        parseStatements(root, namespace, "select", SqlCommandType.SELECT);
        parseStatements(root, namespace, "insert", SqlCommandType.INSERT);
        parseStatements(root, namespace, "update", SqlCommandType.UPDATE);
        parseStatements(root, namespace, "delete", SqlCommandType.DELETE);
    }

    private void parseStatements(Element root, String namespace, String tagName,
                                  SqlCommandType sqlCommandType) throws Exception {
        NodeList nodes = root.getElementsByTagName(tagName);
        for (int i = 0; i < nodes.getLength(); i++) {
            Element element = (Element) nodes.item(i);

            String id = element.getAttribute("id");
            String fullId = namespace + "." + id;  // 生成全局唯一 id

            // 获取 SQL 文本（去除多余空白）
            String sql = element.getTextContent().trim().replaceAll("\\s+", " ");

            // 解析 resultType
            Class<?> resultType = null;
            String resultTypeStr = element.getAttribute("resultType");
            if (!resultTypeStr.isEmpty()) {
                resultType = resolveType(resultTypeStr);
            }

            // 解析 parameterType
            Class<?> parameterType = null;
            String parameterTypeStr = element.getAttribute("parameterType");
            if (!parameterTypeStr.isEmpty()) {
                parameterType = resolveType(parameterTypeStr);
            }

            MappedStatement ms = new MappedStatement(
                    fullId, sql, sqlCommandType, resultType, parameterType
            );
            configuration.addMappedStatement(fullId, ms);
        }
    }

    /**
     * 解析类型字符串为 Class 对象
     * 支持基本类型别名：int, long, string 等
     */
    private Class<?> resolveType(String typeStr) throws ClassNotFoundException {
        switch (typeStr.toLowerCase()) {
            case "int": case "integer": return Integer.class;
            case "long": return Long.class;
            case "string": return String.class;
            case "boolean": return Boolean.class;
            case "double": return Double.class;
            case "float": return Float.class;
            default: return Class.forName(typeStr);
        }
    }

    public Configuration getConfiguration() {
        return configuration;
    }
}
