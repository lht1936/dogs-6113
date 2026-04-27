package com.voicerec.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baidu.aip.speech.AipSpeech;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.HashMap;

@Service
public class SpeechRecognitionService {
    
    private static final Logger logger = LoggerFactory.getLogger(SpeechRecognitionService.class);
    
    @Value("${baidu.aip.app-id}")
    private String appId;
    
    @Value("${baidu.aip.api-key}")
    private String apiKey;
    
    @Value("${baidu.aip.secret-key}")
    private String secretKey;
    
    private AipSpeech client;
    
    @PostConstruct
    public void init() {
        if (!"your-app-id".equals(appId) && !"your-api-key".equals(apiKey) && !"your-secret-key".equals(secretKey)) {
            client = new AipSpeech(appId, apiKey, secretKey);
            client.setConnectionTimeoutInMillis(2000);
            client.setSocketTimeoutInMillis(60000);
        } else {
            logger.warn("百度语音识别API密钥未配置，将使用模拟模式");
        }
    }
    
    public String recognize(byte[] audioData, String format) {
        if (client == null) {
            return mockRecognize();
        }
        
        HashMap<String, Object> options = new HashMap<>();
        options.put("dev_pid", 1537);
        options.put("cuid", "voice_recognition_app");
        
        int devPid = getDevPid(format);
        options.put("dev_pid", devPid);
        
        try {
            JSONObject response = client.asr(audioData, format, 16000, options);
            logger.info("百度语音识别响应: {}", response);
            
            if ("success".equals(response.getString("err_msg"))) {
                JSONArray result = response.getJSONArray("result");
                if (result != null && !result.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < result.size(); i++) {
                        sb.append(result.getString(i));
                    }
                    return sb.toString();
                }
            }
            
            throw new RuntimeException("语音识别失败: " + response.getString("err_msg"));
        } catch (Exception e) {
            logger.error("语音识别出错", e);
            throw new RuntimeException("语音识别出错: " + e.getMessage(), e);
        }
    }
    
    private int getDevPid(String format) {
        switch (format.toLowerCase()) {
            case "pcm":
                return 1737;
            case "wav":
                return 1737;
            case "amr":
                return 1936;
            case "m4a":
            case "mp3":
            default:
                return 1737;
        }
    }
    
    private String mockRecognize() {
        logger.info("使用模拟语音识别模式");
        String[] mockResults = {
            "你好，今天天气怎么样",
            "我想去北京旅游",
            "今天的会议几点开始",
            "请帮我预约明天的餐厅",
            "这是一段测试语音",
            "语音识别功能真好用",
            "明天记得提醒我买东西",
            "我喜欢听音乐和看电影"
        };
        return mockResults[(int) (Math.random() * mockResults.length)];
    }
}
