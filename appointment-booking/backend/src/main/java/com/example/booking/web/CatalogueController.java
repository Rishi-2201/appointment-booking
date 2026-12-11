package com.example.booking.web;

import com.example.booking.dto.Dtos.*;
import com.example.booking.service.CatalogueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogueController {
    private final CatalogueService catalogue;

    @GetMapping("/services")
    public List<ServiceDto> services(@RequestParam(defaultValue = "") String q) {
        return catalogue.services(q);
    }

    @PostMapping("/services")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceDto create(@Valid @RequestBody ServiceRequest r) { return catalogue.saveService(null, r); }

    @PutMapping("/services/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ServiceDto update(@PathVariable Long id, @Valid @RequestBody ServiceRequest r) {
        return catalogue.saveService(id, r);
    }

    @DeleteMapping("/services/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { catalogue.deactivateService(id); }

    @GetMapping("/providers")
    public List<ProviderDto> providers(@RequestParam(defaultValue = "") String q,
                                       @RequestParam(required = false) Long serviceId) {
        return catalogue.providers(q, serviceId);
    }

    @GetMapping("/providers/{id}")
    public ProviderDto provider(@PathVariable Long id) { return catalogue.provider(id); }

    @PostMapping("/providers")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProviderDto createProvider(@Valid @RequestBody ProviderRequest r) {
        return catalogue.createProvider(r);
    }

    @PutMapping("/providers/{id}/services")
    @PreAuthorize("hasRole('ADMIN')")
    public ProviderDto assign(@PathVariable Long id, @Valid @RequestBody ServiceIds r) {
        return catalogue.assignServices(id, r.serviceIds());
    }
}
