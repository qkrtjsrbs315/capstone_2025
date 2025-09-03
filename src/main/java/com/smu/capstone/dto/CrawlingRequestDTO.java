package com.smu.capstone.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
public class CrawlingRequestDTO {
    private String userId;
    private String userPw;
}
