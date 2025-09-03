// src/main/java/com/smu/capstone/controller/EcampusCrawlerController.java
package com.smu.capstone.controller;

import com.smu.capstone.dto.CrawlingRequestDTO;
import com.smu.capstone.dto.CrawlingResponseDTO;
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
    public ResponseEntity<CrawlingResponseDTO> crawl(@RequestBody CrawlingRequestDTO request) throws Exception {
        CrawlingResponseDTO result = service.crawl(request);
        return ResponseEntity.ok(result);
    }
}
