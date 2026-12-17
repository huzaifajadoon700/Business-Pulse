
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.SupplierRequest;
import com.businesspulse.demo.entity.Supplier;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.SupplierRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final ActivityLogService activityLogService;

    public SupplierService(
            SupplierRepository supplierRepository,
            ActivityLogService activityLogService
    ) {
        this.supplierRepository = supplierRepository;
        this.activityLogService = activityLogService;
    }

    private String getCurrentUserEmail() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                ? authentication.getName()
                : "SYSTEM";
    }

    @Transactional(readOnly = true)
    public List<Supplier> getAllSuppliers() {
        return supplierRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Supplier> getActiveSuppliers() {
        return supplierRepository.findByActiveTrueOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public Supplier getSupplierById(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Supplier not found with id: " + id
                        )
                );
    }

    @Transactional
    public Supplier createSupplier(SupplierRequest request) {
        Supplier supplier = new Supplier();
        applyRequest(supplier, request);

        supplier.setActive(true);

        Supplier saved = supplierRepository.save(supplier);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "CREATE",
                "SUPPLIER",
                saved.getId(),
                "Created supplier: " + saved.getName()
        );

        return saved;
    }

    @Transactional
    public Supplier updateSupplier(Long id, SupplierRequest request) {
        Supplier supplier = getSupplierById(id);

        if (Boolean.FALSE.equals(supplier.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inactive supplier cannot be updated"
            );
        }

        applyRequest(supplier, request);

        Supplier saved = supplierRepository.save(supplier);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "UPDATE",
                "SUPPLIER",
                saved.getId(),
                "Updated supplier: " + saved.getName()
        );

        return saved;
    }

    @Transactional
    public Supplier deactivateSupplier(Long id) {
        Supplier supplier = getSupplierById(id);

        if (Boolean.FALSE.equals(supplier.getActive())) {
            return supplier;
        }

        supplier.setActive(false);

        Supplier saved = supplierRepository.save(supplier);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "DEACTIVATE",
                "SUPPLIER",
                saved.getId(),
                "Deactivated supplier: " + saved.getName()
        );

        return saved;
    }

    @Transactional
    public Supplier activateSupplier(Long id) {
        Supplier supplier = getSupplierById(id);

        if (Boolean.TRUE.equals(supplier.getActive())) {
            return supplier;
        }

        supplier.setActive(true);

        Supplier saved = supplierRepository.save(supplier);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "ACTIVATE",
                "SUPPLIER",
                saved.getId(),
                "Activated supplier: " + saved.getName()
        );

        return saved;
    }

    private void applyRequest(
            Supplier supplier,
            SupplierRequest request
    ) {
        String email = request.getEmail() == null
                ? null
                : request.getEmail().trim();

        if (email != null && email.isBlank()) {
            email = null;
        }

        if (email != null &&
                supplierRepository.existsByEmailIgnoreCaseAndIdNot(
                        email,
                        supplier.getId() == null ? -1L : supplier.getId()
                )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A supplier with this email already exists"
            );
        }

        supplier.setName(request.getName().trim());
        supplier.setContactPerson(clean(request.getContactPerson()));
        supplier.setEmail(email);
        supplier.setPhone(clean(request.getPhone()));
        supplier.setAddress(clean(request.getAddress()));
        supplier.setNotes(clean(request.getNotes()));
    }

    private String clean(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}
