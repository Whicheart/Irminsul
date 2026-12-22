package com.genshin.irminsul.config;

import java.time.Duration;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Enka 接入配置 */
@Data
@ConfigurationProperties(prefix = "enka")
public class EnkaProperties {

    // Enka UID 接口基础地址，不包含末尾的 UID
    private String baseUrl = "https://enka.network/api/uid";

    // 建立连接的超时时间
    private Duration connectTimeout = Duration.ofSeconds(5);

    // 单次请求的超时时间
    private Duration requestTimeout = Duration.ofSeconds(15);

    // 请求 Enka 时携带的 User-Agent
    private String userAgent = "irminsul/0.0.1";
}
