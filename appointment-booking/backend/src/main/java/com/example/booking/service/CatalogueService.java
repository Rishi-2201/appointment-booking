package com.example.booking.service;

import com.example.booking.dto.Dtos.*;
import com.example.booking.entity.*;
import com.example.booking.exception.ApiException;
import com.example.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/** Services and providers. */
@Service
@RequiredArgsConstructor
@Transactional
public class CatalogueService {
    private final ServiceRepository services;
    private final ProviderRepository providers;
    private final AuthService auth;

    @Transactional(readOnly = true)
    public List<ServiceDto> services(String q) {
        return services.findByActiveTrueAndNameContainingIgnoreCaseOrderByName(q).stream()
                .map(ServiceDto::of).toList();
    }

    public ServiceDto saveService(Long id, ServiceRequest r) {
        ServiceOffering s = id == null ? new ServiceOffering() : service(id);
        s.setName(r.name());
        s.setDescription(r.description());
        s.setDurationMinutes(r.durationMinutes());
        s.setPrice(r.price());
        return ServiceDto.of(services.save(s));
    }

    /** Soft delete, so old bookings keep their service. */
    public void deactivateService(Long id) {
        service(id).setActive(false);
    }

    @Transactional(readOnly = true)
    public List<ProviderDto> providers(String q, Long serviceId) {
        return providers.search(q, serviceId).stream().map(ProviderDto::of)
                .sorted(Comparator.comparing(ProviderDto::name)).toList();
    }

    @Transactional(readOnly = true)
    public ProviderDto provider(Long id) {
        return ProviderDto.of(find(id));
    }

    public ProviderDto createProvider(ProviderRequest r) {
        Provider p = new Provider();
        p.setUser(auth.createUser(r.name(), r.email(), r.password(), Role.PROVIDER));
        p.setTitle(r.title());
        p.setBio(r.bio());
        p.setServices(load(r.serviceIds()));
        return ProviderDto.of(providers.save(p));
    }

    public ProviderDto assignServices(Long providerId, Set<Long> serviceIds) {
        Provider p = find(providerId);
        p.setServices(load(serviceIds));
        return ProviderDto.of(p);
    }

    private Set<ServiceOffering> load(Set<Long> ids) {
        Set<ServiceOffering> result = new HashSet<>();
        if (ids != null) ids.forEach(i -> result.add(service(i)));
        return result;
    }

    private ServiceOffering service(Long id) {
        return services.findById(id).orElseThrow(() -> ApiException.notFound("Service"));
    }

    private Provider find(Long id) {
        return providers.findById(id).orElseThrow(() -> ApiException.notFound("Provider"));
    }
}
