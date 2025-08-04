package com.ssafy.ssokdak.child.service;

import com.ssafy.ssokdak.child.dto.ChildCreateRequest;
import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.child.repository.ChildRepository;
import com.ssafy.ssokdak.global.exception.CustomException;
import com.ssafy.ssokdak.global.exception.ErrorCode;
import com.ssafy.ssokdak.login.entity.User;
import com.ssafy.ssokdak.login.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChildService {

    private final ChildRepository childRepository;
    private final UserRepository userRepository;

    @Transactional
    public Long createChild(String email, ChildCreateRequest request) {
        // 보호자 검증
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // 자녀 등록
        Child child = Child.builder()
                .user(user)
                .childName(request.childName())
                .birth(request.birth())
                .gender(request.gender())
                .deviceSerialNumber(request.deviceSerialNumber())
                .wakeWord(request.wakeWord())
                .deviceStatus("ON")
                .firmwareVersion("v1")
                .build();

        childRepository.save(child);
        return child.getChildId();
    }
}
