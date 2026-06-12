package com.studyroom.app.util;

/**
 * 自习室名称/位置、Toast 等 i18n 兜底文案（API 未返回字段时使用）。
 * 内容由 {@code tools/gen_strings.py} 同步至 strings.xml。
 */
final class I18nDataStrings {
    private I18nDataStrings() {
    }

    static void register() {
        registerZhCN();
        registerZhTW();
        registerEnUS();
    }

    private static void registerZhCN() {
        putRoom("zh-CN", 1, "图书馆A区", "图书馆", "3楼", "北校区",
                "位于图书馆三楼，环境安静，采光良好，配备空调和充足的插座。");
        putRoom("zh-CN", 2, "教学楼B栋", "教学楼", "2楼", "南校区",
                "位于教学楼二楼，采光良好，部分座位配备插座。");
        putRoom("zh-CN", 3, "自习中心", "自习中心", "1楼", "东校区",
                "位于自习中心一楼，静音环境，适合专注学习。");
        putRoom("zh-CN", 4, "图书馆B区", "图书馆", "4楼", "北校区",
                "位于图书馆四楼，目前维护中暂停开放。");
        putRoom("zh-CN", 5, "教学楼C栋", "教学楼", "5楼", "南校区",
                "位于教学楼五楼，开放时段内可自由选座。");
        put("zh-CN", "toast.bookingSuccess", "预约成功，已加入我的订单");
        put("zh-CN", "toast.checkInSuccess", "签到成功，订单已更新");
        put("zh-CN", "toast.checkInNotToday", "只能在预约当天签到");
        put("zh-CN", "toast.checkInTooEarly", "尚未到签到时间");
        put("zh-CN", "toast.checkInTooLate", "已超过签到时限，无法签到");
        put("zh-CN", "toast.slotEnded", "该时段已结束，无法预约");
        put("zh-CN", "toast.cancelSuccess", "预约已取消");
        put("zh-CN", "toast.cancelNotAllowed", "当前订单状态不可取消");
        put("zh-CN", "toast.releaseNotAllowed", "当前订单状态不可释放座位");
        put("zh-CN", "toast.extendSuccess", "时段已延长");
        put("zh-CN", "toast.extendFailed", "当前时段已无法继续延长");
        put("zh-CN", "toast.extendEveningMax", "晚间时段已为最长时段，无法延长");
        put("zh-CN", "toast.releaseSuccess", "座位已释放，订单已完成");
        put("zh-CN", "toast.seatAlreadyBooked", "该座位在当前时段已被预约");
        put("zh-CN", "toast.userSlotAlreadyBooked", "该时段您已有预约，每人每时段仅可预约一次");
        put("zh-CN", "toast.violationBanActive", "累计违规3次，%s 前禁止预约");
        put("zh-CN", "toast.creditScoreTooLow", "信用分低于60，暂无法预约");
        put("zh-CN", "toast.creditScoreTooLowWithScore", "信用分 %s 分（需≥60），暂无法预约");
        put("zh-CN", "toast.favoriteAdded", "已加入收藏");
        put("zh-CN", "toast.favoriteRemoved", "已取消收藏");
        registerRulesHelpZhCN();
    }

