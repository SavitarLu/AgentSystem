package com.codebuddy.demo.service;

import com.codebuddy.demo.model.OperationLog;
import com.codebuddy.demo.repository.OperationLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final OperationLogRepository operationLogRepository;

    public AuditLogService(OperationLogRepository operationLogRepository) {
        this.operationLogRepository = operationLogRepository;
    }

    @Transactional
    public void record(String module, String action, String operator, String detail) {
        OperationLog log = new OperationLog();
        log.setModule(module);
        log.setAction(action);
        log.setOperatorName(operator);
        log.setDetail(detail);
        operationLogRepository.save(log);
    }
}
