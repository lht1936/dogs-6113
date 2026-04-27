package com.voicerec.repository;

import com.voicerec.entity.RecognitionRecord;
import com.voicerec.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecognitionRecordRepository extends JpaRepository<RecognitionRecord, Long> {
    Page<RecognitionRecord> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    List<RecognitionRecord> findByUserOrderByCreatedAtDesc(User user);
}