    private static void registerZhTW() {
        putRoom("zh-TW", 1, "圖書館A區", "圖書館", "3樓", "北校區",
                "位於圖書館三樓，環境安靜，採光良好，配備空調和充足的插座。");
        putRoom("zh-TW", 2, "教學樓B棟", "教學樓", "2樓", "南校區",
                "位於教學樓二樓，採光良好，部分座位配備插座。");
        putRoom("zh-TW", 3, "自習中心", "自習中心", "1樓", "東校區",
                "位於自習中心一樓，靜音環境，適合專注學習。");
        putRoom("zh-TW", 4, "圖書館B區", "圖書館", "4樓", "北校區",
                "位於圖書館四樓，目前維護中暫停開放。");
        putRoom("zh-TW", 5, "教學樓C棟", "教學樓", "5樓", "南校區",
                "位於教學樓五樓，開放時段內可自由選座。");
        put("zh-TW", "toast.bookingSuccess", "預約成功，已加入我的訂單");
        put("zh-TW", "toast.checkInSuccess", "簽到成功，訂單已更新");
        put("zh-TW", "toast.checkInNotToday", "只能在預約當天簽到");
        put("zh-TW", "toast.checkInTooEarly", "尚未到簽到時間");
        put("zh-TW", "toast.checkInTooLate", "已超過簽到時限，無法簽到");
        put("zh-TW", "toast.slotEnded", "該時段已結束，無法預約");
        put("zh-TW", "toast.cancelSuccess", "預約已取消");
        put("zh-TW", "toast.cancelNotAllowed", "當前訂單狀態不可取消");
        put("zh-TW", "toast.releaseNotAllowed", "當前訂單狀態不可釋放座位");
        put("zh-TW", "toast.extendSuccess", "時段已延長");
        put("zh-TW", "toast.extendFailed", "當前時段已無法繼續延長");
        put("zh-TW", "toast.extendEveningMax", "晚間時段已為最長時段，無法延長");
        put("zh-TW", "toast.releaseSuccess", "座位已釋放，訂單已完成");
        put("zh-TW", "toast.seatAlreadyBooked", "該座位在當前時段已被預約");
        put("zh-TW", "toast.userSlotAlreadyBooked", "該時段您已有預約，每人每時段僅可預約一次");
        put("zh-TW", "toast.violationBanActive", "累計違規3次，%s 前禁止預約");
        put("zh-TW", "toast.creditScoreTooLow", "信用分低於60，暫無法預約");
        put("zh-TW", "toast.creditScoreTooLowWithScore", "信用分 %s 分（需≥60），暫無法預約");
        put("zh-TW", "toast.favoriteAdded", "已加入收藏");
        put("zh-TW", "toast.favoriteRemoved", "已取消收藏");
        registerRulesHelpZhTW();
    }

    private static void registerEnUS() {
        putRoom("en-US", 1, "Library Zone A", "Library", "3F", "North Campus",
                "On the 3rd floor of the library. Quiet, well-lit, with AC and plenty of outlets.");
        putRoom("en-US", 2, "Teaching Building B", "Teaching Building", "2F", "South Campus",
                "On the 2nd floor. Good lighting; some seats have power outlets.");
        putRoom("en-US", 3, "Study Center", "Study Center", "1F", "East Campus",
                "On the 1st floor. Silent zone, ideal for focused study.");
        putRoom("en-US", 4, "Library Zone B", "Library", "4F", "North Campus",
                "On the 4th floor. Closed for maintenance.");
        putRoom("en-US", 5, "Teaching Building C", "Teaching Building", "5F", "South Campus",
                "On the 5th floor. Open seating during operating hours.");
        put("en-US", "toast.bookingSuccess", "Booking added to My Orders");
        put("en-US", "toast.checkInSuccess", "Checked in successfully");
        put("en-US", "toast.checkInNotToday", "Check-in is only available on the booking date");
        put("en-US", "toast.checkInTooEarly", "Check-in is not open yet");
        put("en-US", "toast.checkInTooLate", "Check-in window has closed");
        put("en-US", "toast.slotEnded", "This time slot has ended and cannot be booked");
        put("en-US", "toast.cancelSuccess", "Booking cancelled");
        put("en-US", "toast.cancelNotAllowed", "This booking cannot be cancelled");
        put("en-US", "toast.releaseNotAllowed", "This booking cannot be released");
        put("en-US", "toast.extendSuccess", "Time slot extended");
        put("en-US", "toast.extendFailed", "Cannot extend this time slot further");
        put("en-US", "toast.extendEveningMax",
                "Evening slot is already the longest (until 22:00) and cannot be extended");
        put("en-US", "toast.releaseSuccess", "Seat released — order completed");
        put("en-US", "toast.seatAlreadyBooked", "This seat is already booked for the selected time slot");
        put("en-US", "toast.userSlotAlreadyBooked",
                "You already have a booking in this time period — one booking per slot per user");
        put("en-US", "toast.violationBanActive", "3 violations — booking blocked until %s");
        put("en-US", "toast.creditScoreTooLow", "Credit score below 60 — booking unavailable");
        put("en-US", "toast.creditScoreTooLowWithScore", "Credit score %s (min 60) — booking unavailable");
        put("en-US", "toast.favoriteAdded", "Added to favorites");
        put("en-US", "toast.favoriteRemoved", "Removed from favorites");
        registerRulesHelpEnUS();
    }

