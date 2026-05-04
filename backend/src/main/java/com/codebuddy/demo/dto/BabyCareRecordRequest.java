package com.codebuddy.demo.dto;

import com.codebuddy.demo.model.BabyCareRecordType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record BabyCareRecordRequest(
        @NotNull(message = "记录类型不能为空")
        BabyCareRecordType type,
        @NotNull(message = "发生时间不能为空")
        LocalDateTime occurredAt,
        @Min(value = 0, message = "奶量不能小于0")
        @Max(value = 2000, message = "奶量不能超过2000ml")
        Integer amountMl,
        @Size(max = 255, message = "备注长度不能超过255")
        String note
) {
}
