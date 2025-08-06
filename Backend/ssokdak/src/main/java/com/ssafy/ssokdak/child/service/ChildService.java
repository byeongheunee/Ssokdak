package com.ssafy.ssokdak.child.service;

import com.ssafy.ssokdak.child.dto.*;
import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.child.entity.ChildDescription;
import com.ssafy.ssokdak.child.entity.DetectWord;
import com.ssafy.ssokdak.child.repository.ChildDescriptionRepository;
import com.ssafy.ssokdak.child.repository.ChildRepository;
import com.ssafy.ssokdak.child.repository.DetectWordRepository;
import com.ssafy.ssokdak.global.exception.CustomException;
import com.ssafy.ssokdak.global.exception.ErrorCode;
import com.ssafy.ssokdak.login.entity.User;
import com.ssafy.ssokdak.login.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChildService {

    private final ChildRepository childRepository;
    private final UserRepository userRepository;
    private final ChildDescriptionRepository childDescriptionRepository;
    private final DetectWordRepository detectWordRepository;

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    }

    private Child getChildById(Long childId) {
        return childRepository.findById(childId)
                .orElseThrow(() -> new CustomException(ErrorCode.CHILD_NOT_FOUND));
    }

    private void validateChildOwnership(User user, Child child) {
        if (!child.getUser().equals(user)) {
            throw new CustomException(ErrorCode.UNAUTHORIZED);
        }
    }

    @Transactional
    public Long createChild(String email, ChildCreateRequest request) {
        User user = getUserByEmail(email);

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

        // ChildDescription 리스트 저장
        if (request.descriptions() != null && !request.descriptions().isEmpty()) {
            for (String content : request.descriptions()) {
                ChildDescription description = ChildDescription.builder()
                        .child(child)
                        .content(content).build();
                childDescriptionRepository.save(description);
            }
        }

        return child.getChildId();
    }

    @Transactional(readOnly = true)
    public List<ChildResponse> getChildren(String email) {
        User user = getUserByEmail(email);

        return childRepository.findByUser(user)
                .stream()
                .map(c -> new ChildResponse(
                        c.getChildId(),
                        c.getChildName(),
                        c.getBirth(),
                        c.getGender(),
                        c.getWakeWord(),
                        c.getDeviceStatus()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public ChildDetailResponse getChildDetail(String email, Long childId) {
        User user = getUserByEmail(email);
        Child child = getChildById(childId);
        validateChildOwnership(user, child);

        return new ChildDetailResponse(
                child.getChildId(),
                child.getChildName(),
                child.getBirth(),
                child.getGender(),
                child.getDeviceSerialNumber(),
                child.getWakeWord(),
                child.getDeviceStatus(),
                child.getFirmwareVersion()
        );
    }

    @Transactional
    public void updateChild(String email, Long childId, ChildUpdateRequest request) {
        User user = getUserByEmail(email);
        Child child = getChildById(childId);
        validateChildOwnership(user, child);

        // 정보 수정
        child.setChildName(request.childName());
        child.setBirth(request.birth());
        child.setGender(request.gender());
        child.setDeviceSerialNumber(request.deviceSerialNumber());
        child.setWakeWord(request.wakeWord());
    }

    @Transactional
    public void deleteChild(String email, Long childId) {
        User user = getUserByEmail(email);
        Child child = getChildById(childId);
        validateChildOwnership(user, child);

        childRepository.delete(child);
    }

    @Transactional
    public Long addDescription(String email, Long childId, String content) {
        User user = getUserByEmail(email);
        Child child = getChildById(childId);
        validateChildOwnership(user, child);

        ChildDescription description = ChildDescription.builder()
                .child(child)
                .content(content)
                .build();

        childDescriptionRepository.save(description);
        return description.getDescriptionId();
    }

    @Transactional(readOnly = true)
    public List<ChildDescriptionResponse> getDescriptions(String email, Long childId) {
        User user = getUserByEmail(email);
        Child child = getChildById(childId);
        validateChildOwnership(user, child);

        return childDescriptionRepository.findByChild(child)
                .stream()
                .map(desc -> new ChildDescriptionResponse(
                        desc.getDescriptionId(),
                        desc.getContent()
                )).toList();
    }

    @Transactional
    public void updateDescription(String email, Long descriptionId, String content) {
        User user = getUserByEmail(email);

        ChildDescription description = childDescriptionRepository.findById(descriptionId)
                .orElseThrow(() -> new CustomException(ErrorCode.DESCRIPTION_NOT_FOUND));

        if (!description.getChild().getUser().equals(user)) {
            throw new CustomException(ErrorCode.UNAUTHORIZED);
        }

        description.setContent(content);
    }

    @Transactional
    public Long addDetectWord(String email, Long childId, String word) {
        User user = getUserByEmail(email);
        Child child = getChildById(childId);
        validateChildOwnership(user, child);

        DetectWord detectWord = DetectWord.builder()
                .child(child)
                .word(word)
                .build();

        detectWordRepository.save(detectWord);
        return detectWord.getDetectWordId();
    }

    @Transactional(readOnly = true)
    public List<DetectWordResponse> getDetectWords(String email, Long childId) {
        User user = getUserByEmail(email);
        Child child = getChildById(childId);
        validateChildOwnership(user, child);

        return detectWordRepository.findByChild(child)
                .stream()
                .map(dw -> new DetectWordResponse(dw.getDetectWordId(), dw.getWord()))
                .toList();
    }

    @Transactional
    public void deleteDetectWord(String email, Long detectWordId) {
        User user = getUserByEmail(email);

        DetectWord detectWord = detectWordRepository.findById(detectWordId)
                .orElseThrow(() -> new CustomException(ErrorCode.DETECT_WORD_NOT_FOUND));

        if (!detectWord.getChild().getUser().equals(user)) {
            throw new CustomException(ErrorCode.UNAUTHORIZED);
        }

        detectWordRepository.delete(detectWord);
    }
}
