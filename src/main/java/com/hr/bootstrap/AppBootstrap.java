package com.hr.bootstrap;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.logging.Logger;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

/** 启动装配：查找 JNDI 数据源 jdbc/hr → 创建 AppContext → 存入 ServletContext。 */
@WebListener
public class AppBootstrap implements ServletContextListener {
    private static final Logger LOG = Logger.getLogger(AppBootstrap.class.getName());
    /** 与 context.xml 中 JDBC URL 的 serverTimezone 保持一致。 */
    private static final String BUSINESS_ZONE = "Asia/Shanghai";

    @Override
    public void contextInitialized(ServletContextEvent e) {
        // 业务日期（今天、最后工作日、司龄、授予日）由 Java 的 LocalDate.now() 取得，而数据库与 JDBC URL
        // （serverTimezone=Asia/Shanghai）固定使用北京时间。操作系统时区不是北京时间时两边会差出一天甚至十几个小时，
        // 同一张表里还会混入两种时区的时间戳，所以启动时统一 JVM 默认时区。
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(BUSINESS_ZONE));
        try {
            DataSource ds = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/hr");
            e.getServletContext().setAttribute(AppContext.ATTR, new AppContext(ds));
            LOG.info("人事管理系统已启动");
        } catch (NamingException ex) {
            throw new IllegalStateException("找不到 JNDI 数据源 java:comp/env/jdbc/hr，请检查 META-INF/context.xml", ex);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent e) {
        e.getServletContext().removeAttribute(AppContext.ATTR);
    }
}
