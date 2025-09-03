// src/main/java/com/smu/capstone/dto/CrawlingResponseDTO.java
package com.smu.capstone.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.List;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CrawlingResponseDTO {
    private List<CourseDTO> courses;
    private int courseCount;
    private OffsetDateTime generatedAt;


}
