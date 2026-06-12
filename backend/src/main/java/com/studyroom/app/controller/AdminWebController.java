package com.studyroom.app.controller;

import com.studyroom.app.admin.AdminWebSession;
import com.studyroom.app.dto.CreateStudyRoomRequest;
import com.studyroom.app.dto.CreateUserRequest;
import com.studyroom.app.dto.LoginRequest;
import com.studyroom.app.dto.PublishMessageRequest;
import com.studyroom.app.dto.UpdateStudyRoomRequest;
import com.studyroom.app.dto.UpdateUserRequest;
import com.studyroom.app.entity.UserRole;
import com.studyroom.app.exception.BusinessException;
import com.studyroom.app.dto.CreateViolationRequest;
import com.studyroom.app.dto.CreateContentRequest;
import com.studyroom.app.dto.UpdateViolationRequest;
import com.studyroom.app.dto.UpdateContentRequest;
import com.studyroom.app.service.AdminService;
import com.studyroom.app.service.AuthService;
import com.studyroom.app.service.AppContentService;
import com.studyroom.app.service.ViolationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Thymeleaf 管理后台：页面渲染与表单提交（/admin/**）。 */
@Controller
@RequestMapping("/admin")
public class AdminWebController {

    private final AuthService authService;
    private final AdminService adminService;
    private final ViolationService violationService;
    private final AppContentService appContentService;

    public AdminWebController(
            AuthService authService,
            AdminService adminService,
            ViolationService violationService,
            AppContentService appContentService
    ) {
        this.authService = authService;
        this.adminService = adminService;
        this.violationService = violationService;
        this.appContentService = appContentService;
    }

