package com.petservice.backend.pet;

import com.petservice.backend.appointment.AppointmentRepository;
import com.petservice.backend.common.NotFoundException;
import com.petservice.backend.security.CurrentUser;
import com.petservice.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PetService {
    private final PetRepository pets;
    private final UserRepository users;
    private final AppointmentRepository appointments;
    private final CurrentUser current;

    public PetService(PetRepository pets, UserRepository users, AppointmentRepository appointments, CurrentUser current) {
        this.pets = pets;
        this.users = users;
        this.appointments = appointments;
        this.current = current;
    }

    @Transactional(readOnly = true)
    public List<PetDtos.Response> list() {
        return listByOwner(current.id());
    }

    @Transactional(readOnly = true)
    public List<PetDtos.Response> listByOwner(Long ownerId) {
        return pets.findByOwnerIdOrderByCreatedAtAscIdAsc(ownerId).stream().map(this::view).toList();
    }

    @Transactional
    public PetDtos.Response create(PetDtos.Request request) {
        Pet pet = new Pet();
        pet.setOwner(users.getReferenceById(current.id()));
        apply(pet, request);
        return view(pets.save(pet));
    }

    @Transactional
    public PetDtos.Response update(Long id, PetDtos.Request request) {
        Pet pet = owned(id);
        apply(pet, request);
        return view(pet);
    }

    @Transactional
    public void delete(Long id) {
        Pet pet = owned(id);
        if (appointments.existsByPetId(id)) {
            throw new IllegalArgumentException("该爱宠已有历史或待办预约记录，为保障护理档案完整性暂不支持删除");
        }
        pets.delete(pet);
    }

    private Pet owned(Long id) {
        return pets.findById(id)
                .filter(p -> p.getOwner().getId().equals(current.id()))
                .orElseThrow(() -> new NotFoundException("未找到该宠物档案"));
    }

    private void apply(Pet p, PetDtos.Request r) {
        p.setName(r.name().trim());
        p.setSpecies(r.species().trim());
        p.setBreed(clean(r.breed()));
        p.setAgeYears(r.ageYears());
        p.setAgeMonths(r.ageMonths());
        p.setWeight(clean(r.weight()));
        p.setGender(clean(r.gender()));
        if (r.sterilized() != null) {
            p.setSterilized(r.sterilized());
        }
        p.setNotes(clean(r.notes()));
    }

    private String clean(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public PetDtos.Response view(Pet p) {
        return new PetDtos.Response(
                p.getId(),
                p.getName(),
                p.getSpecies(),
                p.getBreed(),
                p.getAgeYears(),
                p.getAgeMonths(),
                p.getWeight(),
                p.getGender(),
                p.isSterilized(),
                p.getNotes()
        );
    }
}
