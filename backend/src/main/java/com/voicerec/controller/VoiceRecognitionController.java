package com.voicerec.controller;

import com.voicerec.entity.RecognitionRecord;
import com.voicerec.entity.User;
import com.voicerec.service.RecognitionService;
import com.voicerec.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class VoiceRecognitionController {
    
    private static final Logger logger = LoggerFactory.getLogger(VoiceRecognitionController.class);
    
    private final RecognitionService recognitionService;
    private final UserService userService;
    
    public VoiceRecognitionController(RecognitionService recognitionService, UserService userService) {
        this.recognitionService = recognitionService;
        this.userService = userService;
    }
    
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> params) {
        String openId = params.get("openId");
        if (openId == null || openId.isEmpty()) {
            openId = "guest_" + System.currentTimeMillis();
        }
        
        logger.info("用户登录: {}", openId);
        User user = userService.getOrCreateUser(openId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", buildUserInfo(user));
        return ResponseEntity.ok(result);
    }
    
    @GetMapping("/user/info")
    public ResponseEntity<Map<String, Object>> getUserInfo(@RequestParam String openId) {
        User user = userService.getOrCreateUser(openId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", buildUserInfo(user));
        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/recognize")
    public ResponseEntity<Map<String, Object>> recognize(
            @RequestParam("audio") MultipartFile audioFile,
            @RequestParam("openId") String openId) {
        
        logger.info("收到语音识别请求, openId: {}, 文件名: {}", openId, audioFile.getOriginalFilename());
        
        try {
            User user = userService.getOrCreateUser(openId);
            
            RecognitionRecord record = recognitionService.processAudio(user, audioFile);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("data", buildRecordInfo(record));
            result.put("userInfo", buildUserInfo(user));
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("语音识别失败", e);
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    @GetMapping("/records")
    public ResponseEntity<Map<String, Object>> getRecords(
            @RequestParam String openId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        User user = userService.getOrCreateUser(openId);
        
        Pageable pageable = PageRequest.of(page, size);
        Page<RecognitionRecord> recordPage = recognitionService.getUserRecords(user, pageable);
        
        List<Map<String, Object>> records = recordPage.getContent().stream()
            .map(this::buildRecordInfo)
            .collect(Collectors.toList());
        
        Map<String, Object> pageInfo = new HashMap<>();
        pageInfo.put("records", records);
        pageInfo.put("total", recordPage.getTotalElements());
        pageInfo.put("totalPages", recordPage.getTotalPages());
        pageInfo.put("currentPage", page);
        pageInfo.put("size", size);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", pageInfo);
        
        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/share")
    public ResponseEntity<Map<String, Object>> share(@RequestBody Map<String, String> params) {
        String openId = params.get("openId");
        if (openId == null || openId.isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "openId不能为空");
            return ResponseEntity.badRequest().body(result);
        }
        
        User user = userService.getOrCreateUser(openId);
        user = userService.addShareBonus(user);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "分享成功，获得" + userService.getShareBonus() + "次额外识别机会");
        result.put("data", buildUserInfo(user));
        
        return ResponseEntity.ok(result);
    }
    
    private Map<String, Object> buildUserInfo(User user) {
        Map<String, Object> info = new HashMap<>();
        info.put("openId", user.getOpenId());
        info.put("remainingCount", userService.getRemainingCount(user));
        info.put("dailyLimit", userService.getDailyLimit());
        info.put("extraCount", user.getExtraCount());
        info.put("totalCount", user.getTotalCount());
        return info;
    }
    
    private Map<String, Object> buildRecordInfo(RecognitionRecord record) {
        Map<String, Object> info = new HashMap<>();
        info.put("id", record.getId());
        info.put("resultText", record.getResultText());
        info.put("status", record.getStatus());
        info.put("errorMessage", record.getErrorMessage());
        info.put("createdAt", record.getCreatedAt());
        info.put("completedAt", record.getCompletedAt());
        info.put("audioPath", record.getAudioPath());
        return info;
    }
}
