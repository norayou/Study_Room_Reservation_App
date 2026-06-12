package com.studyroom.app.config;

import com.studyroom.app.entity.StudyRoom;
import com.studyroom.app.entity.User;
import com.studyroom.app.entity.UserRole;
import com.studyroom.app.repository.StudyRoomRepository;
import com.studyroom.app.repository.UserRepository;
import com.studyroom.app.service.UserDataService;
import com.studyroom.app.util.RoomCatalog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Comparator;
import java.util.List;

/** 首次启动时写入默认自习室、管理员账号等种子数据。 */
@Configuration
public class DataInitializer {

    /** 启动时清理各用户注册前的演示消息与违规数据。 */
    @Bean
    CommandLineRunner purgeLegacyDemoUserData(
            UserRepository userRepository,
            UserDataService userDataService
    ) {
        return args -> userRepository.findAll().forEach(user ->
                userDataService.cleanupLegacyDemoData(user.getId()));
    }

    /** 为缺少 displayName 的历史用户补全昵称。 */
    @Bean
    CommandLineRunner backfillDisplayNames(UserRepository userRepository) {
        return args -> userRepository.findAll().forEach(user -> {
            if (user.getDisplayName() == null || user.getDisplayName().isBlank()) {
                user.setDisplayName("admin".equals(user.getAccount()) ? "管理员" : user.getAccount());
                userRepository.save(user);
            }
        });
    }

    /** 确保存在 admin 管理员账号（首次创建密码见 app.admin.initial-password）。 */
    @Bean
    CommandLineRunner seedAdminUser(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.initial-password}") String initialPassword
    ) {
        return args -> {
            userRepository.findByAccount("admin").ifPresentOrElse(
                    user -> {
                        if (user.getRole() != UserRole.ADMIN) {
                            user.setRole(UserRole.ADMIN);
                            userRepository.save(user);
                        }
                    },
                    () -> {
                        User admin = new User();
                        admin.setAccount("admin");
                        admin.setDisplayName("管理员");
                        admin.setPasswordHash(passwordEncoder.encode(initialPassword));
                        admin.setRole(UserRole.ADMIN);
                        userRepository.save(admin);
                    }
            );
        };
    }

    /** 数据库无自习室时写入 RoomCatalog 默认五间。 */
    @Bean
    CommandLineRunner seedStudyRooms(StudyRoomRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            var defaults = RoomCatalog.defaults();
            saveRoom(repository, defaults.get(0), 60, true, true, true, 85, true);
            saveRoom(repository, defaults.get(1), 40, true, false, true, 70, true);
            saveRoom(repository, defaults.get(2), 50, false, true, true, 24, true);
            saveRoom(repository, defaults.get(3), 45, true, true, false, 78, false);
            saveRoom(repository, defaults.get(4), 30, false, false, true, 67, false);
        };
    }

    /** 为 name 为空的自习室记录回填元数据。 */
    @Bean
    CommandLineRunner backfillStudyRoomMetadata(StudyRoomRepository repository) {
        return args -> {
            List<StudyRoom> rooms = repository.findAll().stream()
                    .sorted(Comparator.comparing(StudyRoom::getId))
                    .toList();
            for (int i = 0; i < rooms.size(); i++) {
                StudyRoom room = rooms.get(i);
                if (room.getName() != null && !room.getName().isBlank()) {
                    continue;
                }
                RoomCatalog.RoomMeta meta = RoomCatalog.metaByIndex(i);
                applyMeta(room, meta);
                repository.save(room);
            }
        };
    }

    /** 按 RoomCatalog 元数据创建并保存一间自习室。 */
    private void saveRoom(
            StudyRoomRepository repository,
            RoomCatalog.RoomMeta meta,
            int total,
            boolean hasSocket,
            boolean isSilent,
            boolean isOpen,
            int heat,
            boolean isHot
    ) {
        StudyRoom room = new StudyRoom();
        applyMeta(room, meta);
        room.setTotalSeats(total);
        room.setHasSocket(hasSocket);
        room.setIsSilent(isSilent);
        room.setIsOpen(isOpen);
        room.setTodayHeat(heat);
        room.setOpenTime("08:00 - 22:00");
        room.setIsHot(isHot);
        repository.save(room);
    }

    /** 将 RoomMeta 名称/位置等字段写入 StudyRoom 实体。 */
    private static void applyMeta(StudyRoom room, RoomCatalog.RoomMeta meta) {
        room.setName(meta.name());
        room.setBuilding(meta.building());
        room.setFloor(meta.floor());
        room.setLocation(meta.location());
        room.setDescription(meta.description());
    }
}
