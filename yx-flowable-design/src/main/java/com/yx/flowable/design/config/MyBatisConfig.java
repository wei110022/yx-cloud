package com.yx.flowable.design.config;

import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * MyBatis 配置
 * <p>
 * dynamic-datasource + Flowable Modeler 同时存在时，
 * 容器中有多个 DataSource 候选，MybatisAutoConfiguration 的
 * {@code @ConditionalOnSingleCandidate(DataSource.class)} 条件不满足，
 * 导致 SqlSessionFactory 不会被自动创建，Mapper XML 无法绑定。
 * 这里手动注册 SqlSessionFactory 解决该问题。
 *
 * @author YX
 */
@Configuration
public class MyBatisConfig {

    @Bean
    @Primary
    public SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setTypeAliasesPackage("com.yx.flowable.design.domain");
        factory.setMapperLocations(
            new PathMatchingResourcePatternResolver()
                .getResources("classpath:mapper/*.xml")
        );
        return factory.getObject();
    }

    @Bean
    @Primary
    public SqlSessionTemplate sqlSessionTemplate(SqlSessionFactory sqlSessionFactory) {
        return new SqlSessionTemplate(sqlSessionFactory);
    }
}
