package com.petservice.backend.config;

import com.petservice.backend.appointment.Appointment;
import com.petservice.backend.appointment.AppointmentRepository;
import com.petservice.backend.appointment.AppointmentStatus;
import com.petservice.backend.catalog.GroomingService;
import com.petservice.backend.catalog.GroomingServiceRepository;
import com.petservice.backend.pet.Pet;
import com.petservice.backend.pet.PetRepository;
import com.petservice.backend.store.Store;
import com.petservice.backend.store.StoreRepository;
import com.petservice.backend.user.Role;
import com.petservice.backend.user.User;
import com.petservice.backend.user.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Configuration
public class SeedDataConfig {
    private static final ZoneId STORE_ZONE = ZoneId.of("Asia/Shanghai");

    @Bean
    CommandLineRunner seed(
            UserRepository users,
            GroomingServiceRepository services,
            PetRepository pets,
            AppointmentRepository appointments,
            StoreRepository stores,
            PasswordEncoder encoder
    ) {
        return args -> {
            User admin = ensureUser(users, encoder, "admin@petservice.local", "林店长", "13800000001",
                    "杭州市滨江区江南大道 188 号", "Admin123!", Role.ADMIN);
            User demo = ensureUser(users, encoder, "user@petservice.local", "周小满", "13800000002",
                    "杭州市滨江区星耀城二期 3 幢 1202", "User123!", Role.USER);
            User customer2 = ensureUser(users, encoder, "chen.yuan@petservice.local", "陈予安", "13957102201",
                    "杭州市西湖区文三路华星公寓 804", "User123!", Role.USER);
            User customer3 = ensureUser(users, encoder, "su.wanqing@petservice.local", "苏晚晴", "13758206618",
                    "杭州市上城区新塘路都会公馆 5-1601", "User123!", Role.USER);

            GroomingService basicBath = ensureService(services, "基础洗护",
                    "温和氨基酸香波洗浴、恒温柔风吹干、全身毛发梳理与耳道基础清洁。",
                    "日常护理", "#1f715b", true, 60, "98.00");
            GroomingService styling = ensureService(services, "精致造型",
                    "根据犬种骨相与毛发状态定制全身手剪造型，含基础洗护、修甲与清耳。",
                    "美容造型", "#d99429", true, 90, "168.00");
            GroomingService nailTrim = ensureService(services, "基础修甲",
                    "快速、温和完成指甲修剪磨圆、脚底毛修整与肉垫滋润护理。",
                    "日常护理", "#5c88b5", false, 25, "58.00");
            GroomingService catCare = ensureService(services, "猫咪安心洗护",
                    "独立低应激猫房费洛蒙安抚，完成无麻醉温和洗护、剪甲与去浮毛护理。",
                    "猫咪护理", "#d47479", true, 75, "138.00");
            GroomingService spaCare = ensureService(services, "草本精油SPA奢护",
                    "天然植物精油微泡按摩浴，深层舒缓敏感肌、亮泽被毛并持久留香。",
                    "SPA奢护", "#2a9d8f", true, 75, "198.00");
            ensureService(services, "洁齿护爪清爽套餐",
                    "植物酵素口腔抑菌清洁搭配足底修毛、甲缘精修与乳木果肉垫养护。",
                    "专项护理", "#6d9886", false, 35, "78.00");

            ensureStore(stores, "滨江旗舰店", "滨江区江南大道 188 号", "0571-8888-2098",
                    "1.2 km", "4.9", "今日余 6", "09:00-19:00", 4, "林知夏",
                    "配备独立猫咪低应激洗护舱、恒温静音烘干房与全景透明观察窗，支持全品类洗护造型。");
            ensureStore(stores, "城西生活馆", "西湖区文三路 68 号", "0571-8765-3312",
                    "3.8 km", "4.8", "今日余 4", "09:00-19:00", 3, "许清禾",
                    "社区友好型绿植护理空间，主打草本精油SPA与老年犬猫温柔慢节奏洗护专席。");
            ensureStore(stores, "东站宠物空间", "上城区新塘路 555 号", "0571-8602-7790",
                    "5.1 km", "4.8", "今日余 5", "09:00-19:00", 3, "王砚礼",
                    "毗邻枢纽交通，设有宽敞主宠休息区、独立消毒操作台与小型宠轻柔护理专区。");

            Pet doudou = ensurePet(pets, demo, "豆豆", "狗狗", "比熊", 3, 4, "6.8 kg", "弟弟", true,
                    "怕吹风机高档，喜欢鸡肉冻干，耳道偏敏感请轻柔清洁");
            Pet niangao = ensurePet(pets, demo, "年糕", "猫咪", "英短银渐层", 2, 2, "4.2 kg", "妹妹", true,
                    "需要提前准备费洛蒙安抚喷雾，剪指甲很乖");
            Pet kaka = ensurePet(pets, customer2, "卡卡", "狗狗", "柯基", 4, 0, "11.5 kg", "弟弟", true,
                    "换毛季底毛较厚，喜欢温水按摩");
            Pet tuanzi = ensurePet(pets, customer3, "团子", "猫咪", "布偶猫", 1, 8, "4.6 kg", "妹妹", false,
                    "长毛易打结，腋下和尾根需重点开结");

            if (appointments.countByStatus(AppointmentStatus.COMPLETED) == 0) {
                LocalDate today = LocalDate.now(STORE_ZONE);

                seedCompleted(appointments, demo, doudou, styling, "滨江旗舰店",
                        atTime(today.minusDays(5), 10, 30),
                        "希望修剪成圆润棉花糖头型，耳朵留长一点",
                        "已完成萌系圆头手剪造型，耳道清爽无异味，脚底毛与指甲均已磨圆，豆豆全程配合度很高！建议 3-4 周后复洗。",
                        5, "造型师手艺太稳了！豆豆剪完像小棉花糖一样，回来一点应激都没有，护理小结也很贴心。");

                seedCompleted(appointments, demo, niangao, catCare, "滨江旗舰店",
                        atTime(today.minusDays(3), 14, 0),
                        "猫咪第一次出门洗澡，麻烦安排安静猫房",
                        "独立猫房费洛蒙安抚后顺利洗护，梳出较多浮毛，下巴轻微黑下巴已温和清洁，建议日常换用陶瓷水碗。",
                        5, "全程透明玻璃可以看到美容师超级温柔，没有强行保定，年糕吹干的时候居然睡着了！");

                seedCompleted(appointments, customer2, kaka, spaCare, "城西生活馆",
                        atTime(today.minusDays(4), 11, 0),
                        "最近掉毛比较多，做个深层去浮毛SPA",
                        "使用雪松燕麦精油微泡浴并配合排梳深层去底毛，皮肤状态健康无红疹，肉垫已涂抹护爪膏。",
                        5, "城西店环境很舒服，做完SPA毛发蓬松发亮，回家掉毛明显少了一大半，非常推荐。");

                seedCompleted(appointments, customer3, tuanzi, catCare, "东站宠物空间",
                        atTime(today.minusDays(2), 15, 30),
                        "围脖和肚皮有几个小毛结，请温柔开结",
                        "手工无痛开结完成，保留了围脖丰盈毛量，耳廓和趾间清洁完毕。",
                        5, "本来担心毛结要剃掉，结果美容师一点点耐心梳开了，团子颜值重回巅峰！");

                seedCompleted(appointments, customer2, kaka, nailTrim, "城西生活馆",
                        atTime(today.minusDays(1), 16, 0),
                        "常规修甲磨圆",
                        "四肢指甲修剪并精细打磨圆滑，足底防滑毛已修整。",
                        4, "修剪速度很快，不用排队，店员还送了一小包冻干零食。");

                seedCompleted(appointments, demo, doudou, basicBath, "滨江旗舰店",
                        atTime(today, 9, 30),
                        "周末出去草坪玩脏了，常规洗护",
                        "草籽与泥渍已彻底洗净，使用低风速恒温吹干，奖励了两颗鸡肉冻干。",
                        5, "一如既往的省心，早上送去中午就能接回香喷喷的小狗。");

                // Ensure at least one clean upcoming appointment within business hours
                Appointment upcoming = new Appointment();
                upcoming.setUser(demo);
                upcoming.setPet(doudou);
                upcoming.setService(styling);
                upcoming.setStoreName("滨江旗舰店");
                upcoming.setPrice(styling.getPrice());
                upcoming.setStatus(AppointmentStatus.CONFIRMED);
                upcoming.setScheduledAt(atTime(today.plusDays(2), 14, 0));
                upcoming.setNotes("准备拍生日写真，麻烦修剪精致一些，怕吹风机高档");
                appointments.save(upcoming);

                Appointment pendingToday = new Appointment();
                pendingToday.setUser(customer3);
                pendingToday.setPet(tuanzi);
                pendingToday.setService(spaCare);
                pendingToday.setStoreName("滨江旗舰店");
                pendingToday.setPrice(spaCare.getPrice());
                pendingToday.setStatus(AppointmentStatus.BOOKED);
                pendingToday.setScheduledAt(atTime(today.plusDays(1), 11, 0));
                pendingToday.setNotes("预约精油亮毛SPA，请提前开好安抚香薰");
                appointments.save(pendingToday);
            }
            // Keep unused reference clean
            if (admin.getAddress() == null) {
                admin.setAddress("杭州市滨江区江南大道 188 号");
                users.save(admin);
            }
        };
    }