    private static void registerRulesHelpZhCN() {
        put("zh-CN", "help.cat.booking", "预约相关");
        put("zh-CN", "help.cat.checkIn", "签到相关");
        put("zh-CN", "help.cat.violations", "违规相关");
        put("zh-CN", "help.cat.other", "其他问题");
        put("zh-CN", "help.faq1.q", "如何预约自习室座位？");
        put("zh-CN", "help.faq1.a", "进入自习室列表，选择您想要的自习室，点击进入详情页，然后点击「立即预约」按钮。接着选择日期、时段和座位，确认信息后提交即可完成预约。");
        put("zh-CN", "help.faq2.q", "每天可以预约几次？");
        put("zh-CN", "help.faq2.a", "每位用户每天最多可以预约3个时段。请合理安排您的学习时间，避免浪费座位资源。");
        put("zh-CN", "help.faq3.q", "可以预约明天的座位吗？");
        put("zh-CN", "help.faq3.a", "可以的。系统支持提前预约，您可以选择未来7天内的任意日期进行预约。");
        put("zh-CN", "help.faq4.q", "必须在什么时间签到？");
        put("zh-CN", "help.faq4.a", "您需要在预约开始时间后的15分钟内完成签到。例如，如果您预约的时间是8:00-12:00，则需要在8:00-8:15之间签到。");
        put("zh-CN", "help.faq5.q", "忘记签到会怎样？");
        put("zh-CN", "help.faq5.a", "如果在规定时间内未签到，系统将自动取消您的预约，并记录1次违规。累计违规3次将被禁止预约1天。");
        put("zh-CN", "help.faq6.q", "可以延长使用时间吗？");
        put("zh-CN", "help.faq6.a", "如果您当前使用的座位在您预约时段结束后没有其他人预约，您可以申请延长使用时间。");
        put("zh-CN", "help.faq7.q", "什么情况会被记录违规？");
        put("zh-CN", "help.faq7.a", "以下行为会被记录违规：1) 预约后未按时签到；2) 恶意占座；3) 使用结束后未及时释放座位。每次违规将扣除信用分。");
        put("zh-CN", "help.faq8.q", "违规后会有什么影响？");
        put("zh-CN", "help.faq8.a", "累计违规3次将被禁止预约1天。违规记录会影响您的信用分，信用分过低可能会限制您的预约权限。");
        put("zh-CN", "help.faq9.q", "如何取消预约？");
        put("zh-CN", "help.faq9.a", "在「我的订单」页面找到待签到的订单，点击「取消预约」按钮即可。请注意，已经签到的订单无法取消，只能提前结束使用。");
        put("zh-CN", "help.faq10.q", "网络不好时可以使用吗？");
        put("zh-CN", "help.faq10.a", "需要联网才能预约、签到和同步订单；已打开页面在弱网下可能加载较慢，请检查后端是否已启动。");
        put("zh-CN", "rules.booking.item1", "每位用户每天最多可预约3个时段");
        put("zh-CN", "rules.booking.item2", "预约需提前选择日期和时段");
        put("zh-CN", "rules.booking.item3", "同一时间段不可重复预约");
        put("zh-CN", "rules.booking.item4", "时段未结束且有空位时，可随时预约（含时段进行中）");
        put("zh-CN", "rules.booking.item5", "不可预约已过期的时段");
        put("zh-CN", "rules.booking.item6", "预约成功后将收到通知提醒");
        put("zh-CN", "rules.checkIn.item1", "时段开始前预约：请在时段正式开始前15分钟内签到");
        put("zh-CN", "rules.checkIn.item2", "时段进行中预约：请在预约成功后15分钟内签到");
        put("zh-CN", "rules.checkIn.item3", "超时未签到将自动取消预约并释放座位");
        put("zh-CN", "rules.checkIn.item4", "签到后座位状态变为使用中");
        put("zh-CN", "rules.checkIn.item5", "使用过程中可申请延长时段");
        put("zh-CN", "rules.checkIn.item6", "使用结束后需主动释放座位");
        put("zh-CN", "rules.penalty.item1", "未按时签到记录1次违规");
        put("zh-CN", "rules.penalty.item2", "恶意占座记录1次违规");
        put("zh-CN", "rules.penalty.item3", "未及时释放座位记录1次违规");
        put("zh-CN", "rules.penalty.item4", "累计违规3次禁止预约1天");
        put("zh-CN", "rules.penalty.item5", "违规记录将影响信用分");
        put("zh-CN", "rules.tips.item1", "合理规划学习时间，按需预约");
        put("zh-CN", "rules.tips.item2", "提前5-10分钟到达自习室");
        put("zh-CN", "rules.tips.item3", "保持自习室安静整洁");
        put("zh-CN", "rules.tips.item4", "使用结束后及时释放座位");
        put("zh-CN", "rules.tips.item5", "遵守规则，维护良好信用");
        registerMessagesZhCN();
    }

