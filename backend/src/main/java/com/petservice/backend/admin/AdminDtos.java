package com.petservice.backend.admin;

import com.petservice.backend.appointment.AppointmentDtos;
import com.petservice.backend.pet.PetDtos;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class AdminDtos {
    private AdminDtos() {}

    public record Stats(
            long totalUsers,
            long totalPets,
            long totalAppointments,
            long bookedAppointments,
            long confirmedAppointments,
            long completedAppointments,
            long cancelledAppointments,
            long noShowAppointments,
            long todayAppointments,
            BigDecimal monthRevenue,
            BigDecimal totalRevenue,
            double completionRate,
            double averageRating,
            long reviewCount,
            long activeCustomers,
            List<TrendPoint> revenueTrend,
            List<TrendPoint> bookingsTrend,
            List<ServiceDistribution> distribution,
            List<ServiceDistribution> storeDistribution
    ) {}

    public record TrendPoint(String label, BigDecimal value) {}

    public record ServiceDistribution(String name, long value) {}

    public record Customer(
            Long id,
            String name,
            String email,
            String phone,
            String address,
            Instant createdAt,
            List<String> pets,
            List<PetDtos.Response> petDetails,
            long visits,
            long totalBookings,
            BigDecimal spent,
            Instant lastVisit,
            List<AppointmentDtos.Response> recentAppointments
    ) {}
}
