package com.movie.system.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class PaymentService {

    /**
     * 模拟支付网关调用。
     * 替换为真实支付时只需改这个方法：调第三方 API → 返回成功/失败。
     */
    public void mockPay(Long amount) {
        log.info("模拟支付：{} 元（sleep 2s）", amount);
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("支付中断");
        }
    }
}