    private Instant atTime(LocalDate date, int hour, int minute) {
        return ZonedDateTime.of(date, LocalTime.of(hour, minute), STORE_ZONE).toInstant();
    }

    private User ensureUser(UserRepository users, PasswordEncoder encoder, String email, String fullName,
                            String phone, String address, String rawPassword, Role role) {
        return users.findByEmailIgnoreCase(email).map(existing -> {
            if (existing.getAddress() == null || existing.getAddress().isBlank()) {
                existing.setAddress(address);
                return users.save(existing);
            }
            return existing;
        }).orElseGet(() -> {
            String safePhone = users.findByPhone(phone).isPresent()
                    ? "136" + String.format("%08d", Math.abs(email.hashCode()) % 100_000_000)
                    : phone;
            User u = new User();
            u.setEmail(email);
            u.setFullName(fullName);
            u.setPhone(safePhone);
            u.setAddress(address);
            u.setPasswordHash(encoder.encode(rawPassword));
            u.setRole(role);
            return users.save(u);
        });
    }

    private GroomingService ensureService(GroomingServiceRepository repo, String name, String description,
                                          String category, String color, boolean popular, int duration, String price) {
        return repo.findByNameIgnoreCase(name).orElseGet(() -> {
            GroomingService s = new GroomingService();
            s.setName(name);
            s.setDescription(description);
            s.setCategory(category);
            s.setColor(color);
            s.setPopular(popular);
            s.setDurationMinutes(duration);
            s.setPrice(new BigDecimal(price));
            s.setActive(true);
            return repo.save(s);
        });
    }