    private static void registerRulesHelpZhTW() {
        put("zh-TW", "help.cat.booking", "預約相關");
        put("zh-TW", "help.cat.checkIn", "簽到相關");
        put("zh-TW", "help.cat.violations", "違規相關");
        put("zh-TW", "help.cat.other", "其他問題");
        put("zh-TW", "help.faq1.q", "如何預約自習室座位？");
        put("zh-TW", "help.faq1.a", "進入自習室列表，選擇您想要的自習室，點擊進入詳情頁，然後點擊「立即預約」按鈕。接著選擇日期、時段和座位，確認資訊後提交即可完成預約。");
        put("zh-TW", "help.faq2.q", "每天可以預約幾次？");
        put("zh-TW", "help.faq2.a", "每位用戶每天最多可以預約3個時段。請合理安排您的學習時間，避免浪費座位資源。");
        put("zh-TW", "help.faq3.q", "可以預約明天的座位嗎？");
        put("zh-TW", "help.faq3.a", "可以的。系統支持提前預約，您可以選擇未來7天內的任意日期進行預約。");
        put("zh-TW", "help.faq4.q", "必須在什麼時間簽到？");
        put("zh-TW", "help.faq4.a", "您需要在預約開始時間後的15分鐘內完成簽到。例如，如果您預約的時間是8:00-12:00，則需要在8:00-8:15之間簽到。");
        put("zh-TW", "help.faq5.q", "忘記簽到會怎樣？");
        put("zh-TW", "help.faq5.a", "如果在規定時間內未簽到，系統將自動取消您的預約，並記錄1次違規。累計違規3次將被禁止預約1天。");
        put("zh-TW", "help.faq6.q", "可以延長使用時間嗎？");
        put("zh-TW", "help.faq6.a", "如果您當前使用的座位在您預約時段結束後沒有其他人預約，您可以申請延長使用時間。");
        put("zh-TW", "help.faq7.q", "什麼情況會被記錄違規？");
        put("zh-TW", "help.faq7.a", "以下行為會被記錄違規：1) 預約後未按時簽到；2) 惡意佔座；3) 使用結束後未及時釋放座位。每次違規將扣除信用分。");
        put("zh-TW", "help.faq8.q", "違規後會有什麼影響？");
        put("zh-TW", "help.faq8.a", "累計違規3次將被禁止預約1天。違規記錄會影響您的信用分，信用分過低可能會限制您的預約權限。");
        put("zh-TW", "help.faq9.q", "如何取消預約？");
        put("zh-TW", "help.faq9.a", "在「我的訂單」頁面找到待簽到的訂單，點擊「取消預約」按鈕即可。請注意，已經簽到的訂單無法取消，只能提前結束使用。");
        put("zh-TW", "help.faq10.q", "網路不好時可以使用嗎？");
        put("zh-TW", "help.faq10.a", "需要連網才能預約、簽到和同步訂單；已打開頁面在弱網下可能加載較慢，請檢查後端是否已啟動。");
        put("zh-TW", "rules.booking.item1", "每位用戶每天最多可預約3個時段");
        put("zh-TW", "rules.booking.item2", "預約需提前選擇日期和時段");
        put("zh-TW", "rules.booking.item3", "同一時間段不可重複預約");
        put("zh-TW", "rules.booking.item4", "時段未結束且有空位時，可隨時預約（含時段進行中）");
        put("zh-TW", "rules.booking.item5", "不可預約已過期的時段");
        put("zh-TW", "rules.booking.item6", "預約成功後將收到通知提醒");
        put("zh-TW", "rules.checkIn.item1", "時段開始前預約：請在時段正式開始前15分鐘內簽到");
        put("zh-TW", "rules.checkIn.item2", "時段進行中預約：請在預約成功後15分鐘內簽到");
        put("zh-TW", "rules.checkIn.item3", "超時未簽到將自動取消預約並釋放座位");
        put("zh-TW", "rules.checkIn.item4", "簽到後座位狀態變為使用中");
        put("zh-TW", "rules.checkIn.item5", "使用過程中可申請延長時段");
        put("zh-TW", "rules.checkIn.item6", "使用結束後需主動釋放座位");
        put("zh-TW", "rules.penalty.item1", "未按時簽到記錄1次違規");
        put("zh-TW", "rules.penalty.item2", "惡意佔座記錄1次違規");
        put("zh-TW", "rules.penalty.item3", "未及時釋放座位記錄1次違規");
        put("zh-TW", "rules.penalty.item4", "累計違規3次禁止預約1天");
        put("zh-TW", "rules.penalty.item5", "違規記錄將影響信用分");
        put("zh-TW", "rules.tips.item1", "合理規劃學習時間，按需預約");
        put("zh-TW", "rules.tips.item2", "提前5-10分鐘到達自習室");
        put("zh-TW", "rules.tips.item3", "保持自習室安靜整潔");
        put("zh-TW", "rules.tips.item4", "使用結束後及時釋放座位");
        put("zh-TW", "rules.tips.item5", "遵守規則，維護良好信用");
        registerMessagesZhTW();
    }

