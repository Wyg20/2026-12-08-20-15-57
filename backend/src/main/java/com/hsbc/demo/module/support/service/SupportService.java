package com.hsbc.demo.module.support.service;

import com.hsbc.demo.module.support.dto.CallbackRequest;
import com.hsbc.demo.module.support.entity.CallbackTicket;
import java.util.List;
import java.util.Map;

/** 电话银行服务：热线信息、预约回拨与工单管理。 */
public interface SupportService {

    Map<String, Object> hotline();

    void callback(Long userId, CallbackRequest request);

    List<CallbackTicket> callbacks();
}
