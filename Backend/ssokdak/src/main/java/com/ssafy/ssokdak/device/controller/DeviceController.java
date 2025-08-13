package com.ssafy.ssokdak.device.controller;

import com.ssafy.ssokdak.child.dto.ChildResponse;
import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.child.repository.ChildRepository;
import com.ssafy.ssokdak.child.service.ChatGPTService;
import com.ssafy.ssokdak.device.dto.*;
import com.ssafy.ssokdak.device.service.DeviceService;
import com.ssafy.ssokdak.device.service.DeviceService.DescriptionPayload;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import com.ssafy.ssokdak.global.jwt.JwtUtil;

import java.util.List;
import java.util.Objects;

@Tag(name = "기기 관리", description = "기기-서버 동기화/업로드 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/device")
public class DeviceController {

    private final DeviceService deviceService;
    private final JwtUtil jwtUtil;
    private final ChildRepository childRepository;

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
    @Operation(summary = "오디오 업로드(파일만 저장)")
    @PostMapping(
            value = "/records",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public RecordUploadResponse uploadAudioOnly(
            @RequestParam String serial,
            @RequestParam(value="audio", required=false) MultipartFile audio
           ) {

        if (audio.isEmpty()) throw new IllegalArgumentException("오디오 파일이 비어 있습니다.");
        String path = deviceService.uploadAudio(serial, audio);
        return new RecordUploadResponse(serial, path);
    }

    // ----------------------------------------------------------------------
    // 3) 대화/감정 JSON 업로드
    // ----------------------------------------------------------------------
    @Operation(
            summary = "대화/감정 JSON 업로드",
            description = "기기에서 분석한 대화 로그 및 감정 요약을 업로드합니다. 내부적으로 serial→childId를 조회하여 저장합니다.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ConversationJsonRequest.class),
                            examples = @ExampleObject(name = "sample", value = """
                                    {
                                      "chat_logs": {
                                        "chat_20250807_120219_120507": [
                                          {
                                            "role": "user",
                                            "text": " 속다가 나 오늘 소풍 다녀왔어"
                                          },
                                          {
                                            "role": "bot",
                                            "text": "우와 진짜 신났겠다 어디로 갔어?"
                                          },
                                          {
                                            "role": "user",
                                            "text": " 공물원 갔어"
                                          },
                                          {
                                            "role": "bot",
                                            "text": "우와 진짜 신났겠다 어떤 꽃이 제일 기억에 남아?"
                                          },
                                          {
                                            "role": "user",
                                            "text": " 판다가 제일 귀여웠어"
                                          },
                                          {
                                            "role": "bot",
                                            "text": "판다 진짜 귀엽지 까만 눈이랑 통통한 몸이 너무 사랑스러워"
                                          }
                                        ],
                                        "chat_20250808_144206_144413": [
                                          {
                                            "role": "user",
                                            "text": "속닥 안녕"
                                          },
                                          {
                                            "role": "bot",
                                            "text": "안녕 하린아! 오늘은 무슨 재밌는 일 있었어?"
                                          },
                                          {
                                            "role": "user",
                                            "text": "속닥 안녕"
                                          },
                                          {
                                            "role": "bot",
                                            "text": "안녕 하린아! 또 만났네. 오늘은 무슨 그림 그렸어?"
                                          },
                                          {
                                            "role": "user",
                                            "text": "속닥 안녕"
                                          },
                                          {
                                            "role": "bot",
                                            "text": "안녕 하린아!  오늘도 씩씩한 하린이네?  뭐 하고 놀았어?"
                                          }
                                        ]
                                      },
                                      "critical_segments": [
                                        {
                                          "timestamp": "2025-08-08T08:55:19.471037",
                                          "file": "20250808_173900.wav",
                                          "text": "오늘 슬픈 일 있었어",
                                          "top_emotion": "슬픔",
                                          "top_score": 1,
                                          "emotion_scores": [
                                            [
                                              "공포",
                                              7.848681889299769e-06
                                            ],
                                            [
                                              "놀람",
                                              2.00009726540884e-05
                                            ],
                                            [
                                              "분노",
                                              7.280134468601318e-06
                                            ],
                                            [
                                              "슬픔",
                                              0.9999324083328247
                                            ],
                                            [
                                              "중립",
                                              1.3976891750644427e-05
                                            ],
                                            [
                                              "행복",
                                              8.888429874787107e-06
                                            ],
                                            [
                                              "혐오",
                                              9.55614996200893e-06
                                            ]
                                          ],
                                          "matched_emotions": [
                                            [
                                              "슬픔",
                                              0.9999324083328247
                                            ]
                                          ],
                                          "danger_keywords": [],
                                          "target_keywords": []
                                        },
                                        {
                                          "timestamp": "2025-08-08T08:55:25.650076",
                                          "file": "20250808_174000.wav",
                                          "text": "그만",
                                          "top_emotion": "분노",
                                          "top_score": 1,
                                          "emotion_scores": [
                                            [
                                              "공포",
                                              1.8935694242827594e-05
                                            ],
                                            [
                                              "놀람",
                                              5.21187712365645e-06
                                            ],
                                            [
                                              "분노",
                                              0.998984158039093
                                            ],
                                            [
                                              "슬픔",
                                              5.549548404815141e-06
                                            ],
                                            [
                                              "중립",
                                              9.14030988496961e-06
                                            ],
                                            [
                                              "행복",
                                              1.9678657281474443e-06
                                            ],
                                            [
                                              "혐오",
                                              0.0009748338488861918
                                            ]
                                          ],
                                          "matched_emotions": [
                                            [
                                              "분노",
                                              0.998984158039093
                                            ]
                                          ],
                                          "danger_keywords": [],
                                          "target_keywords": []
                                        }
                                      ],
                                      "emotion": {
                                        "date": "20250808",
                                        "emotion": "행복",
                                        "score": 1,
                                        "scores": {
                                          "공포": 0,
                                          "놀람": 0,
                                          "분노": 0,
                                          "슬픔": 0,
                                          "중립": 0,
                                          "행복": 1,
                                          "혐오": 0
                                        }
                                      }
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
    public ResponseEntity<ConversationUploadResponse> uploadConversation(
            @RequestParam String serial,
            @Valid @org.springframework.web.bind.annotation.RequestBody ConversationJsonRequest request
    ) {
        Long childId = deviceService.resolveChildIdBySerial(serial);
        var res = deviceService.handleConversationJson(serial, childId, request);
        return ResponseEntity.ok(res);
    }

    // ----------------------------------------------------------------------
    // 4) 기기 목소리 타입 변경 (A|D)
    // ----------------------------------------------------------------------
    @Operation(
            summary = "기기 목소리 타입 변경",
            description = "페이지에서 설정한 목소리 타입을 저장합니다. (여자: D / 남자: A)",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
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
            @Valid @org.springframework.web.bind.annotation.RequestBody UpdateVoiceTypeRequest req,
            @RequestHeader("Authorization") String token
    ) {


        // 1) 토큰에서 보호자 이메일 추출/검증
        String email = jwtUtil.getEmailFromToken(token);
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token");
        }

        // 2) serial → Child 조회 (없으면 404)
        Child child = childRepository.findByDeviceSerialNumber(serial)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Device not found"));

        // 3) 소유권 확인 (email 매칭 실패 시 403)

        boolean owner = childRepository.existsByDeviceSerialNumberAndUser_Email(serial, email);
        if (!owner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this device");
        }

        deviceService.updateVoiceTypeBySerial(serial, req.getVoiceType());
        return ResponseEntity.noContent().build();

    }

    @Operation(
            summary = "시리얼 존재 여부 검증",
            description = "device 테이블에 해당 시리얼이 존재하면 성공 메시지를 반환합니다.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "존재함",
                            content = @Content(
                                    schema = @Schema(implementation = VerifySerialResponse.class),
                                    examples = @ExampleObject(value = """
                { "ok": true, "message": "시리얼이 확인되었습니다.", "serial": "ABC123456" }
                """)
                            )
                    ),
                    @ApiResponse(responseCode = "404", description = "존재하지 않음",
                            content = @Content(
                                    schema = @Schema(implementation = VerifySerialResponse.class),
                                    examples = @ExampleObject(value = """
                { "ok": false, "message": "등록되지 않은 시리얼입니다." }
                """)
                            )
                    )
            }
    )
    @GetMapping(value = "/verify", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VerifySerialResponse> verifySerial(
            @Parameter(name = "serial", in = ParameterIn.QUERY, required = true, description = "기기 시리얼", example = "ABC123456")
            @RequestParam String serial) {
        boolean exists = deviceService.existsSerial(serial);

        if (exists) return ResponseEntity.ok(new VerifySerialResponse(true, "시리얼이 확인되었습니다.", serial));
        else return ResponseEntity.status(404).body(new VerifySerialResponse(false, "등록되지 않은 시리얼입니다.", null));
    }
}