    private static void registerRulesHelpEnUS() {
        put("en-US", "help.cat.booking", "Booking");
        put("en-US", "help.cat.checkIn", "Check-in");
        put("en-US", "help.cat.violations", "Violations");
        put("en-US", "help.cat.other", "Other");
        put("en-US", "help.faq1.q", "How do I book a seat?");
        put("en-US", "help.faq1.a", "Open the room list, choose a study room, open its details, and tap Book Now. Select date, time slot, and seat, then confirm to complete your booking.");
        put("en-US", "help.faq2.q", "How many slots can I book per day?");
        put("en-US", "help.faq2.a", "Each user may book up to 3 time slots per day. Plan your study time wisely to avoid wasting seats.");
        put("en-US", "help.faq3.q", "Can I book for tomorrow?");
        put("en-US", "help.faq3.a", "Yes. You can book any date within the next 7 days.");
        put("en-US", "help.faq4.q", "When must I check in?");
        put("en-US", "help.faq4.a", "Check in within 15 minutes after your slot starts. For example, for 8:00–12:00, check in between 8:00 and 8:15.");
        put("en-US", "help.faq5.q", "What if I forget to check in?");
        put("en-US", "help.faq5.a", "If you do not check in on time, the booking is cancelled automatically and counts as 1 violation. Three violations block booking for 1 day.");
        put("en-US", "help.faq6.q", "Can I extend my session?");
        put("en-US", "help.faq6.a", "If no one else has booked your seat after your slot ends, you may request an extension.");
        put("en-US", "help.faq7.q", "What counts as a violation?");
        put("en-US", "help.faq7.a", "Violations include: 1) missing check-in; 2) seat hogging; 3) not releasing the seat on time. Each violation lowers your credit score.");
        put("en-US", "help.faq8.q", "What happens after a violation?");
        put("en-US", "help.faq8.a", "Three violations block booking for 1 day. Violations affect your credit score; a low score may limit future bookings.");
        put("en-US", "help.faq9.q", "How do I cancel a booking?");
        put("en-US", "help.faq9.a", "In My Orders, find a pending booking and tap Cancel. Checked-in orders cannot be cancelled; you can only end the session early.");
        put("en-US", "help.faq10.q", "Can I use the app with poor network?");
        put("en-US", "help.faq10.a", "Booking, check-in, and order sync require a network connection. Open pages may load slowly on weak networks; ensure the backend is running.");
        put("en-US", "rules.booking.item1", "Each user may book up to 3 time slots per day");
        put("en-US", "rules.booking.item2", "Select date and time slot before booking");
        put("en-US", "rules.booking.item3", "Cannot book the same time slot twice");
        put("en-US", "rules.booking.item4", "Book anytime while a slot is open and seats are available (including mid-slot)");
        put("en-US", "rules.booking.item5", "Cannot book expired time slots");
        put("en-US", "rules.booking.item6", "You will receive a notification after a successful booking");
        put("en-US", "rules.checkIn.item1", "Pre-slot booking: check in within 15 minutes before the slot starts");
        put("en-US", "rules.checkIn.item2", "Mid-slot booking: check in within 15 minutes after booking");
        put("en-US", "rules.checkIn.item3", "Late check-in cancels the booking and releases the seat");
        put("en-US", "rules.checkIn.item4", "After check-in, the seat status becomes in use");
        put("en-US", "rules.checkIn.item5", "You may request a time extension during use");
        put("en-US", "rules.checkIn.item6", "Release the seat when finished");
        put("en-US", "rules.penalty.item1", "Missing check-in counts as 1 violation");
        put("en-US", "rules.penalty.item2", "Seat hogging counts as 1 violation");
        put("en-US", "rules.penalty.item3", "Failing to release on time counts as 1 violation");
        put("en-US", "rules.penalty.item4", "3 violations block booking for 1 day");
        put("en-US", "rules.penalty.item5", "Violations affect your credit score");
        put("en-US", "rules.tips.item1", "Plan study time and book as needed");
        put("en-US", "rules.tips.item2", "Arrive 5–10 minutes early");
        put("en-US", "rules.tips.item3", "Keep the study room quiet and tidy");
        put("en-US", "rules.tips.item4", "Release the seat promptly when done");
        put("en-US", "rules.tips.item5", "Follow the rules to maintain good credit");
        registerMessagesEnUS();
    }

