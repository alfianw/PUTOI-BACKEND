package com.putoi.backend.controller;

import com.putoi.backend.dto.ApiResponse;
import com.putoi.backend.dto.VisitorDto.VisitorCountryResponse;
import com.putoi.backend.service.VisitorService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/visitors")
public class VisitorController {

    private final VisitorService visitorService;

    @PostMapping("/track")
    public ResponseEntity<ApiResponse<String>> track(HttpServletRequest request) {
        return ResponseEntity.ok(visitorService.track(request));
    }

    @GetMapping("/top")
    public ResponseEntity<ApiResponse<List<VisitorCountryResponse>>> top(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(visitorService.top(limit));
    }
}
