package com.petservice.backend.pet;

import com.petservice.backend.security.CurrentUser;
import com.petservice.backend.user.UserRepository;
import com.petservice.backend.appointment.AppointmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class PetService {
    private final PetRepository pets; private final UserRepository users;
    private final AppointmentRepository appointments; private final CurrentUser current;
    public PetService(PetRepository pets, UserRepository users, AppointmentRepository appointments, CurrentUser current) {
        this.pets=pets; this.users=users; this.appointments=appointments; this.current=current;
    }
    public List<PetDtos.Response> list() { return pets.findByOwnerIdOrderByName(current.id()).stream().map(this::view).toList(); }
    @Transactional public PetDtos.Response create(PetDtos.Request request) {
        Pet pet = new Pet(); pet.setOwner(users.getReferenceById(current.id())); apply(pet, request); return view(pets.save(pet));
    }
    @Transactional public PetDtos.Response update(Long id, PetDtos.Request request) {
        Pet pet = owned(id); apply(pet, request); return view(pet);
    }
    @Transactional public void delete(Long id) {
        Pet pet = owned(id);
        if (appointments.existsByPetId(id)) throw new IllegalArgumentException("该宠物已有预约记录，无法删除档案");
        pets.delete(pet);
    }
    private Pet owned(Long id) { return pets.findById(id).filter(p -> p.getOwner().getId().equals(current.id())).orElseThrow(() -> new IllegalArgumentException("Pet not found")); }
    private void apply(Pet p, PetDtos.Request r) {
        p.setName(r.name().trim()); p.setSpecies(r.species().trim());
        p.setBreed(r.breed() == null ? null : r.breed().trim()); p.setAgeYears(r.ageYears());
        p.setWeight(r.weight() == null ? null : r.weight().trim());
        p.setNotes(r.notes() == null ? null : r.notes().trim());
    }
    private PetDtos.Response view(Pet p) { return new PetDtos.Response(p.getId(),p.getName(),p.getSpecies(),p.getBreed(),p.getAgeYears(),p.getWeight(),p.getNotes()); }
}
