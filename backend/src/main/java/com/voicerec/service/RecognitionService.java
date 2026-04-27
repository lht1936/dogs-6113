package com.voicerec.service;

import com.voicerec.entity.RecognitionRecord;
import com.voicerec.entity.User;
import com.voicerec.repository.RecognitionRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RecognitionService {
    
    private static final Logger logger = LoggerFactory.getLogger(RecognitionService.class);
    
    private final RecognitionRecordRepository recordRepository;
    private final FileStorageService fileStorageService;
    private final SpeechRecognitionService speechRecognitionService;
    private final UserService userService;
    
    public RecognitionService(RecognitionRecordRepository recordRepository,
                             FileStorageService fileStorageService,
                             SpeechRecognitionService speechRecognitionService,
                             UserService userService) {
        this.recordRepository = recordRepository;
        this.fileStorageService = fileStorageService;
        this.speechRecognitionService = speechRecognitionService;
        this.userService = userService;
    }
    
    @Transactional
    public RecognitionRecord processAudio(User user, MultipartFile file) {
        if (!userService.canUseRecognition(user)) {
            throw new RuntimeException("今日识别次数已用完，请分享小程序获取更多次数");
        }
        
        RecognitionRecord record = new RecognitionRecord();
        record.setUser(user);
        record.setStatus("processing");
        
        try {
            String filePath = fileStorageService.store(file);
            record.setAudioPath(filePath);
            record = recordRepository.save(record);
            
            userService.consumeOneRecognition(user);
            
            String extension = fileStorageService.getFileExtension(file.getOriginalFilename());
            byte[] audioData = fileStorageService.loadAsBytes(filePath);
            
            String result = speechRecognitionService.recognize(audioData, extension);
            
            record.setResultText(result);
            record.setStatus("success");
            record.setCompletedAt(LocalDateTime.now());
            
            return recordRepository.save(record);
            
        } catch (Exception e) {
            logger.error("语音识别处理失败", e);
            record.setStatus("failed");
            record.setErrorMessage(e.getMessage());
            record.setCompletedAt(LocalDateTime.now());
            recordRepository.save(record);
            throw e;
        }
    }
    
    public Page<RecognitionRecord> getUserRecords(User user, Pageable pageable) {
        return recordRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }
    
    public List<RecognitionRecord> getUserAllRecords(User user) {
        return recordRepository.findByUserOrderByCreatedAtDesc(user);
    }
    
    public RecognitionRecord getRecordById(Long id) {
        return recordRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("记录不存在: " + id));
    }
}
