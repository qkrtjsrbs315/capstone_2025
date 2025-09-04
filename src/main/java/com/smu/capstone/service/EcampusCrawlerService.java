// src/main/java/com/smu/capstone/service/EcampusCrawlerService.java
package com.smu.capstone.service;

import com.smu.capstone.dto.*;
import com.smu.capstone.utils.EcampusCrawlerUtil;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class EcampusCrawlerService {

    public CrawlingResponseDTO crawlLecture(CrawlingRequestDTO req) throws Exception {
        // 실제 크롤링
        List<CourseDTO> courses = EcampusCrawlerUtil.collect(req.getUserId(), req.getUserPw());

        // 응답 포장
        CrawlingResponseDTO res = new CrawlingResponseDTO();
        res.setCourses(courses);
        res.setCourseCount(courses != null ? courses.size() : 0);
        res.setGeneratedAt(OffsetDateTime.now());
        return res;
    }

    public UserDTO.userInfoDTO fetchUserInfo(CrawlingRequestDTO request) throws Exception {
        UserDTO.userInfoDTO userInfoDTO = EcampusCrawlerUtil.fetchPortalUserInfo(request.getUserId(), request.getUserPw());
//        CrawlingResponseDTO res = new CrawlingResponseDTO();

        return userInfoDTO;

    }
}
