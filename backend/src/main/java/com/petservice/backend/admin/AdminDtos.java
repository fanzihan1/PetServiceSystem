package com.petservice.backend.admin;
public final class AdminDtos {
    private AdminDtos() {}
    public record Stats(long totalUsers, long totalPets, long totalAppointments, long bookedAppointments, long todayAppointments) {}
}
