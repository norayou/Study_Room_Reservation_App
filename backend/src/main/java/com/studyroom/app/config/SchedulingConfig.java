package com.studyroom.app.config;

import com.studyroom.app.service.CheckInReminderService;
import com.studyroom.app.service.OrderMaintenanceService;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** 定时任务：每分钟扫描并取消过期待签到订单、发送签到提醒。 */
@Configuration
@EnableScheduling
public class SchedulingConfig {

    private final OrderMaintenanceService orderMaintenanceService;
    private final CheckInReminderService checkInReminderService;

    public SchedulingConfig(
            OrderMaintenanceService orderMaintenanceService,
            CheckInReminderService checkInReminderService
    ) {
        this.orderMaintenanceService = orderMaintenanceService;
        this.checkInReminderService = checkInReminderService;
    }

    /** 每分钟执行一次：取消过期待签到订单并修正旧版签到截止时间。 */
    @Scheduled(fixedRate = 60_000)
    public void processExpiredReservations() {
        orderMaintenanceService.processExpiredPendingOrders();
        orderMaintenanceService.processExpiredOngoingOrders();
    }

    /** 每分钟执行一次：向今日待签到订单发送签到提醒站内消息。 */
    @Scheduled(fixedRate = 60_000)
    public void processCheckInReminders() {
        checkInReminderService.processReminders();
    }
}
