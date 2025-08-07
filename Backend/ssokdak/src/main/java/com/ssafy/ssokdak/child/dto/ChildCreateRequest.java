package com.ssafy.ssokdak.child.dto;

import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class ChildCreateRequest {

    private String childName;
    private LocalDate birth;
    private String gender;
    private String deviceSerialNumber;
    private String wakeWord;
    private List<String> descriptions;
    private MultipartFile file;
}
