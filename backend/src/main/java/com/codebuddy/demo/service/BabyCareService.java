package com.codebuddy.demo.service;

import com.codebuddy.demo.dto.BabyCareDailyReportResponse;
import com.codebuddy.demo.dto.BabyCareFeedingReferenceResponse;
import com.codebuddy.demo.dto.BabyCareRecordRequest;
import com.codebuddy.demo.dto.BabyCareRecordResponse;
import com.codebuddy.demo.dto.BabyCareReportResponse;
import com.codebuddy.demo.dto.BabyCareReportSummaryResponse;
import com.codebuddy.demo.dto.BabyProfileRequest;
import com.codebuddy.demo.dto.BabyProfileResponse;
import com.codebuddy.demo.exception.ResourceNotFoundException;
import com.codebuddy.demo.model.BabyCareRecord;
import com.codebuddy.demo.model.BabyCareRecordType;
import com.codebuddy.demo.model.BabyProfile;
import com.codebuddy.demo.repository.BabyCareRecordRepository;
import com.codebuddy.demo.repository.BabyProfileRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BabyCareService {

    private static final int DEFAULT_REPORT_DAYS = 7;
    private static final long BABY_PROFILE_ID = 1L;
    private static final List<FeedingReferenceSpec> FEEDING_REFERENCES = List.of(
            new FeedingReferenceSpec(1, 1, "第1天", 5, 15, 8, 12, 30, 60, "1-3"),
            new FeedingReferenceSpec(2, 3, "2-3天", 15, 30, 8, 10, 100, 200, "2-3"),
            new FeedingReferenceSpec(4, 7, "4-7天", 30, 60, 8, 12, 200, 300, "2-3"),
            new FeedingReferenceSpec(8, 15, "8-15天", 60, 90, 7, 9, 400, 500, "2-3"),
            new FeedingReferenceSpec(16, 30, "16-30天", 90, 120, 6, 8, 600, 800, "3-4"),
            new FeedingReferenceSpec(31, 60, "1-2月", 120, 150, 5, 6, 700, 800, null),
            new FeedingReferenceSpec(61, 90, "2-3月", 150, 180, 5, 6, 800, 900, null),
            new FeedingReferenceSpec(91, 120, "3-4月", 180, 210, 4, 5, 800, 1000, null),
            new FeedingReferenceSpec(121, 180, "4-6月", 210, 240, 4, 5, 800, 1000, null)
    );

    private final BabyCareRecordRepository babyCareRecordRepository;
    private final BabyProfileRepository babyProfileRepository;
    private final AuditLogService auditLogService;

    public BabyCareService(BabyCareRecordRepository babyCareRecordRepository,
                           BabyProfileRepository babyProfileRepository,
                           AuditLogService auditLogService) {
        this.babyCareRecordRepository = babyCareRecordRepository;
        this.babyProfileRepository = babyProfileRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public BabyProfileResponse getProfile() {
        return babyProfileRepository.findById(BABY_PROFILE_ID)
                .map(profile -> new BabyProfileResponse(profile.getBirthDate()))
                .orElseGet(() -> new BabyProfileResponse(null));
    }

    @Transactional
    public BabyProfileResponse updateProfile(BabyProfileRequest request, String operator) {
        if (request.birthDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("出生日期不能晚于今天");
        }

        BabyProfile profile = babyProfileRepository.findById(BABY_PROFILE_ID)
                .orElseGet(BabyProfile::new);
        profile.setId(BABY_PROFILE_ID);
        profile.setBirthDate(request.birthDate());
        profile.setUpdatedBy(operator);

        BabyProfile saved = babyProfileRepository.save(profile);
        auditLogService.record("宝宝资料", "更新出生日期", operator, "出生日期 " + saved.getBirthDate());
        return new BabyProfileResponse(saved.getBirthDate());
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
        LocalDate birthDate = babyProfileRepository.findById(BABY_PROFILE_ID)
                .map(BabyProfile::getBirthDate)
                .orElse(null);

        return new BabyCareReportResponse(
                buildSummary(records),
                buildDailyReports(records, resolvedStartDate, resolvedEndDate, birthDate),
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

    private List<BabyCareDailyReportResponse> buildDailyReports(List<BabyCareRecord> records,
                                                                LocalDate startDate,
                                                                LocalDate endDate,
                                                                LocalDate birthDate) {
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
            FeedingComparison comparison = buildFeedingComparison(birthDate, date, totalAmountMl);

            days.add(new BabyCareDailyReportResponse(
                    date.toString(),
                    comparison.ageInDays(),
                    comparison.ageLabel(),
                    feedingCount,
                    stoolCount,
                    totalAmountMl,
                    comparison.reference(),
                    comparison.status(),
                    comparison.statusName(),
                    comparison.diffMl(),
                    firstRecordAt,
                    lastRecordAt
            ));
        }
        return days;
    }

    private FeedingComparison buildFeedingComparison(LocalDate birthDate, LocalDate reportDate, int totalAmountMl) {
        if (birthDate == null) {
            return new FeedingComparison(null, null, null, "NO_BIRTH_DATE", "待设置出生日期", null);
        }

        long rawAgeInDays = ChronoUnit.DAYS.between(birthDate, reportDate) + 1;
        if (rawAgeInDays <= 0 || rawAgeInDays > Integer.MAX_VALUE) {
            return new FeedingComparison(null, "出生前", null, "NOT_AVAILABLE", "无参考", null);
        }

        int ageInDays = (int) rawAgeInDays;
        FeedingReferenceSpec reference = resolveFeedingReference(ageInDays);
        if (reference == null) {
            return new FeedingComparison(ageInDays, resolveAgeLabel(ageInDays), null, "NOT_AVAILABLE", "无参考", null);
        }

        if (totalAmountMl < reference.dailyTotalMinMl()) {
            return new FeedingComparison(
                    ageInDays,
                    resolveAgeLabel(ageInDays),
                    toReferenceResponse(reference),
                    "LOW",
                    "偏低",
                    totalAmountMl - reference.dailyTotalMinMl()
            );
        }
        if (totalAmountMl > reference.dailyTotalMaxMl()) {
            return new FeedingComparison(
                    ageInDays,
                    resolveAgeLabel(ageInDays),
                    toReferenceResponse(reference),
                    "HIGH",
                    "偏高",
                    totalAmountMl - reference.dailyTotalMaxMl()
            );
        }

        return new FeedingComparison(
                ageInDays,
                resolveAgeLabel(ageInDays),
                toReferenceResponse(reference),
                "IN_RANGE",
                "达标",
                0
        );
    }

    private FeedingReferenceSpec resolveFeedingReference(int ageInDays) {
        return FEEDING_REFERENCES.stream()
                .filter(reference -> ageInDays >= reference.minAgeInDays() && ageInDays <= reference.maxAgeInDays())
                .findFirst()
                .orElse(null);
    }

    private BabyCareFeedingReferenceResponse toReferenceResponse(FeedingReferenceSpec reference) {
        return new BabyCareFeedingReferenceResponse(
                reference.label(),
                formatRange(reference.singleAmountMinMl(), reference.singleAmountMaxMl()),
                formatRange(reference.dailyCountMin(), reference.dailyCountMax()),
                formatRange(reference.dailyTotalMinMl(), reference.dailyTotalMaxMl()),
                reference.intervalHoursRange(),
                reference.dailyTotalMinMl(),
                reference.dailyTotalMaxMl()
        );
    }

    private String resolveAgeLabel(int ageInDays) {
        return "第 " + ageInDays + " 天";
    }

    private String formatRange(int min, int max) {
        if (min == max) {
            return String.valueOf(min);
        }
        return min + "-" + max;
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

    private record FeedingReferenceSpec(
            int minAgeInDays,
            int maxAgeInDays,
            String label,
            int singleAmountMinMl,
            int singleAmountMaxMl,
            int dailyCountMin,
            int dailyCountMax,
            int dailyTotalMinMl,
            int dailyTotalMaxMl,
            String intervalHoursRange
    ) {
    }

    private record FeedingComparison(
            Integer ageInDays,
            String ageLabel,
            BabyCareFeedingReferenceResponse reference,
            String status,
            String statusName,
            Integer diffMl
    ) {
    }
}
