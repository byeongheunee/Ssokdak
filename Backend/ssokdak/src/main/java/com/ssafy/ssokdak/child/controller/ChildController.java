package com.ssafy.ssokdak.child.controller;

import com.ssafy.ssokdak.child.dto.*;
import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.child.service.ChildService;
import com.ssafy.ssokdak.global.exception.CustomException;
import com.ssafy.ssokdak.global.exception.ErrorCode;
import com.ssafy.ssokdak.global.jwt.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.MalformedURLException;
import java.util.List;
import java.util.Map;

@Tag(name = "자녀 관리", description = "자녀 등록, 수정, 삭제, 성향/감지어 관리 API")
@RestController
@RequestMapping("api/children")
@RequiredArgsConstructor
public class ChildController {

    private final ChildService childService;
    private final JwtUtil jwtUtil;

    @Operation(summary = "자녀 등록", description = "보호자가 새로운 자녀를 등록합니다.")
    @PostMapping
    public ResponseEntity<Map<String, Object>> createChild(@RequestHeader("Authorization") String token, @ModelAttribute ChildCreateRequest request) {

        // 1. JWT 토큰에서 보호자 이메일 추출
        String email = jwtUtil.getEmailFromToken(token);

        // 2. 자녀 등록 처리
        Long childId = childService.createChild(email, request);

        return ResponseEntity.ok(Map.of(
                "childId", childId,
                "message", "자녀 등록이 완료되었습니다."
        ));
    }

    @Operation(summary = "자녀 목록 조회", description = "보호자 계정에 등록된 모든 자녀를 조회합니다.")
    @GetMapping
    public ResponseEntity<List<ChildResponse>> getChildren(@RequestHeader("Authorization") String token) {

        String email = jwtUtil.getEmailFromToken(token);
        List<ChildResponse> children = childService.getChildren(email);

        return ResponseEntity.ok(children);
    }

    @Operation(summary = "자녀 상세 조회", description = "특정 자녀의 상세 정보를 조회합니다.")
    @GetMapping("/{childId}")
    public ResponseEntity<ChildDetailResponse> getChildDetail(@RequestHeader("Authorization") String token, @PathVariable Long childId) {
        String email = jwtUtil.getEmailFromToken(token);
        ChildDetailResponse response = childService.getChildDetail(email, childId);

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "자녀 정보 수정", description = "특정 자녀의 정보를 수정합니다.")
    @PutMapping("/{childId}")
    public ResponseEntity<Map<String, String>> updateChild (@RequestHeader("Authorization") String token, @PathVariable Long childId,  @RequestBody ChildUpdateRequest request) {
        String email = jwtUtil.getEmailFromToken(token);
        childService.updateChild(email, childId, request);

        return ResponseEntity.ok(Map.of("message", "자녀 정보가 수정되었습니다."));
    }

    @Operation(summary = "자녀 삭제", description = "특정 자녀를 삭제합니다.")
    @DeleteMapping("/{childId}")
    public ResponseEntity<Map<String, String>> deleteChild(@RequestHeader("Authorization") String token, @PathVariable Long childId) {
        String email = jwtUtil.getEmailFromToken(token);
        childService.deleteChild(email, childId);

        return ResponseEntity.ok(Map.of("message", "자녀가 삭제되었습니다."));
    }

    @Operation(summary = "자녀 성향 등록", description = "특정 자녀에 대한 성향을 추가로 등록합니다.")
    @PostMapping("/{childId}/descriptions")
    public ResponseEntity<Map<String, Object>> addDescription(@RequestHeader("Authorization") String token, @PathVariable Long childId, @RequestBody ChildDescriptionRequest request) {
        String email = jwtUtil.getEmailFromToken(token);
        Long descriptionId = childService.addDescription(email, childId, request.content());

        return ResponseEntity.ok(Map.of(
                "descriptionId", descriptionId,
                "message", "성향이 등록되었습니다."
        ));
    }

