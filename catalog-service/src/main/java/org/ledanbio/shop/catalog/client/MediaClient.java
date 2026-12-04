package org.ledanbio.shop.catalog.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Slf4j
@Component
public class MediaClient {

    private final RestClient restClient;

    public MediaClient(@Value("${app.media-service.url:http://localhost:8083}") String mediaServiceUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(10000);
        this.restClient = RestClient.builder()
                .baseUrl(mediaServiceUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public String uploadImage(MultipartFile file) throws IOException {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return file.getOriginalFilename() != null ? file.getOriginalFilename() : "image.jpg";
            }
        };
        body.add("file", resource);

        @SuppressWarnings("unchecked")
        Map<String, Object> response = restClient.post()
                .uri("/internal/media/upload")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(Map.class);

        if (response != null && response.containsKey("imageUrl")) {
            return (String) response.get("imageUrl");
        }
        throw new IllegalStateException("Не удалось получить URL загруженного изображения от media-service");
    }
}
