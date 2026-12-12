package com.confhub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
//启动类，运行后扫描本目录下其它子包中的控制器DAO和特殊注解
@SpringBootApplication
@EnableScheduling
public class ConfHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConfHubApplication.class, args);
    }
}
