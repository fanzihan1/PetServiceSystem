package com.petservice.backend.pet;

import com.petservice.backend.security.CurrentUser;
import com.petservice.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class PetService {
    private final PetRepository pets; private final UserRepository users; private final CurrentUser current;
    public PetService(PetRepository pets, UserRepository users, CurrentUser current) { this.pets=pets; this.users=users; this.current=current; }
    public List<PetDtos.Response> list() { return pets.findByOwnerIdOrderByName(current.id()).stream().map(this::view).toList(); }
    @Transactional public PetDtos.Response create(PetDtos.Request request) {
        Pet pet = new Pet(); pet.setOwner(users.getReferenceById(current.id())); apply(pet, request); return view(pets.save(pet));
    }
    @Transactional public PetDtos.Response update(Long id, PetDtos.Request request) {
        Pet pet = owned(id); apply(pet, request); return view(pet);
    }
    @Transactional public void delete(Long id) { pets.delete(owned(id)); }
    private Pet owned(Long id) { return pets.findById(id).filter(p -> p.getOwner().getId().equals(current.id())).orElseThrow(() -> new IllegalArgumentException("Pet not found")); }
    private void apply(Pet p, PetDtos.Request r) { p.setName(r.name()); p.setSpecies(r.species()); p.setBreed(r.breed()); p.setAgeYears(r.ageYears()); p.setNotes(r.notes()); }
    private PetDtos.Response view(Pet p) { return new PetDtos.Response(p.getId(),p.getName(),p.getSpecies(),p.getBreed(),p.getAgeYears(),p.getNotes()); }
}