    /** 管理员登录页；已登录则跳转仪表盘。 */
    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (AdminWebSession.isLoggedIn(session)) {
            return "redirect:/admin";
        }
        return "admin/login";
    }

    /** 校验管理员账号并写入 HttpSession。 */
    @PostMapping("/login")
    public String loginSubmit(
            @RequestParam String account,
            @RequestParam String password,
            HttpSession session,
            Model model
    ) {
        try {
            LoginRequest loginRequest = new LoginRequest();
            loginRequest.setAccount(account.trim());
            loginRequest.setPassword(password);
            var response = authService.login(loginRequest);
            if (!UserRole.ADMIN.name().equals(response.getRole())) {
                model.addAttribute("error", "该账号无管理员权限");
                model.addAttribute("account", account);
                return "admin/login";
            }
            AdminWebSession.login(session, response.getUserId(), response.getAccount());
            return "redirect:/admin";
        } catch (BusinessException ex) {
            model.addAttribute("error", "账号或密码错误");
            model.addAttribute("account", account);
            return "admin/login";
        }
    }

    /** 清除会话并返回登录页。 */
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        AdminWebSession.logout(session);
        return "redirect:/admin/login";
    }

    /** 轻量心跳：页面打开时定期请求以续期 HttpSession（最长仍不超过登录后 12 小时）。 */
    @GetMapping("/session/ping")
    @ResponseBody
    public Map<String, Boolean> sessionPing(HttpSession session) {
        if (!AdminWebSession.isLoggedIn(session)) {
            return Map.of("ok", false);
        }
        AdminWebSession.touch(session);
        return Map.of("ok", true);
    }

    /** 仪表盘：统计与自习室利用率。 */
    @GetMapping({"", "/"})
    public String dashboard(Model model) {
        model.addAttribute("stats", adminService.getStats());
        model.addAttribute("utilization", adminService.getRoomUtilization());
        model.addAttribute("activeNav", "dashboard");
        return "admin/dashboard";
    }

    /** 用户管理列表页。 */
    @GetMapping("/users")
    public String users(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("users", adminService.listUsers(q));
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("activeNav", "users");
        return "admin/users";
    }

    /** 表单创建用户。 */
    @PostMapping("/users")
    public String createUser(
            @RequestParam String account,
            @RequestParam String displayName,
            @RequestParam String password,
            @RequestParam(defaultValue = "USER") String role,
            @RequestParam(required = false) String q,
            RedirectAttributes redirectAttributes
    ) {
        try {
            CreateUserRequest request = new CreateUserRequest();
            request.setAccount(account);
            request.setDisplayName(displayName);
            request.setPassword(password);
            request.setRole(role);
            adminService.createUser(request);
            redirectAttributes.addFlashAttribute("message", "用户已创建");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectUsers(q);
    }

    /** 更新用户资料或密码。 */
    @PostMapping("/users/{id}/update")
    public String updateUser(
            @PathVariable Long id,
            @RequestParam(required = false) String displayName,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String password,
            @RequestParam(required = false) String q,
            RedirectAttributes redirectAttributes
    ) {
        try {
            UpdateUserRequest request = new UpdateUserRequest();
            request.setDisplayName(displayName);
            request.setRole(role);
            request.setPassword(password);
            adminService.updateUser(id, request);
            redirectAttributes.addFlashAttribute("message", "用户信息已更新");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectUsers(q);
    }

    /** 删除用户（当前操作员 id 来自 Session）。 */
    @PostMapping("/users/{id}/delete")
    public String deleteUser(
            @PathVariable Long id,
            @RequestParam(required = false) String q,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Long operatorId = (Long) session.getAttribute(AdminWebSession.ADMIN_USER_ID);
            adminService.deleteUser(id, operatorId);
            redirectAttributes.addFlashAttribute("message", "用户已删除");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectUsers(q);
    }

    /** 订单列表（可按状态、自习室筛选）。 */
    @GetMapping("/orders")
    public String orders(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long roomId,
            Model model
    ) {
        model.addAttribute("orders", adminService.listOrders(status, roomId));
        model.addAttribute("rooms", adminService.listRooms());
        model.addAttribute("status", status == null ? "" : status);
        model.addAttribute("roomId", roomId);
        model.addAttribute("activeNav", "orders");
        return "admin/orders";
    }

    /** 订单列表 JSON，供管理页自动刷新（沿用 Session 登录态）。 */
    @GetMapping("/orders/data")
    @ResponseBody
    public Map<String, Object> ordersData(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long roomId
    ) {
        List<com.studyroom.app.dto.AdminOrderDto> orders = adminService.listOrders(status, roomId);
        return Map.of(
                "items", orders,
                "count", orders.size(),
                "updatedAt", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        );
    }

    /** 批量取消选中订单。 */
    @PostMapping("/orders/batch-cancel")
    public String batchCancelOrders(
            @RequestParam(required = false) List<Long> orderIds,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long roomId,
            RedirectAttributes redirectAttributes
    ) {
        try {
            int count = adminService.batchCancelOrders(orderIds);
            redirectAttributes.addFlashAttribute("message", "已批量取消 " + count + " 个订单");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectOrders(status, roomId);
    }

    /** 取消单笔预约。 */
    @PostMapping("/orders/{id}/cancel")
    public String cancelOrder(
            @PathVariable Long id,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long roomId,
            RedirectAttributes redirectAttributes
    ) {
        try {
            adminService.cancelOrder(id);
            redirectAttributes.addFlashAttribute("message", "预约已取消");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectOrders(status, roomId);
    }

    /** 自习室管理列表页。 */
    @GetMapping("/rooms")
    public String rooms(Model model) {
        model.addAttribute("rooms", adminService.listRooms());
        model.addAttribute("activeNav", "rooms");
        return "admin/rooms";
    }

    /** 表单新增自习室。 */
    @PostMapping("/rooms")
    public String createRoom(
            HttpServletRequest httpRequest,
            @RequestParam String name,
            @RequestParam String building,
            @RequestParam String floor,
            @RequestParam String location,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String coverImageUrl,
            @RequestParam int totalSeats,
            @RequestParam(defaultValue = "08:00 - 22:00") String openTime,
            RedirectAttributes redirectAttributes
    ) {
        try {
            CreateStudyRoomRequest request = new CreateStudyRoomRequest();
            request.setName(name);
            request.setBuilding(building);
            request.setFloor(floor);
            request.setLocation(location);
            request.setDescription(description);
            request.setCoverImageUrl(coverImageUrl);
            request.setTotalSeats(totalSeats);
            request.setHasSocket(lastCheckboxValue(httpRequest, "hasSocket", true));
            request.setIsSilent(lastCheckboxValue(httpRequest, "isSilent", true));
            request.setIsOpen(lastCheckboxValue(httpRequest, "isOpen", true));
            request.setOpenTime(openTime);
            request.setIsHot(lastCheckboxValue(httpRequest, "isHot", false));
            adminService.createRoom(request);
            redirectAttributes.addFlashAttribute("message", "自习室已创建，Android 端刷新即可看到");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/rooms";
    }

    /** 更新自习室元数据。 */
    @PostMapping("/rooms/{id}/update")
    public String updateRoom(
            HttpServletRequest httpRequest,
            @PathVariable Long id,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String building,
            @RequestParam(required = false) String floor,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String coverImageUrl,
            @RequestParam(required = false) Integer totalSeats,
            @RequestParam(required = false) String openTime,
            RedirectAttributes redirectAttributes
    ) {
        try {
            UpdateStudyRoomRequest request = new UpdateStudyRoomRequest();
            request.setName(name);
            request.setBuilding(building);
            request.setFloor(floor);
            request.setLocation(location);
            request.setDescription(description);
            request.setCoverImageUrl(coverImageUrl);
            request.setTotalSeats(totalSeats);
            request.setHasSocket(lastCheckboxValue(httpRequest, "hasSocket", null));
            request.setIsSilent(lastCheckboxValue(httpRequest, "isSilent", null));
            request.setIsOpen(lastCheckboxValue(httpRequest, "isOpen", null));
            request.setOpenTime(openTime);
            request.setIsHot(lastCheckboxValue(httpRequest, "isHot", null));
            adminService.updateRoom(id, request);
            redirectAttributes.addFlashAttribute("message", "自习室信息已更新");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/rooms";
    }

    /** 删除自习室。 */
    @PostMapping("/rooms/{id}/delete")
    public String deleteRoom(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            adminService.deleteRoom(id);
            redirectAttributes.addFlashAttribute("message", "自习室已删除");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/rooms";
    }

    /** 切换自习室开放/关闭状态。 */
    @PostMapping("/rooms/{id}/toggle-open")
    public String toggleRoomOpen(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            var rooms = adminService.listRooms();
            var room = rooms.stream().filter(r -> r.getId().equals(id)).findFirst()
                    .orElseThrow(() -> new BusinessException("自习室不存在"));
            var request = new UpdateStudyRoomRequest();
            request.setIsOpen(!Boolean.TRUE.equals(room.getIsOpen()));
            var updated = adminService.updateRoom(id, request);
            redirectAttributes.addFlashAttribute(
                    "message",
                    Boolean.TRUE.equals(updated.getIsOpen()) ? "自习室已开放" : "自习室已关闭"
            );
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/rooms";
    }

    /** 站内消息列表与群发页。 */
    @GetMapping("/messages")
    public String messages(Model model) {
        model.addAttribute("users", adminService.listUsers());
        model.addAttribute("messages", adminService.listMessages());
        model.addAttribute("activeNav", "messages");
        return "admin/messages";
    }

    /** 向指定或全部用户发送站内消息。 */
    @PostMapping("/messages/publish")
    public String publishMessage(
            @RequestParam(required = false) Long userId,
            @RequestParam String type,
            @RequestParam String title,
            @RequestParam String content,
            RedirectAttributes redirectAttributes
    ) {
        try {
            PublishMessageRequest request = new PublishMessageRequest();
            request.setUserId(userId);
            request.setType(type);
            request.setTitle(title);
            request.setContent(content);
            int count = adminService.publishMessage(request);
            redirectAttributes.addFlashAttribute("message", "消息已发送给 " + count + " 位用户");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/messages";
    }

    /** 删除单条站内消息。 */
    @PostMapping("/messages/{id}/delete")
    public String deleteMessage(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            adminService.deleteMessage(id);
            redirectAttributes.addFlashAttribute("message", "消息已删除");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/messages";
    }

    /** 违规记录管理页。 */
    @GetMapping("/violations")
    public String violations(Model model) {
        model.addAttribute("violations", adminService.listViolations());
        model.addAttribute("users", adminService.listUsers());
        model.addAttribute("activeNav", "violations");
        return "admin/violations";
    }

    /** 手工录入违规记录。 */
    @PostMapping("/violations")
    public String createViolation(
            @RequestParam Long userId,
            @RequestParam String type,
            @RequestParam String description,
            @RequestParam String date,
            @RequestParam String time,
            @RequestParam String penalty,
            @RequestParam(defaultValue = "pending") String status,
            RedirectAttributes redirectAttributes
    ) {
        try {
            CreateViolationRequest request = new CreateViolationRequest();
            request.setUserId(userId);
            request.setType(type);
            request.setDescription(description);
            request.setDate(date);
            request.setTime(time);
            request.setPenalty(penalty);
            request.setStatus(status);
            violationService.create(request);
            redirectAttributes.addFlashAttribute("message", "违规记录已创建");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/violations";
    }

    /** 更新违规记录。 */
    @PostMapping("/violations/{id}/update")
    public String updateViolation(
            @PathVariable Long id,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String time,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String penalty,
            RedirectAttributes redirectAttributes
    ) {
        try {
            UpdateViolationRequest request = new UpdateViolationRequest();
            request.setType(type);
            request.setDescription(description);
            request.setDate(date);
            request.setTime(time);
            request.setStatus(status);
            request.setPenalty(penalty);
            violationService.update(id, request);
            redirectAttributes.addFlashAttribute("message", "违规记录已更新");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/violations";
    }

    /** 删除违规记录。 */
    @PostMapping("/violations/{id}/delete")
    public String deleteViolation(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            violationService.delete(id);
            redirectAttributes.addFlashAttribute("message", "违规记录已删除");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/violations";
    }

    /** 原内容管理入口，跳转到帮助中心。 */
    @GetMapping("/content")
    public String content() {
        return "redirect:/admin/content/help";
    }

    /** 帮助中心 FAQ 管理。 */
    @GetMapping("/content/help")
    public String contentHelp(Model model) {
        model.addAttribute("helpGroups", appContentService.listByCategory("help_header"));
        model.addAttribute("helpItems", appContentService.listByCategory("help"));
        model.addAttribute("helpSections", appContentService.listHelpSectionTitles());
        model.addAttribute("activeNav", "content-help");
        return "admin/content-help";
    }

    /** 预约规则管理（区块标题 + 规则条目）。 */
    @GetMapping("/content/rules")
    public String contentRules(Model model) {
        model.addAttribute("ruleHeaders", appContentService.listByCategory("rules_header"));
        model.addAttribute("ruleItems", appContentService.listByCategory("rules"));
        model.addAttribute("ruleSections", appContentService.listRuleSectionTitles());
        model.addAttribute("activeNav", "content-rules");
        return "admin/content-rules";
    }

    /** 新增 App 内容条目。 */
    @PostMapping("/content")
    public String createContent(
            @RequestParam String category,
            @RequestParam(required = false) String sectionTitle,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String body,
            @RequestParam(defaultValue = "0") int sortOrder,
            @RequestParam(required = false) String styleKey,
            RedirectAttributes redirectAttributes
    ) {
        try {
            CreateContentRequest request = new CreateContentRequest();
            request.setCategory(category);
            request.setSectionTitle(sectionTitle);
            request.setTitle(title);
            request.setBody(body);
            request.setSortOrder(sortOrder);
            request.setStyleKey(styleKey);
            appContentService.create(request);
            redirectAttributes.addFlashAttribute("message", "内容已创建");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectContentPage(category);
    }

    /** 更新内容条目。 */
    @PostMapping("/content/{id}/update")
    public String updateContent(
            @PathVariable Long id,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String sectionTitle,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String body,
            @RequestParam(required = false) Integer sortOrder,
            @RequestParam(required = false) String styleKey,
            RedirectAttributes redirectAttributes
    ) {
        try {
            UpdateContentRequest request = new UpdateContentRequest();
            request.setCategory(category);
            request.setSectionTitle(sectionTitle);
            request.setTitle(title);
            request.setBody(body);
            request.setSortOrder(sortOrder);
            request.setStyleKey(styleKey);
            appContentService.update(id, request);
            redirectAttributes.addFlashAttribute("message", "内容已更新");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectContentPage(resolveContentCategory(category, id));
    }

    /** 删除内容条目。 */
    @PostMapping("/content/{id}/delete")
    public String deleteContent(
            @PathVariable Long id,
            @RequestParam(required = false) String category,
            RedirectAttributes redirectAttributes
    ) {
        String redirectCategory = resolveContentCategory(category, id);
        try {
            appContentService.delete(id);
            redirectAttributes.addFlashAttribute("message", "内容已删除");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectContentPage(redirectCategory);
    }

    private String resolveContentCategory(String category, Long id) {
        if (category != null && !category.isBlank()) {
            return category.trim();
        }
        return appContentService.getById(id).getCategory();
    }

    private static String redirectContentPage(String category) {
        if ("help".equals(category) || "help_header".equals(category)) {
            return "redirect:/admin/content/help";
        }
        if ("rules".equals(category) || "rules_header".equals(category)) {
            return "redirect:/admin/content/rules";
        }
        return "redirect:/admin/content/help";
    }

    /** 用户列表重定向，保留搜索关键字 q。 */
    private static String redirectUsers(String q) {
        if (q != null && !q.isBlank()) {
            return "redirect:/admin/users?q=" + URLEncoder.encode(q.trim(), StandardCharsets.UTF_8);
        }
        return "redirect:/admin/users";
    }

    /**
     * 管理端表单中复选框常与 {@code <input type="hidden" value="false">} 成对出现；
     * 勾选时会同时提交 false 与 true，Spring 默认可能取第一个导致「热门」被误关。
     */
    private static boolean lastCheckboxValue(HttpServletRequest request, String name, boolean defaultValue) {
        String[] values = request.getParameterValues(name);
        if (values == null || values.length == 0) {
            return defaultValue;
        }
        return Boolean.parseBoolean(values[values.length - 1]);
    }

    private static Boolean lastCheckboxValue(HttpServletRequest request, String name, Boolean defaultValue) {
        String[] values = request.getParameterValues(name);
        if (values == null || values.length == 0) {
            return defaultValue;
        }
        return Boolean.parseBoolean(values[values.length - 1]);
    }

    /** 订单列表重定向，保留筛选参数。 */
    private static String redirectOrders(String status, Long roomId) {
        StringBuilder url = new StringBuilder("redirect:/admin/orders");
        boolean hasParam = false;
        if (status != null && !status.isBlank()) {
            url.append(hasParam ? "&" : "?").append("status=").append(status);
            hasParam = true;
        }
        if (roomId != null) {
            url.append(hasParam ? "&" : "?").append("roomId=").append(roomId);
        }
        return url.toString();
    }
}
