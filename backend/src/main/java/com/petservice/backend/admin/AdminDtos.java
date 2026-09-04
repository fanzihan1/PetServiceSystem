package com.petservice.backend.admin;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class AdminDtos {
    private AdminDtos() {}
    public record Stats(long totalUsers, long totalPets, long totalAppointments, long bookedAppointments,
                        long todayAppointments, BigDecimal monthRevenue, double completionRate,
                        long activeCustomers, List<TrendPoint> revenueTrend, List<TrendPoint> bookingsTrend,
                        List<ServiceDistribution> distribution) {}
    public record TrendPoint(String label, BigDecimal value) {}
    public record ServiceDistribution(String name, long value) {}
    public record Customer(Long id, String name, String phone, List<String> pets,
                           long visits, BigDecimal spent, Instant lastVisit) {}
}
