package com.ssafy.ssokdak.child.controller;

import com.ssafy.ssokdak.child.dto.*;
import com.ssafy.ssokdak.child.service.ChildService;
import com.ssafy.ssokdak.global.jwt.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("api/children")
@RequiredArgsConstructor
public class ChildController {

    private final ChildService childService;
    private final JwtUtil jwtUtil;

    @PostMapping
    public ResponseEntity<Map<String, Object>> createChild(@RequestHeader("Authorization") String token, @RequestBody ChildCreateRequest request) {

        // 1. JWT 토큰에서 보호자 이메일 추출
        String email = jwtUtil.getEmailFromToken(token);

        // 2. 자녀 등록 처리
        Long childId = childService.createChild(email, request);

        return ResponseEntity.ok(Map.of(
                "childId", childId,
                "message", "자녀 등록이 완료되었습니다."
        ));
    }

    @GetMapping
    public ResponseEntity<List<ChildResponse>> getChildren(@RequestHeader("Authorization") String token) {

        String email = jwtUtil.getEmailFromToken(token);
        List<ChildResponse> children = childService.getChildren(email);

        return ResponseEntity.ok(children);
    }

    @GetMapping("/{childId}")
    public ResponseEntity<ChildDetailResponse> getChildDetail(@RequestHeader("Authorization") String token, @PathVariable Long childId) {
        String email = jwtUtil.getEmailFromToken(token);
        ChildDetailResponse response = childService.getChildDetail(email, childId);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{childId}")
    public ResponseEntity<Map<String, String>> updateChild (@RequestHeader("Authorization") String token, @PathVariable Long childId,  @RequestBody ChildUpdateRequest request) {
        String email = jwtUtil.getEmailFromToken(token);
        childService.updateChild(email, childId, request);

        return ResponseEntity.ok(Map.of("message", "자녀 정보가 수정되었습니다."));
    }

    @DeleteMapping("/{childId}")
    public ResponseEntity<Map<String, String>> deleteChild(@RequestHeader("Authorization") String token, @PathVariable Long childId) {
        String email = jwtUtil.getEmailFromToken(token);
        childService.deleteChild(email, childId);

        return ResponseEntity.ok(Map.of("message", "자녀가 삭제되었습니다."));
    }

    @PostMapping("/{childId}/descriptions")
    public ResponseEntity<Map<String, Object>> addDescription(@RequestHeader("Authorization") String token, @PathVariable Long childId, @RequestBody ChildDescriptionRequest request) {
        String email = jwtUtil.getEmailFromToken(token);
        Long descriptionId = childService.addDescription(email, childId, request.content());

        return ResponseEntity.ok(Map.of(
                "descriptionId", descriptionId,
                "message", "성향이 등록되었습니다."
        ));
    }

    @GetMapping("/{childId}/descriptions")
    public ResponseEntity<List<ChildDescriptionResponse>> getDescriptions (@RequestHeader("Authorization") String token, @PathVariable Long childId) {
        String email = jwtUtil.getEmailFromToken(token);
        List<ChildDescriptionResponse> descriptions = childService.getDescriptions(email, childId);

        return ResponseEntity.ok(descriptions);
    }

    @PutMapping("/descriptions/{descriptionId}")
    public ResponseEntity<Map<String, String>> updateDescription(@RequestHeader("Authorization") String token, @PathVariable Long descriptionId, @RequestBody ChildDescriptionUpdateRequest request) {
        String email = jwtUtil.getEmailFromToken(token);
        childService.updateDescription(email, descriptionId, request.content());

        return ResponseEntity.ok(Map.of("message", "성향이 수정되었습니다."));
    }

    // 감지어 등록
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
    @GetMapping("/{childId}/detect-words")
    public ResponseEntity<List<DetectWordResponse>> getDetectWords(@RequestHeader("Authorization") String token,  @PathVariable Long childId) {
        String email = jwtUtil.getEmailFromToken(token);
        List<DetectWordResponse> detectWords = childService.getDetectWords(email, childId);

        return ResponseEntity.ok(detectWords);
    }

    @DeleteMapping("/detect-words/{detectWordId}")
    public ResponseEntity<Map<String, String>> deleteDetectWord(@RequestHeader("Authorization") String token, @PathVariable Long detectWordId) {
        String email = jwtUtil.getEmailFromToken(token);
        childService.deleteDetectWord(email, detectWordId);

        return ResponseEntity.ok(Map.of("message", "감지어가 삭제되었습니다."));
    }
}
