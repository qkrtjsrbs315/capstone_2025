package com.smu.capstone.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// ---------- 내부 DTO (필요 시 별도 파일/패키지로 이동 권장) ----------
@NoArgsConstructor
@AllArgsConstructor
@Setter
@Getter
public class ProgressRowDTO {
    public String week;                 // 예: "2주차 [9월08일 - 9월14일]" 또는 "2"
    public String title;                // 강의 자료 제목
    public String requiredTimeText;     // 출석인정 요구시간 (원문)
    public Integer requiredTimeSec;     // 출석인정 요구시간(초)
    public String totalTimeText;        // 총 학습시간 (원문)
    public Integer totalTimeSec;        // 총 학습시간(초)
    public Double progressPercent;      // 진도율(%)

    @Override
    public String toString() {
        return "ProgressRow{" +
                "week='" + week + '\'' +
                ", title='" + title + '\'' +
                ", requiredTimeText='" + requiredTimeText + '\'' +
                ", requiredTimeSec=" + requiredTimeSec +
                ", totalTimeText='" + totalTimeText + '\'' +
                ", totalTimeSec=" + totalTimeSec +
                ", progressPercent=" + progressPercent +
                '}';
    }
}