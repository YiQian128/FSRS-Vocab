package com.zkx.fsrsvocab;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
/**
 * FsrsVocabApplication：Spring Boot 应用入口。
 * <p>
 * 启动要点：
 * <ul>
 *   <li>@SpringBootApplication 开启自动配置与组件扫描。</li>
 *   <li>@MapperScan 扫描各模块的 Mapper 接口。</li>
 * </ul>
 */


@SpringBootApplication
@ConfigurationPropertiesScan
@MapperScan({
        "com.zkx.fsrsvocab.modules.auth.mapper",
        "com.zkx.fsrsvocab.modules.wordbook.mapper",
        "com.zkx.fsrsvocab.modules.words.mapper",
        "com.zkx.fsrsvocab.modules.study.mapper"
})
public class FsrsVocabApplication {


    public static void main(String[] args) {
        SpringApplication.run(FsrsVocabApplication.class, args);
    }
}
