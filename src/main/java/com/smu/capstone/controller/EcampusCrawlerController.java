// src/main/java/com/smu/capstone/controller/EcampusCrawlerController.java
package com.smu.capstone.controller;

import com.smu.capstone.dto.CrawlingRequestDTO;
import com.smu.capstone.dto.CrawlingResponseDTO;
import com.smu.capstone.dto.UserDTO;
import com.smu.capstone.service.EcampusCrawlerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/crawl/ecampus")
public class EcampusCrawlerController {

    private final EcampusCrawlerService service;

    public EcampusCrawlerController(EcampusCrawlerService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CrawlingResponseDTO> crawlLecture(@RequestBody CrawlingRequestDTO request) throws Exception {
        System.out.println(request);
        System.out.println(request.getUserId()+request.getUserPw());
        CrawlingResponseDTO result = service.crawlLecture(request);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/profile")
    public ResponseEntity<UserDTO.userInfoDTO> crawlProfileInfo(@RequestBody CrawlingRequestDTO request) throws Exception {
        System.out.println(request);
        System.out.println(request.getUserId()+request.getUserPw());
        UserDTO.userInfoDTO result = service.fetchUserInfo(request);
        return ResponseEntity.ok(result);
    }


}