    @Operation(summary = "자녀 성향 조회", description = "특정 자녀의 성향 목록을 조회합니다.")
    @GetMapping("/{childId}/descriptions")
    public ResponseEntity<List<ChildDescriptionResponse>> getDescriptions (@RequestHeader("Authorization") String token, @PathVariable Long childId) {
        String email = jwtUtil.getEmailFromToken(token);
        List<ChildDescriptionResponse> descriptions = childService.getDescriptions(email, childId);

        return ResponseEntity.ok(descriptions);
    }

    @Operation(summary = "자녀 성향 수정", description = "특정 자녀의 성향을 수정합니다.")
    @PutMapping("/descriptions/{descriptionId}")
    public ResponseEntity<Map<String, String>> updateDescription(@RequestHeader("Authorization") String token, @PathVariable Long descriptionId, @RequestBody ChildDescriptionUpdateRequest request) {
        String email = jwtUtil.getEmailFromToken(token);
        childService.updateDescription(email, descriptionId, request.content());

        return ResponseEntity.ok(Map.of("message", "성향이 수정되었습니다."));
    }

    // 감지어 등록
    @Operation(summary = "감지어 등록", description = "특정 자녀에 대한 감지어를 등록합니다.")
    @PostMapping("/{childId}/detect-words")
    public ResponseEntity<Map<String, Object>> addDetectword(@RequestHeader("Authorization") String token, @PathVariable Long childId, @RequestBody DetectWordRequest request) {
        String email = jwtUtil.getEmailFromToken(token);
        Long detectWordId = childService.addDetectWord(email, childId, request.word());

        return ResponseEntity.ok(Map.of(
                "detectWordId", detectWordId,
                "message", "감지어가 등록되었습니다."
        ));
    }

    // 감지어 목록 조회
    @Operation(summary = "감지어 목록 조회", description = "특정 자녀에 등록된 감지어 목록을 조회합니다.")
    @GetMapping("/{childId}/detect-words")
    public ResponseEntity<List<DetectWordResponse>> getDetectWords(@RequestHeader("Authorization") String token,  @PathVariable Long childId) {
        String email = jwtUtil.getEmailFromToken(token);
        List<DetectWordResponse> detectWords = childService.getDetectWords(email, childId);

        return ResponseEntity.ok(detectWords);
    }

    @Operation(summary = "감지어 삭제", description = "특정 자녀의 감지어를 삭제합니다.")
    @DeleteMapping("/detect-words/{detectWordId}")
    public ResponseEntity<Map<String, String>> deleteDetectWord(@RequestHeader("Authorization") String token, @PathVariable Long detectWordId) {
        String email = jwtUtil.getEmailFromToken(token);
        childService.deleteDetectWord(email, detectWordId);

        return ResponseEntity.ok(Map.of("message", "감지어가 삭제되었습니다."));
    }

    @Operation(
            summary = "자녀 프로필 이미지 조회",
            description = "자녀 ID를 통해 보호자의 자녀인지 확인한 후 프로필 이미지를 반환합니다. 인증 필요."
    )
    @Parameter(name = "Authorization", description = "Bearer 토큰", required = true)
    @GetMapping("/{childId}/profile-image")
    public ResponseEntity<Resource> getChildProfileImage(
            @RequestHeader("Authorization") String token,
            @PathVariable Long childId) throws MalformedURLException {

        String email = jwtUtil.getEmailFromToken(token);

        // 자녀 소유 검증 + 엔티티 조회
        Child child = childService.getChildByIdAndUserEmail(email, childId);

        // 이미지 경로 결정
        String imagePath = child.getProfileImagePath() != null
                ? child.getProfileImagePath()
                : "/images/child/default.jpg";

        String fullPath = "/app" + imagePath; // Docker 내부 절대 경로
        Resource resource = new UrlResource("file:" + fullPath);

        if (!resource.exists()) {
            throw new CustomException(ErrorCode.IMAGE_NOT_FOUND);
        }

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(resource);
    }
}
