// src/main/java/com/smu/capstone/dto/CourseDTO.java
package com.smu.capstone.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class CourseDTO {
    private String title;        // 과목명
    private String professor;    // 교수명
    private String link;         // 과목 링크
    private List<AssignmentDTO> assignments = new ArrayList<>();

    // ✅ 추가: 진도(학습진도) 목록
    private List<ProgressRowDTO> progressRows = new ArrayList<>();

    public CourseDTO() {}
    public CourseDTO(String title, String professor, String link) {
        this.title = title;
        this.professor = professor;
        this.link = link;
    }

    // 선택) 편의 메서드
    public void addAssignment(AssignmentDTO a) {
        if (a != null) assignments.add(a);
    }
    public void addProgressRow(ProgressRowDTO p) {
        if (p != null) progressRows.add(p);
    }
}
