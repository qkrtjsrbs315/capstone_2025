// src/main/java/com/smu/capstone/service/EcampusCrawlerService.java
package com.smu.capstone.service;

import com.smu.capstone.dto.*;
import com.smu.capstone.utils.EcampusCrawlerUtil;
import com.smu.capstone.utils.EcampusInfoUtil;
import com.smu.capstone.utils.LoginException;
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

    public UserDTO.UserInfo fetchUserInfo(CrawlingRequestDTO request) throws Exception {
        // 포털 로그인 실행
        EcampusInfoUtil portalLogin = new EcampusInfoUtil();
        try {
            boolean img64 = false;
            boolean dump = false;
            UserDTO.UserInfo info = portalLogin.loginAndFetchUserInfo(request.getUserId(), request.getUserPw(), img64, dump);

            // 결과 출력 (Python 코드와 동일한 형식)
            System.out.println("userId     : " + (info.getUserId() != null ? info.getUserId() : ""));
            System.out.println("userName   : " + (info.getUserName() != null ? info.getUserName() : ""));
            System.out.println("major      : " + (info.getMajor() != null ? info.getMajor() : ""));
            System.out.println("profileImg : " + (info.getProfileImg() != null ? info.getProfileImg() : ""));

            if (img64) {
                String base64 = info.getProfileImgBase64();
                String preview = "";
                if (base64 != null && !base64.isEmpty()) {
                    preview = base64.length() > 80 ? base64.substring(0, 80) + "..." : base64;
                }
                System.out.println("profileImgBase64 (first 80): " + preview);
            }
            return info;

        } catch (LoginException | java.io.IOException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        } finally {
            portalLogin.close();
        }

        return null;
    }
}