    private static void registerMessagesZhCN() {
        put("zh-CN", "msg.time.justNow", "刚刚");
        put("zh-CN", "msg.time.minutesAgo2", "2分钟前");
        put("zh-CN", "msg.time.minutesAgo10", "10分钟前");
        put("zh-CN", "msg.time.hoursAgo1", "1小时前");
        put("zh-CN", "msg.time.yesterday", "昨天");
        put("zh-CN", "msg.seatLabel", "%d号");
        put("zh-CN", "msg.duration.default", "本次学习");
        put("zh-CN", "msg.duration.zero", "0分钟");
        put("zh-CN", "msg.cancelReason.user", "您已取消预约");
        put("zh-CN", "msg.cancelReason.admin", "管理员已取消您的预约");
        put("zh-CN", "msg.bookingCreated.title", "预约成功");
        put("zh-CN", "msg.bookingCreated.content", "您已成功预约%s %s，预约时间：%s %s");
        put("zh-CN", "msg.checkIn.title", "签到成功");
        put("zh-CN", "msg.checkIn.content", "您已成功签到%s %s，祝学习愉快！");
        put("zh-CN", "msg.bookingCancelled.title", "预约取消");
        put("zh-CN", "msg.bookingCancelled.content", "%s：%s %s，%s %s");
        put("zh-CN", "msg.studyCompleted.title", "学习完成");
        put("zh-CN", "msg.studyCompleted.content", "您已完成本次学习，%s，继续加油！");
        put("zh-CN", "msg.extended.title", "时段延长");
        put("zh-CN", "msg.extended.content", "您预约的%s座位已延长至 %s");
        put("zh-CN", "msg.checkInReminder.title", "即将签到");
        put("zh-CN", "msg.checkInReminder.content", "您预约的%s座位将在%d分钟后开始，请准时签到");
        put("zh-CN", "msg.checkInStart.title", "签到提醒");
        put("zh-CN", "msg.checkInStart.content", "您预约的%s座位已开始，请立即签到");
        put("zh-CN", "msg.checkInDeadlineReminder.title", "签到提醒");
        put("zh-CN", "msg.checkInDeadlineReminder.content", "您预约的%s座位请在%d分钟内完成签到，逾期将自动取消");
        put("zh-CN", "msg.violationBan.title", "预约受限");
        put("zh-CN", "msg.violationBan.content", "您已累计违规3次，将于 %s 前禁止预约");
        put("zh-CN", "msg.expired.title", "预约过期");
        put("zh-CN", "msg.expired.content", "您预约的%s %s未在规定时间内签到，预约已自动取消");
        put("zh-CN", "msg.noRelease.title", "未及时释放座位");
        put("zh-CN", "msg.noRelease.content", "您预约的%s %s在时段结束后未释放，系统已自动结束订单并记录1次违规");
        registerViolationDetailZhCN();
    }

