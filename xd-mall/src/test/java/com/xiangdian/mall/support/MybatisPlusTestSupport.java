package com.xiangdian.mall.support;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;

/**
 * 单元测试辅助类。
 * ServiceImpl 里的 lambdaQuery()/LambdaUpdateWrapper 依赖 MyBatis-Plus 的实体元数据缓存，
 * 这些缓存平时由 MyBatis 启动时初始化；纯 Mockito 单元测试不启动 Spring，
 * 所以这里手动为用到的实体类注册表结构信息。
 */
public final class MybatisPlusTestSupport {

    private MybatisPlusTestSupport() {
    }

    public static synchronized void initTableInfo(Class<?>... entityClasses) {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        for (Class<?> entityClass : entityClasses) {
            if (TableInfoHelper.getTableInfo(entityClass) == null) {
                TableInfoHelper.initTableInfo(assistant, entityClass);
            }
        }
    }
}