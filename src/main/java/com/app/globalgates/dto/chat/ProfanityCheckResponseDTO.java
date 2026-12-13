package com.app.globalgates.dto.chat;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

// 직렬화를 필드 기준으로 고정 — Lombok getter(getPAbusive) 기반 "pabusive" 중복 출력 방지
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY,
        getterVisibility = JsonAutoDetect.Visibility.NONE,
        isGetterVisibility = JsonAutoDetect.Visibility.NONE)
@Data
public class ProfanityCheckResponseDTO {
//    FastAPI에서 선언한 필드와 동일한 이름으로 설정
//    기본 자료형x, 클래스 자료형으로 사용해야한다.
    private String label;
    private Boolean isAbusive;
    // Lombok 이 getPAbusive() 를 만들면 Jackson 은 "pabusive" 로 인식해 FastAPI 의 "pAbusive" 를 못 받는다.
    @JsonProperty("pAbusive")
    private Double pAbusive;
    @JsonProperty("pClean")
    private Double pClean;
    private String action;
}