    private static void registerViolationDetailZhCN() {
        put("zh-CN", "violation.type.missedCheckIn", "未按时签到");
        put("zh-CN", "violation.type.seatHogging", "恶意占座");
        put("zh-CN", "violation.type.noRelease", "未及时释放座位");
        put("zh-CN", "violation.desc.missedCheckIn", "预约座位 %d 号，未在规定时间内签到");
        put("zh-CN", "violation.desc.seatHogging", "恶意占用座位，影响他人预约");
        put("zh-CN", "violation.desc.noRelease", "使用结束后未及时释放座位");
        put("zh-CN", "violation.penalty.once", "记录1次违规");
    }

    private static void registerMessagesZhTW() {
        put("zh-TW", "msg.time.justNow", "剛剛");
        put("zh-TW", "msg.time.minutesAgo2", "2分鐘前");
        put("zh-TW", "msg.time.minutesAgo10", "10分鐘前");
        put("zh-TW", "msg.time.hoursAgo1", "1小時前");
        put("zh-TW", "msg.time.yesterday", "昨天");
        put("zh-TW", "msg.seatLabel", "%d號");
        put("zh-TW", "msg.duration.default", "本次學習");
        put("zh-TW", "msg.duration.zero", "0分鐘");
        put("zh-TW", "msg.cancelReason.user", "您已取消預約");
        put("zh-TW", "msg.cancelReason.admin", "管理員已取消您的預約");
        put("zh-TW", "msg.bookingCreated.title", "預約成功");
        put("zh-TW", "msg.bookingCreated.content", "您已成功預約%s %s，預約時間：%s %s");
        put("zh-TW", "msg.checkIn.title", "簽到成功");
        put("zh-TW", "msg.checkIn.content", "您已成功簽到%s %s，祝學習愉快！");
        put("zh-TW", "msg.bookingCancelled.title", "預約取消");
        put("zh-TW", "msg.bookingCancelled.content", "%s：%s %s，%s %s");
        put("zh-TW", "msg.studyCompleted.title", "學習完成");
        put("zh-TW", "msg.studyCompleted.content", "您已完成本次學習，%s，繼續加油！");
        put("zh-TW", "msg.extended.title", "時段延長");
        put("zh-TW", "msg.extended.content", "您預約的%s座位已延長至 %s");
        put("zh-TW", "msg.checkInReminder.title", "即將簽到");
        put("zh-TW", "msg.checkInReminder.content", "您預約的%s座位將在%d分鐘後開始，請準時簽到");
        put("zh-TW", "msg.checkInStart.title", "簽到提醒");
        put("zh-TW", "msg.checkInStart.content", "您預約的%s座位已開始，請立即簽到");
        put("zh-TW", "msg.checkInDeadlineReminder.title", "簽到提醒");
        put("zh-TW", "msg.checkInDeadlineReminder.content", "您預約的%s座位請在%d分鐘內完成簽到，逾期將自動取消");
        put("zh-TW", "msg.violationBan.title", "預約受限");
        put("zh-TW", "msg.violationBan.content", "您已累計違規3次，將於 %s 前禁止預約");
        put("zh-TW", "msg.expired.title", "預約過期");
        put("zh-TW", "msg.expired.content", "您預約的%s %s未在規定時間內簽到，預約已自動取消");
        put("zh-TW", "msg.noRelease.title", "未及時釋放座位");
        put("zh-TW", "msg.noRelease.content", "您預約的%s %s在時段結束後未釋放，系統已自動結束訂單並記錄1次違規");
        registerViolationDetailZhTW();
    }

