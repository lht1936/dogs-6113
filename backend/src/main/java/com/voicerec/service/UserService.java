package com.voicerec.service;

import com.voicerec.entity.User;
import com.voicerec.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

@Service
public class UserService {
    
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);
    
    private final UserRepository userRepository;
    
    @Value("${app.daily-limit:3}")
    private int dailyLimit;
    
    @Value("${app.share-bonus:1}")
    private int shareBonus;
    
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    public User getOrCreateUser(String openId) {
        Optional<User> userOpt = userRepository.findByOpenId(openId);
        if (userOpt.isPresent()) {
            return userOpt.get();
        }
        
        User user = new User();
        user.setOpenId(openId);
        user.setDailyCount(0);
        user.setExtraCount(0);
        user.setTotalCount(0);
        return userRepository.save(user);
    }
    
    public boolean canUseRecognition(User user) {
        resetDailyCountIfNeeded(user);
        
        int availableCount = dailyLimit - user.getDailyCount() + user.getExtraCount();
        return availableCount > 0;
    }
    
    public int getRemainingCount(User user) {
        resetDailyCountIfNeeded(user);
        int baseRemaining = Math.max(0, dailyLimit - user.getDailyCount());
        return baseRemaining + user.getExtraCount();
    }
    
    @Transactional
    public boolean consumeOneRecognition(User user) {
        resetDailyCountIfNeeded(user);
        
        int baseRemaining = dailyLimit - user.getDailyCount();
        
        if (baseRemaining > 0) {
            user.setDailyCount(user.getDailyCount() + 1);
        } else if (user.getExtraCount() > 0) {
            user.setExtraCount(user.getExtraCount() - 1);
        } else {
            return false;
        }
        
        user.setTotalCount(user.getTotalCount() + 1);
        userRepository.save(user);
        return true;
    }
    
    @Transactional
    public User addShareBonus(User user) {
        user.setExtraCount(user.getExtraCount() + shareBonus);
        logger.info("用户 {} 分享获得 {} 次额外识别机会", user.getOpenId(), shareBonus);
        return userRepository.save(user);
    }
    
    private void resetDailyCountIfNeeded(User user) {
        LocalDate today = LocalDate.now();
        LocalDate lastCountDate = user.getLastCountDate();
        
        if (lastCountDate == null || !lastCountDate.equals(today)) {
            user.setDailyCount(0);
            user.setLastCountDate(today);
            userRepository.save(user);
        }
    }
    
    public int getDailyLimit() {
        return dailyLimit;
    }
    
    public int getShareBonus() {
        return shareBonus;
    }
}
