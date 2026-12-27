package com.xiangdian.mall;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.xiangdian.mall.mapper")
public class XdMallApplication {

    public static void main(String[] args) {
        SpringApplication.run(XdMallApplication.class, args);
        System.out.println("xd-mall 启动成功，接口地址：http://localhost:8080/api/v1");
    }
}
