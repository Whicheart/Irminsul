package com.genshin.irminsul.config;

import java.net.http.HttpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Enka 接入配置 */
@Configuration
@EnableConfigurationProperties(EnkaProperties.class)
public class EnkaConfig {

    /**
     * 创建访问 Enka 使用的 HTTP 客户端
     *
     * @param properties Enka 接入配置
     * @return 配置了连接超时的 HTTP 客户端
     */
    @Bean
    public HttpClient enkaHttpClient(EnkaProperties properties) {
        return HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();
    }
}
