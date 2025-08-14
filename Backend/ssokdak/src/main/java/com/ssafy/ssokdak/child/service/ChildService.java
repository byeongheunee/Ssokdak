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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;

@Slf4j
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

        // 1. 자녀 엔티티 먼저 생성 (ID 필요하므로 임시 저장)
        Child child = Child.builder()
                .user(user)
                .childName(request.getChildName())
                .birth(request.getBirth())
                .gender(request.getGender())
                .deviceSerialNumber(request.getDeviceSerialNumber())
                .wakeWord(request.getWakeWord())
                .deviceStatus("ON")
                .firmwareVersion("v1")
                .build();

        // 2. 이미지 저장 처리
        MultipartFile file = request.getFile();
        String profileImagePath;

        if (file != null && !file.isEmpty()) {
            try {
                // 먼저 ID 확보를 위해 자녀 임시 저장
                childRepository.save(child); // 반드시 먼저 save()

                // 디렉토리 및 파일명 설정
                String directoryPath = "/app/images/child/";
                String filename = child.getChildId() + ".jpg";

                // 디렉토리 없으면 생성
                File dir = new File(directoryPath);
                if (!dir.exists()) {
                    boolean created = dir.mkdirs();
                    log.info("디렉토리 생성됨: {}", created);
                }

                // 파일 저장 경로
                File dest = new File(directoryPath + filename);
                file.transferTo(dest); // 여기서 파일 저장

                // 이미지 경로 등록
                profileImagePath = "/images/child/" + filename;

            } catch (IOException e) {
                log.error("파일 저장 중 오류 발생", e);
                throw new CustomException(ErrorCode.INTERNAL_ERROR);
            }
        } else {
            profileImagePath = "/images/child/default.jpg";
        }

        // 3. 자녀 객체에 이미지 경로 저장 후 다시 저장
        child.updateProfileImagePath(profileImagePath);
        childRepository.save(child); // 두 번째 save (업데이트)

        // 4. 자녀 성향 등록
        if (request.getDescriptions() != null && !request.getDescriptions().isEmpty()) {
            for (String content : request.getDescriptions()) {
                ChildDescription description = ChildDescription.builder()
                        .child(child)
                        .content(content)
                        .build();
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
                        c.getDeviceStatus(),
                        "/api/children/" + c.getChildId() + "/profile-image"  // ✅ API 경로로 반환
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean ownsChild(String email, Long childId) {
        if (email == null || email.isBlank() || childId == null) return false;
        return childRepository.existsByChildIdAndUser_Email(childId, email);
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
                child.getFirmwareVersion(),
                "/api/children/" + child.getChildId() + "/profile-image"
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

    @Transactional(readOnly = true)
    public Child getChildByIdAndUserEmail(String email, Long childId) {
        User user = getUserByEmail(email);
        Child child = getChildById(childId);
        validateChildOwnership(user, child);
        return child;
    }
}
