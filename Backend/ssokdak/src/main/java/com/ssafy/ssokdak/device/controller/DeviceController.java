package com.ssafy.ssokdak.device.controller;

import com.ssafy.ssokdak.device.dto.ConversationJsonRequest;
import com.ssafy.ssokdak.device.dto.ConversationUploadResponse;
import com.ssafy.ssokdak.device.dto.RecordUploadResponse;
import com.ssafy.ssokdak.device.dto.UpdateVoiceTypeRequest;
import com.ssafy.ssokdak.device.service.DeviceService;
import com.ssafy.ssokdak.device.service.DeviceService.DescriptionPayload;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "기기 관리", description = "기기-서버 동기화/업로드 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/device")
public class DeviceController {

    private final DeviceService deviceService;

    // ----------------------------------------------------------------------
    // 1) 기기 설명 정보 조회
    // ----------------------------------------------------------------------
    @Operation(
            summary = "기기 설명 정보 조회(JSON)",
            description = """
                기기가 주기적으로 가져가는 사용자/기기 설정값입니다.
                - informations: 아동 정보 요약 문자열
                - wakewords: 기기 호출어 리스트
                - targetWords: 사용자 지정 위험어 리스트
                - voice_type: (A|D) 목소리 타입
                """,
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "OK",
                            content = @Content(
                                    schema = @Schema(implementation = DescriptionPayload.class),
                                    examples = @ExampleObject(name = "sample", value = """
                                    {
                                      "informations": "이름: 수아, 나이: 6세, 성별: 여",
                                      "wakewords": ["쏙닥아","속닥"],
                                      "targetWords": ["싫어","그만","아파"],
                                      "voice_type": "A"
                                    }
                                    """)
                            )
                    ),
                    @ApiResponse(responseCode = "404", description = "미등록 시리얼", content = @Content)
            }
    )
    @GetMapping(value = "/descriptions", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<DescriptionPayload> getDescriptions(
            @Parameter(name = "serial", in = ParameterIn.QUERY, required = true, description = "기기 시리얼", example = "ABC123456")
            @RequestParam String serial
    ) {
        return ResponseEntity.ok(deviceService.getDescriptionPayload(serial));
    }

    // ----------------------------------------------------------------------
    // 2) 위험 구간 오디오 업로드 (파일명-세그먼트 매칭)
    // ----------------------------------------------------------------------
    @Operation(
            summary = "위험 구간 오디오 업로드(파일명-세그먼트 매칭)",
            description = """
                - audio: 파일명 형식 `yyyyMMdd_HHmmss_HHmmss.wav`(범위형) 또는 `yyyyMMdd_HHmmss.wav`(단일형)
                - segments: critical_segments JSON(배열)
                서버는 파일명 날짜 기준 경로(`audio/yyyyMMdd/파일명`)로 저장하고,
                범위형인 경우 파일명 구간에 포함되는 segment만 AudioClip으로 저장합니다.
                """,
            requestBody = @RequestBody(
                    required = true,
                    content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                            schema = @Schema(type = "object")
                    )
            ),
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "저장 결과",
                            content = @Content(
                                    schema = @Schema(implementation = RecordUploadResponse.class),
                                    examples = @ExampleObject(value = """
                                    { "audioClipId": null, "serial": null, "filePath": "s3://bucket/audio/20250811/20250811_102530_102900.wav", "count": 2 }
                                    """)
                            )
                    ),
                    @ApiResponse(responseCode = "400", description = "잘못된 파일명/JSON", content = @Content)
            }
    )
    @PostMapping(value = "/records", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RecordUploadResponse> uploadRecord(
            @Parameter(name = "serial", in = ParameterIn.QUERY, required = true, description = "기기 시리얼", example = "ABC123456")
            @RequestParam String serial,
            @Parameter(description = "오디오 파일(.wav)", required = true)
            @RequestPart("audio") MultipartFile audio,
            @Parameter(description = "critical_segments JSON 파일", required = true)
            @RequestPart("segments") MultipartFile segments
    ) {
        RecordUploadResponse res = deviceService.uploadAudioWithCriticalJson(audio, segments, null);
        return ResponseEntity.ok(res);
    }

    // ----------------------------------------------------------------------
    // 3) 대화/감정 JSON 업로드
    // ----------------------------------------------------------------------
    @Operation(
            summary = "대화/감정 JSON 업로드",
            description = "기기에서 분석한 대화 로그 및 감정 요약을 업로드합니다. 내부적으로 serial→childId를 조회하여 저장합니다.",
            requestBody = @RequestBody(
                    required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ConversationJsonRequest.class),
                            examples = @ExampleObject(name = "sample", value = """
                            {
                              "emotion": {
                                "emotion": "슬픔",
                                "score": 0.9,
                                "date": "20250811",
                                "scores": { "행복": 0.01, "슬픔": 0.9, "중립": 0.09 }
                              },
                              "chat_logs": {
                                "2025-08-11T10:25:30": [
                                  { "role": "user", "text": "오늘 슬펐어" }
                                ]
                              },
                              "critical_segments": [
                                {
                                  "timestamp": "2025-08-11T10:26:00",
                                  "top_emotion": "분노",
                                  "danger_keywords": ["그만"],
                                  "target_keywords": [],
                                  "file": "20250811_102530_102900.wav",
                                  "text": "그만"
                                }
                              ]
                            }
                            """)
                    )
            ),
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "OK",
                            content = @Content(schema = @Schema(implementation = ConversationUploadResponse.class))
                    )
            }

    )
    @PostMapping(
            value = "/conversation",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<?> uploadConversation(
            @Parameter(name = "serial", in = ParameterIn.QUERY, required = true,
                    description = "기기 시리얼", example = "ABC123456")
            @RequestParam String serial,
            @Valid @RequestBody ConversationJsonRequest request,
            BindingResult br
    ) {
        Long childId = deviceService.resolveChildIdBySerial(serial);
        ConversationUploadResponse res = deviceService.handleConversationJson(serial, childId, request);
        return ResponseEntity.ok(res);
    }

    // ----------------------------------------------------------------------
    // 4) 기기 목소리 타입 변경 (A|D)
    // ----------------------------------------------------------------------
    @Operation(
            summary = "기기 목소리 타입 변경",
            description = "페이지에서 설정한 목소리 타입을 저장합니다. (여자: D / 남자: A)",
            requestBody = @RequestBody(
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = UpdateVoiceTypeRequest.class),
                            examples = @ExampleObject(value = """
                                    { "voiceType": "A" }
                                    """)
                    )
            )
    )
    @PostMapping(value = "/{serial}/voice-type", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> updateVoiceType(
            @Parameter(name = "serial", in = ParameterIn.PATH, required = true, description = "기기 시리얼", example = "ABC123456")
            @PathVariable String serial,
            @Valid @RequestBody UpdateVoiceTypeRequest req
    ) {
        deviceService.updateVoiceTypeBySerial(serial, req.getVoiceType());
        return ResponseEntity.noContent().build();
    }
}
