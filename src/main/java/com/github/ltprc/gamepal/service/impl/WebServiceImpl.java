package com.github.ltprc.gamepal.service.impl;

import com.alibaba.fastjson.JSON;
import com.github.ltprc.gamepal.model.external.QwenResponse;
import com.github.ltprc.gamepal.service.WebService;
import com.github.ltprc.gamepal.util.ErrorUtil;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

@Service
public class WebServiceImpl implements WebService {

    private static final Log logger = LogFactory.getLog(WebServiceImpl.class);

    @Value("${ai.qwen.api-url}")
    private String apiUrl;

    @Value("${ai.qwen.api-key}")
    private String apiKey;

    private final OkHttpClient client = new OkHttpClient();

    @Override
    public QwenResponse callQwenApi(String model, String prompt) {
        String jsonBody = "{\n" +
                "  \"model\": \"" + model + "\",\n" +
                "  \"input\": {\n" +
                "    \"messages\": [\n" +
                "      { \"role\": \"user\", \"content\": \"" + prompt + "\" }\n" +
                "    ]\n" +
                "  },\n" +
                "  \"parameters\": {\n" +
                "    \"temperature\": 0.8,\n" +
                "    \"top_p\": 0.9,\n" +
                "    \"max_tokens\": 512\n" +
                "  }\n" +
                "}";

        RequestBody body = RequestBody.create(jsonBody, MediaType.get("application/json"));
        Request request = new Request.Builder()
                .url(apiUrl)
                .post(body)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .build();

        try (okhttp3.Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                logger.error(ErrorUtil.ERROR_1044);
                return null;
            }

            if (null == response.body()) {
                logger.error(ErrorUtil.ERROR_1046);
                return null;
            }
            String responseBody = response.body().string();
            return JSON.parseObject(responseBody, QwenResponse.class);

        } catch (IOException e) {
            logger.error(ErrorUtil.ERROR_1044 + " message: " + e.getMessage());
            return null;
        }
    }

    @Override
    public CompletableFuture<QwenResponse> callQwenApiAsync(String model, String prompt) {
        return CompletableFuture.supplyAsync(() -> callQwenApi(model, prompt));
    }
}
