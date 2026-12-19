package com.pawcare.organization;

import com.pawcare.audit.AuditService;
import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.OrgType;
import com.pawcare.common.Enums.Role;
import com.pawcare.common.Enums.VerificationStatus;
import com.pawcare.common.PageResponse;
import com.pawcare.common.Strings;
import com.pawcare.identity.User;
import com.pawcare.identity.UserRepository;
import com.pawcare.notification.NotificationService;
import com.pawcare.organization.OrganizationDtos.*;
import com.pawcare.security.AuthContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class OrganizationController {
    private final OrganizationRepository orgs;
    private final OrganizationMemberRepository members;
    private final OrgServiceRepository services;
    private final UserRepository users;
    private final OrgAccess orgAccess;
    private final AuthContext auth;
    private final AuditService audit;
    private final NotificationService notifications;

    @GetMapping("/organizations")
    public PageResponse<Organization> search(@RequestParam(required = false) OrgType type,
                                             @RequestParam(required = false) String city,
                                             @RequestParam(required = false) String q,
                                             @RequestParam(defaultValue = "false") boolean emergency,
                                             @RequestParam(defaultValue = "false") boolean homeService,
                                             @RequestParam(required = false) String animalType,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        var result = orgs.searchPublic(type, Strings.like(city), Strings.like(q), emergency, homeService,
                PageRequest.of(page, Math.min(size, 100)));
        if (Strings.isBlank(animalType)) return PageResponse.of(result);
        var filtered = result.getContent().stream()
                .filter(o -> o.getAnimalTypes().isEmpty() || o.getAnimalTypes().contains(animalType)).toList();
        return new PageResponse<>(filtered, result.getNumber(), result.getSize(), filtered.size(), 1);
    }

    @GetMapping("/hospitals")
    public PageResponse<Organization> hospitals(@RequestParam(required = false) String city,
                                                @RequestParam(required = false) String q,
                                                @RequestParam(defaultValue = "false") boolean emergency,
                                                @RequestParam(required = false) String animalType) {
        return search(OrgType.HOSPITAL, city, q, emergency, false, animalType, 0, 100);
    }

    @GetMapping("/laboratories")
    public PageResponse<Organization> labs(@RequestParam(required = false) String city,
                                           @RequestParam(required = false) String q,
                                           @RequestParam(defaultValue = "false") boolean homeService) {
        return search(OrgType.LABORATORY, city, q, false, homeService, null, 0, 100);
    }

    @GetMapping("/pharmacies")
    public PageResponse<Organization> pharmacies(@RequestParam(required = false) String city,
                                                 @RequestParam(required = false) String q) {
        return search(OrgType.PHARMACY, city, q, false, false, null, 0, 100);
    }

    @GetMapping("/organizations/{id}")
    public Organization get(@PathVariable UUID id) {
        Organization o = orgs.findById(id).orElseThrow(() -> ApiException.notFound("Organization"));
        if (o.getVerificationStatus() != VerificationStatus.VERIFIED && !auth.isAdmin() && !orgAccess.isMember(id)) {
            throw ApiException.notFound("Organization");
        }
        return o;
    }

    @GetMapping("/organizations/mine")
    public List<Organization> mine() {
        auth.userId();
        return orgs.findByIdIn(orgAccess.myOrgIds());
    }

    @PostMapping("/organizations")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Organization create(@Valid @RequestBody OrganizationRequest req) {
        auth.requireRole(Role.ORG_MANAGER);
        Organization o = new Organization();
        apply(o, req);
        o.setType(req.type());
        o.setOwnerId(auth.userId());
        o.setVerificationStatus(VerificationStatus.PENDING);
        orgs.save(o);
        OrganizationMember m = new OrganizationMember();
        m.setOrganizationId(o.getId());
        m.setUserId(auth.userId());
        m.setMemberRole("OWNER");
        members.save(m);
        audit.log("ORGANIZATION_REGISTERED", "Organization", o.getId(), o.getType() + " " + o.getName());
        notifications.notifyAll(users.findIdsByRole(Role.ADMIN), "VERIFICATION", "New organization awaiting verification",
                o.getName() + " (" + o.getType() + ") submitted documents for review.", "/admin");
        return o;
    }

    @PutMapping("/organizations/{id}")
    @Transactional
    public Organization update(@PathVariable UUID id, @Valid @RequestBody OrganizationRequest req) {
        orgAccess.requireMember(id);
        Organization o = orgs.findById(id).orElseThrow(() -> ApiException.notFound("Organization"));
        apply(o, req);
        return o;
    }

    private static void apply(Organization o, OrganizationRequest r) {
        o.setName(r.name().trim());
        o.setDescription(r.description());
        o.setRegistrationNumber(r.registrationNumber());
        o.setAddress(r.address());
        o.setCity(r.city());
        o.setState(r.state());
        o.setPhone(r.phone());
        o.setEmail(r.email());
        o.setWebsite(r.website());
        o.setOpeningHours(r.openingHours());
        o.setFacilities(r.facilities() == null ? new ArrayList<>() : new ArrayList<>(r.facilities()));
        o.setAnimalTypes(r.animalTypes() == null ? new ArrayList<>() : new ArrayList<>(r.animalTypes()));
        o.setEmergencyServices(r.emergencyServices());
        o.setHomeService(r.homeService());
        o.setOnlineConsultation(r.onlineConsultation());
        o.setPhotoUrl(r.photoUrl());
    }

    // ---- members ----
    @GetMapping("/organizations/{id}/members")
    public List<Map<String, Object>> listMembers(@PathVariable UUID id) {
        orgAccess.requireMember(id);
        var list = members.findByOrganizationId(id);
        Map<UUID, User> byId = users.findAllById(list.stream().map(OrganizationMember::getUserId).toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        return list.stream().map(m -> Map.<String, Object>of("id", m.getId(), "userId", m.getUserId(),
                "memberRole", m.getMemberRole(),
                "name", byId.containsKey(m.getUserId()) ? byId.get(m.getUserId()).getFullName() : "",
                "email", byId.containsKey(m.getUserId()) ? byId.get(m.getUserId()).getEmail() : "")).toList();
    }

    @PostMapping("/organizations/{id}/members")
    @Transactional
    public OrganizationMember addMember(@PathVariable UUID id, @Valid @RequestBody AddMemberRequest req) {
        orgAccess.requireMember(id);
        User u = users.findByEmailIgnoreCase(req.email()).orElseThrow(() -> ApiException.notFound("User with that email"));
        if (members.existsByOrganizationIdAndUserId(id, u.getId())) throw ApiException.conflict("Already a member");
        OrganizationMember m = new OrganizationMember();
        m.setOrganizationId(id);
        m.setUserId(u.getId());
        m.setMemberRole(req.memberRole() == null ? "STAFF" : req.memberRole());
        members.save(m);
        u.getRoles().add(Role.ORG_MANAGER);
        audit.log("ORG_MEMBER_ADDED", "Organization", id, u.getEmail());
        return m;
    }

    // ---- services (grooming, boarding, facilities ...) ----
    @GetMapping("/organizations/{id}/services")
    public List<OrgService> listServices(@PathVariable UUID id) {
        return services.findByOrganizationIdOrderByNameAsc(id);
    }

    @PostMapping("/organizations/{id}/services")
    @ResponseStatus(HttpStatus.CREATED)
    public OrgService addService(@PathVariable UUID id, @Valid @RequestBody ServiceRequest req) {
        orgAccess.requireMember(id);
        OrgService s = new OrgService();
        s.setOrganizationId(id);
        s.setName(req.name());
        s.setCategory(req.category());
        s.setDescription(req.description());
        s.setPrice(req.price());
        s.setDurationMinutes(req.durationMinutes());
        return services.save(s);
    }

    @DeleteMapping("/organizations/{id}/services/{serviceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteService(@PathVariable UUID id, @PathVariable UUID serviceId) {
        orgAccess.requireMember(id);
        services.findById(serviceId).filter(s -> s.getOrganizationId().equals(id)).ifPresent(services::delete);
    }

    @GetMapping("/meta/services")
    public List<ServiceWithProvider> providerServices(@RequestParam(required = false) String category,
                                                      @RequestParam(required = false) String city) {
        var list = services.searchProviderServices(Strings.trimToNull(category), Strings.like(city));
        Map<UUID, Organization> byId = orgs.findAllById(list.stream().map(OrgService::getOrganizationId).distinct().toList())
                .stream().collect(Collectors.toMap(Organization::getId, Function.identity()));
        return list.stream().map(s -> {
            Organization o = byId.get(s.getOrganizationId());
            return new ServiceWithProvider(s, o.getName(), o.getCity(), o.getPhone());
        }).toList();
    }
}
