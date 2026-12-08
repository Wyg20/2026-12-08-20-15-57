package com.hsbc.demo.module.support.service.impl;

import com.hsbc.demo.module.support.dto.CallbackRequest;
import com.hsbc.demo.module.support.entity.CallbackTicket;
import com.hsbc.demo.module.support.mapper.CallbackMapper;
import com.hsbc.demo.module.support.service.SupportService;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 电话银行服务实现。 */
@Service
@RequiredArgsConstructor
public class SupportServiceImpl implements SupportService {

    private final CallbackMapper callbackMapper;

    @Override
    public Map<String, Object> hotline() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("hotline", "400-820-8888");
        info.put("serviceTime", "周一至周日 08:00 - 22:00");
        info.put("loanConsult", "400-820-6666");
        info.put("complaint", "400-820-9999");
        info.put("remark", "演示号码，请勿真实拨打");
        return info;
    }

    @Override
    public void callback(Long userId, CallbackRequest request) {
        CallbackTicket ticket = new CallbackTicket();
        ticket.setPhone(request.getPhone());
        ticket.setSubject(request.getSubject());
        ticket.setStatus("PENDING");
        ticket.setCreateTime(LocalDateTime.now());
        callbackMapper.insert(ticket);
    }

    @Override
    public List<CallbackTicket> callbacks() {
        return callbackMapper.selectAll();
    }
}