    private Store ensureStore(StoreRepository repo, String name, String address, String phone,
                              String distance, String rating, String slots, String businessHours,
                              int capacity, String managerName, String description) {
        return repo.findByNameIgnoreCase(name).map(existing -> {
            boolean dirty = false;
            if (existing.getManagerName() == null || existing.getManagerName().isBlank()) {
                existing.setManagerName(managerName);
                dirty = true;
            }
            if (existing.getDescription() == null || existing.getDescription().isBlank()) {
                existing.setDescription(description);
                dirty = true;
            }
            if (existing.getBusinessHours() == null || existing.getBusinessHours().isBlank()) {
                existing.setBusinessHours(businessHours);
                dirty = true;
            }
            if (existing.getCapacity() == null || existing.getCapacity() <= 0) {
                existing.setCapacity(capacity);
                dirty = true;
            }
            return dirty ? repo.save(existing) : existing;
        }).orElseGet(() -> {
            Store store = new Store();
            store.setName(name);
            store.setAddress(address);
            store.setPhone(phone);
            store.setDistance(distance);
            store.setRating(new BigDecimal(rating));
            store.setSlots(slots);
            store.setBusinessHours(businessHours);
            store.setCapacity(capacity);
            store.setActive(true);
            store.setManagerName(managerName);
            store.setDescription(description);
            return repo.save(store);
        });
    }

    private Pet ensurePet(PetRepository repo, User owner, String name, String species, String breed,
                          int ageYears, int ageMonths, String weight, String gender, boolean sterilized, String notes) {
        List<Pet> ownerPets = repo.findByOwnerIdOrderByName(owner.getId());
        return ownerPets.stream()
                .filter(p -> p.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> {
                    Pet p = new Pet();
                    p.setOwner(owner);
                    p.setName(name);
                    p.setSpecies(species);
                    p.setBreed(breed);
                    p.setAgeYears(ageYears);
                    p.setAgeMonths(ageMonths);
                    p.setWeight(weight);
                    p.setGender(gender);
                    p.setSterilized(sterilized);
                    p.setNotes(notes);
                    return repo.save(p);
                });
    }

    private void seedCompleted(AppointmentRepository repo, User user, Pet pet, GroomingService service,
                               String storeName, Instant scheduledAt, String notes, String groomerNote,
                               int rating, String reviewComment) {
        Appointment a = new Appointment();
        a.setUser(user);
        a.setPet(pet);
        a.setService(service);
        a.setStoreName(storeName);
        a.setPrice(service.getPrice());
        a.setStatus(AppointmentStatus.COMPLETED);
        a.setScheduledAt(scheduledAt);
        a.setNotes(notes);
        a.setGroomerNote(groomerNote);
        a.setRating(rating);
        a.setReviewComment(reviewComment);
        a.setReviewedAt(scheduledAt.plusSeconds(7200));
        repo.save(a);
    }
}