    private static void registerViolationDetailZhTW() {
        put("zh-TW", "violation.type.missedCheckIn", "未按時簽到");
        put("zh-TW", "violation.type.seatHogging", "惡意佔座");
        put("zh-TW", "violation.type.noRelease", "未及時釋放座位");
        put("zh-TW", "violation.desc.missedCheckIn", "預約座位 %d 號，未在規定時間內簽到");
        put("zh-TW", "violation.desc.seatHogging", "惡意佔用座位，影響他人預約");
        put("zh-TW", "violation.desc.noRelease", "使用結束後未及時釋放座位");
        put("zh-TW", "violation.penalty.once", "記錄1次違規");
    }

    private static void registerMessagesEnUS() {
        put("en-US", "msg.time.justNow", "Just now");
        put("en-US", "msg.time.minutesAgo2", "2 min ago");
        put("en-US", "msg.time.minutesAgo10", "10 min ago");
        put("en-US", "msg.time.hoursAgo1", "1 hour ago");
        put("en-US", "msg.time.yesterday", "Yesterday");
        put("en-US", "msg.seatLabel", "Seat %d");
        put("en-US", "msg.duration.default", "this session");
        put("en-US", "msg.duration.zero", "0 min");
        put("en-US", "msg.cancelReason.user", "You cancelled the booking");
        put("en-US", "msg.cancelReason.admin", "Admin cancelled your booking");
        put("en-US", "msg.bookingCreated.title", "Booking Confirmed");
        put("en-US", "msg.bookingCreated.content", "You booked %s %s on %s %s.");
        put("en-US", "msg.checkIn.title", "Checked In");
        put("en-US", "msg.checkIn.content", "Checked in at %s %s. Enjoy your study session!");
        put("en-US", "msg.bookingCancelled.title", "Booking Cancelled");
        put("en-US", "msg.bookingCancelled.content", "%s: %s %s, %s %s");
        put("en-US", "msg.studyCompleted.title", "Session Completed");
        put("en-US", "msg.studyCompleted.content", "Session completed (%s). Keep it up!");
        put("en-US", "msg.extended.title", "Time Extended");
        put("en-US", "msg.extended.content", "Your booking at %s has been extended to %s.");
        put("en-US", "msg.checkInReminder.title", "Check-in Reminder");
        put("en-US", "msg.checkInReminder.content", "Your seat at %s starts in %d minutes. Please check in on time.");
        put("en-US", "msg.checkInStart.title", "Check-in Reminder");
        put("en-US", "msg.checkInStart.content", "Your seat at %s has started. Please check in now.");
        put("en-US", "msg.checkInDeadlineReminder.title", "Check-in Reminder");
        put("en-US", "msg.checkInDeadlineReminder.content", "Please check in at %s within %d minutes, or the booking will be cancelled.");
        put("en-US", "msg.violationBan.title", "Booking Restricted");
        put("en-US", "msg.violationBan.content", "You have 3 violations. Booking is blocked until %s.");
        put("en-US", "msg.expired.title", "Booking Expired");
        put("en-US", "msg.expired.content", "%2$s at %1$s was cancelled because check-in was missed.");
        put("en-US", "msg.noRelease.title", "Seat Not Released");
        put("en-US", "msg.noRelease.content",
                "Seat %2$s at %1$s was not released after your slot ended. The session was closed and 1 violation was recorded.");
        registerViolationDetailEnUS();
    }

    private static void registerViolationDetailEnUS() {
        put("en-US", "violation.type.missedCheckIn", "Missed check-in");
        put("en-US", "violation.type.seatHogging", "Seat hogging");
        put("en-US", "violation.type.noRelease", "Seat not released");
        put("en-US", "violation.desc.missedCheckIn", "Seat %d: failed to check in on time");
        put("en-US", "violation.desc.seatHogging", "Seat was hogged and affected other bookings");
        put("en-US", "violation.desc.noRelease", "Seat was not released after use");
        put("en-US", "violation.penalty.once", "Recorded 1 violation");
    }

    private static void putRoom(String lang, int id, String name, String building, String floor,
                                String location, String desc) {
        String prefix = "data.room." + id;
        put(lang, prefix + ".name", name);
        put(lang, prefix + ".building", building);
        put(lang, prefix + ".floor", floor);
        put(lang, prefix + ".location", location);
        put(lang, prefix + ".desc", desc);
    }

    private static void put(String lang, String key, String value) {
        I18nManager.putTranslation(lang, key, value);
    }
}
