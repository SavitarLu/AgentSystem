package com.codebuddy.demo.service;

import com.codebuddy.demo.dto.BabyCareDailyReportResponse;
import com.codebuddy.demo.dto.BabyCareRecordRequest;
import com.codebuddy.demo.dto.BabyCareRecordResponse;
import com.codebuddy.demo.dto.BabyCareReportResponse;
import com.codebuddy.demo.dto.BabyCareReportSummaryResponse;
import com.codebuddy.demo.exception.ResourceNotFoundException;
import com.codebuddy.demo.model.BabyCareRecord;
import com.codebuddy.demo.model.BabyCareRecordType;
import com.codebuddy.demo.repository.BabyCareRecordRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BabyCareService {

    private static final int DEFAULT_REPORT_DAYS = 7;

    private final BabyCareRecordRepository babyCareRecordRepository;
    private final AuditLogService auditLogService;

    public BabyCareService(BabyCareRecordRepository babyCareRecordRepository, AuditLogService auditLogService) {
        this.babyCareRecordRepository = babyCareRecordRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public BabyCareRecordResponse createRecord(BabyCareRecordRequest request, String operator) {
        BabyCareRecord record = new BabyCareRecord();
        record.setType(request.type());
        record.setOccurredAt(request.occurredAt());
        record.setAmountMl(request.type() == BabyCareRecordType.FEEDING ? request.amountMl() : null);
        record.setNote(normalizeNote(request.note()));
        record.setCreatedBy(operator);

        BabyCareRecord saved = babyCareRecordRepository.save(record);
        auditLogService.record("宝宝记录", "新增记录", operator, buildAuditDetail(saved));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BabyCareRecordResponse> queryRecords(BabyCareRecordType type, LocalDateTime startTime, LocalDateTime endTime) {
        Specification<BabyCareRecord> specification = buildSpecification(type, startTime, endTime);
        return babyCareRecordRepository.findAll(specification, Sort.by(Sort.Direction.DESC, "occurredAt", "id")).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BabyCareReportResponse buildReport(LocalDate startDate, LocalDate endDate) {
        LocalDate resolvedEndDate = endDate != null ? endDate : LocalDate.now();
        LocalDate resolvedStartDate = startDate != null ? startDate : resolvedEndDate.minusDays(DEFAULT_REPORT_DAYS - 1L);
        if (resolvedStartDate.isAfter(resolvedEndDate)) {
            throw new IllegalArgumentException("开始日期不能晚于结束日期");
        }

        LocalDateTime startTime = resolvedStartDate.atStartOfDay();
        LocalDateTime endTime = resolvedEndDate.plusDays(1).atStartOfDay().minusNanos(1);
        List<BabyCareRecord> records = babyCareRecordRepository.findAll(
                buildSpecification(null, startTime, endTime),
                Sort.by(Sort.Direction.DESC, "occurredAt", "id")
        );

        return new BabyCareReportResponse(
                buildSummary(records),
                buildDailyReports(records, resolvedStartDate, resolvedEndDate),
                records.stream().map(this::toResponse).toList()
        );
    }

    @Transactional
    public void deleteRecord(Long id, String operator) {
        BabyCareRecord record = babyCareRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("宝宝记录不存在"));
        babyCareRecordRepository.delete(record);
        auditLogService.record("宝宝记录", "删除记录", operator, buildAuditDetail(record));
    }

    private Specification<BabyCareRecord> buildSpecification(BabyCareRecordType type, LocalDateTime startTime, LocalDateTime endTime) {
        Specification<BabyCareRecord> specification = Specification.where(null);
        if (type != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("type"), type));
        }
        if (startTime != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.greaterThanOrEqualTo(root.get("occurredAt"), startTime));
        }
        if (endTime != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.lessThanOrEqualTo(root.get("occurredAt"), endTime));
        }
        return specification;
    }

    private BabyCareReportSummaryResponse buildSummary(List<BabyCareRecord> records) {
        long feedingCount = records.stream().filter(record -> record.getType() == BabyCareRecordType.FEEDING).count();
        long stoolCount = records.stream().filter(record -> record.getType() == BabyCareRecordType.STOOL).count();
        int totalAmountMl = records.stream()
                .filter(record -> record.getType() == BabyCareRecordType.FEEDING)
                .map(BabyCareRecord::getAmountMl)
                .filter(java.util.Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();
        String lastFeedingAt = records.stream()
                .filter(record -> record.getType() == BabyCareRecordType.FEEDING)
                .map(BabyCareRecord::getOccurredAt)
                .max(Comparator.naturalOrder())
                .map(LocalDateTime::toString)
                .orElse(null);
        String lastStoolAt = records.stream()
                .filter(record -> record.getType() == BabyCareRecordType.STOOL)
                .map(BabyCareRecord::getOccurredAt)
                .max(Comparator.naturalOrder())
                .map(LocalDateTime::toString)
                .orElse(null);

        return new BabyCareReportSummaryResponse(feedingCount, stoolCount, totalAmountMl, lastFeedingAt, lastStoolAt);
    }

    private List<BabyCareDailyReportResponse> buildDailyReports(List<BabyCareRecord> records, LocalDate startDate, LocalDate endDate) {
        Map<LocalDate, List<BabyCareRecord>> recordsByDate = records.stream()
                .collect(Collectors.groupingBy(record -> record.getOccurredAt().toLocalDate()));

        List<BabyCareDailyReportResponse> days = new ArrayList<>();
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            List<BabyCareRecord> dayRecords = recordsByDate.getOrDefault(date, List.of());
            long feedingCount = dayRecords.stream().filter(record -> record.getType() == BabyCareRecordType.FEEDING).count();
            long stoolCount = dayRecords.stream().filter(record -> record.getType() == BabyCareRecordType.STOOL).count();
            int totalAmountMl = dayRecords.stream()
                    .filter(record -> record.getType() == BabyCareRecordType.FEEDING)
                    .map(BabyCareRecord::getAmountMl)
                    .filter(java.util.Objects::nonNull)
                    .mapToInt(Integer::intValue)
                    .sum();
            String firstRecordAt = dayRecords.stream()
                    .map(BabyCareRecord::getOccurredAt)
                    .min(Comparator.naturalOrder())
                    .map(LocalDateTime::toString)
                    .orElse(null);
            String lastRecordAt = dayRecords.stream()
                    .map(BabyCareRecord::getOccurredAt)
                    .max(Comparator.naturalOrder())
                    .map(LocalDateTime::toString)
                    .orElse(null);

            days.add(new BabyCareDailyReportResponse(date.toString(), feedingCount, stoolCount, totalAmountMl, firstRecordAt, lastRecordAt));
        }
        return days;
    }

    private BabyCareRecordResponse toResponse(BabyCareRecord record) {
        return new BabyCareRecordResponse(
                record.getId(),
                record.getType().name(),
                resolveTypeName(record.getType()),
                record.getOccurredAt().toString(),
                record.getAmountMl(),
                record.getNote(),
                record.getCreatedBy(),
                record.getCreatedAt().toString()
        );
    }

    private String resolveTypeName(BabyCareRecordType type) {
        return switch (type) {
            case FEEDING -> "喝奶";
            case STOOL -> "便便";
        };
    }

    private String normalizeNote(String note) {
        if (!StringUtils.hasText(note)) {
            return null;
        }
        return note.trim();
    }

    private String buildAuditDetail(BabyCareRecord record) {
        String amountText = record.getAmountMl() == null ? "" : "，奶量 " + record.getAmountMl() + "ml";
        return resolveTypeName(record.getType()) + "时间 " + record.getOccurredAt() + amountText;
    }
}
