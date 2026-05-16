package com.codebuddy.demo.controller;

import com.codebuddy.demo.dto.BabyCareRecordRequest;
import com.codebuddy.demo.dto.BabyCareRecordResponse;
import com.codebuddy.demo.dto.BabyCareReportResponse;
import com.codebuddy.demo.dto.BabyProfileRequest;
import com.codebuddy.demo.dto.BabyProfileResponse;
import com.codebuddy.demo.model.BabyCareRecordType;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.security.RequiredPermission;
import com.codebuddy.demo.service.BabyCareService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/baby-care")
@RequiredPermission("BABY_CARE_MANAGE")
public class BabyCareController {

    private final BabyCareService babyCareService;

    public BabyCareController(BabyCareService babyCareService) {
        this.babyCareService = babyCareService;
    }

    @GetMapping("/profile")
    public BabyProfileResponse getProfile() {
        return babyCareService.getProfile();
    }

    @PutMapping("/profile")
    public BabyProfileResponse updateProfile(@Valid @RequestBody BabyProfileRequest request,
                                             HttpServletRequest servletRequest) {
        return babyCareService.updateProfile(request, currentUsername(servletRequest));
    }

    @GetMapping("/records")
    public List<BabyCareRecordResponse> queryRecords(@RequestParam(required = false) BabyCareRecordType type,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        return babyCareService.queryRecords(type, startTime, endTime);
    }

    @PostMapping("/records")
    @ResponseStatus(HttpStatus.CREATED)
    public BabyCareRecordResponse createRecord(@Valid @RequestBody BabyCareRecordRequest request,
                                               HttpServletRequest servletRequest) {
        return babyCareService.createRecord(request, currentUsername(servletRequest));
    }

    @DeleteMapping("/records/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRecord(@PathVariable Long id, HttpServletRequest servletRequest) {
        babyCareService.deleteRecord(id, currentUsername(servletRequest));
    }

    @GetMapping("/report")
    public BabyCareReportResponse getReport(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return babyCareService.buildReport(startDate, endDate);
    }

    private String currentUsername(HttpServletRequest request) {
        return ((UserAccount) request.getAttribute("currentUser")).getUsername();
    }
}
