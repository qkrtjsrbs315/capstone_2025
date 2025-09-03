// src/main/java/com/smu/capstone/dto/AssignmentDTO.java
package com.smu.capstone.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class AssignmentDTO {
    private String name;     // 과제명
    private String due;      // 종료일시
    private String status;   // 제출여부


}
