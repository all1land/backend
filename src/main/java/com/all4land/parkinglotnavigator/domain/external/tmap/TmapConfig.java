package com.all4land.parkinglotnavigator.domain.external.tmap;

import java.net.http.HttpClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Slf4j
@Configuration
@EnableConfigurationProperties(TmapProperties.class)
public class TmapConfig {

    @Bean
    public TmapClient tmapClient(TmapProperties properties) {
        return new TmapClient(createRestClient(properties));
    }

    @Bean
    public TmapGeocodingClient tmapGeocodingClient(TmapProperties properties) {
        return new TmapGeocodingClient(createRestClient(properties));
    }

    private RestClient createRestClient(TmapProperties properties) {
        // 테스트와 CI는 키 없이 실행되므로 외부 API 호출 시에만 실패한다.
        String appKey = properties.appKey() == null ? "" : properties.appKey();
        if (appKey.isBlank()) {
            log.warn("tmap.app-key가 비어 있습니다. application-secret.yml 또는 TMAP_APP_KEY 환경변수를 설정하세요.");
        }

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());

        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .defaultHeader("appKey", appKey)
                .build();
    }
}
