package com.petservice.backend.config;

import com.petservice.backend.catalog.*;
import com.petservice.backend.appointment.*;
import com.petservice.backend.pet.*;
import com.petservice.backend.user.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;

@Configuration
public class SeedDataConfig {
    @Bean CommandLineRunner seed(UserRepository users, GroomingServiceRepository services,
                                 PetRepository pets, AppointmentRepository appointments,
                                 com.petservice.backend.store.StoreRepository stores,
                                 PasswordEncoder encoder) {
        return args -> {
            if (users.count() == 0) {
                User admin = new User(); admin.setEmail("admin@petservice.local"); admin.setFullName("林店长");
                admin.setPhone("13800000001"); admin.setPasswordHash(encoder.encode("Admin123!")); admin.setRole(com.petservice.backend.user.Role.ADMIN); users.save(admin);
                User demo = new User(); demo.setEmail("user@petservice.local"); demo.setFullName("周小满");
                demo.setPhone("13800000002"); demo.setPasswordHash(encoder.encode("User123!")); demo.setRole(com.petservice.backend.user.Role.USER); users.save(demo);
            }
            if (services.count() == 0) {
                add(services, "基础洗护", "温和洗浴、吹干、基础梳理与耳部清洁。", "日常护理", "#ff8a5c", true, 60, "98.00");
                add(services, "精致造型", "根据毛发状态定制修剪，打造清爽精致造型。", "美容造型", "#ffb03a", true, 90, "168.00");
                add(services, "基础修甲", "快速、温和地完成爪部修剪与基础护理。", "日常护理", "#8fd0b0", false, 20, "58.00");
                add(services, "猫咪安心洗护", "低应激环境下完成洗护、剪甲和毛发护理。", "猫咪护理", "#ff9db8", true, 75, "138.00");
            }
            if (pets.count() == 0) {
                User demo = users.findByEmailIgnoreCase("user@petservice.local").orElseThrow();
                Pet pet = new Pet(); pet.setOwner(demo); pet.setName("豆豆"); pet.setSpecies("狗狗");
                pet.setBreed("比熊"); pet.setAgeYears(3); pet.setWeight("6.8 kg"); pet.setNotes("怕吹风机高档，喜欢鸡肉冻干"); pets.save(pet);
                Pet cat = new Pet(); cat.setOwner(demo); cat.setName("年糕"); cat.setSpecies("猫咪");
                cat.setBreed("英短"); cat.setAgeYears(2); cat.setWeight("4.2 kg"); cat.setNotes("需要准备安抚喷雾"); pets.save(cat);
            }
            if (appointments.count() == 0) {
                User demo = users.findByEmailIgnoreCase("user@petservice.local").orElseThrow();
                Pet pet = pets.findByOwnerIdOrderByName(demo.getId()).get(0);
                GroomingService service = services.findByActiveTrueOrderByName().get(0);
                Appointment appointment = new Appointment(); appointment.setUser(demo); appointment.setPet(pet);
                appointment.setService(service); appointment.setStoreName("滨江旗舰店");
                appointment.setPrice(service.getPrice()); appointment.setStatus(AppointmentStatus.BOOKED);
                appointment.setScheduledAt(Instant.now().plus(2, ChronoUnit.DAYS)); appointment.setNotes("Demo booking");
                appointments.save(appointment);
            }
            if (stores.count() == 0) {
                addStore(stores, "滨江旗舰店", "滨江区江南大道 188 号", "1.2 km", "4.9", "今日余 6");
                addStore(stores, "城西生活馆", "西湖区文三路 68 号", "3.8 km", "4.8", "今日余 3");
                addStore(stores, "东站宠物空间", "上城区新塘路 555 号", "5.1 km", "4.7", "明日可约");
            }
        };
    }
    private void add(GroomingServiceRepository repo, String name, String description, String category,
                     String color, boolean popular, int duration, String price) {
        GroomingService service = new GroomingService(); service.setName(name); service.setDescription(description);
        service.setCategory(category); service.setColor(color); service.setPopular(popular);
        service.setDurationMinutes(duration); service.setPrice(new BigDecimal(price)); service.setActive(true); repo.save(service);
    }
    private void addStore(com.petservice.backend.store.StoreRepository repo, String name, String address,
                          String distance, String rating, String slots) {
        var store = new com.petservice.backend.store.Store();
        store.setName(name); store.setAddress(address); store.setPhone("0571-8888-2098");
        store.setDistance(distance); store.setRating(new BigDecimal(rating)); store.setSlots(slots);
        repo.save(store);
    }
}
