
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.SupplierRequest;
import com.businesspulse.demo.entity.Supplier;
import com.businesspulse.demo.service.SupplierService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    public List<Supplier> getAllSuppliers() {
        return supplierService.getAllSuppliers();
    }

    @GetMapping("/active")
    public List<Supplier> getActiveSuppliers() {
        return supplierService.getActiveSuppliers();
    }

    @GetMapping("/{id}")
    public Supplier getSupplierById(@PathVariable Long id) {
        return supplierService.getSupplierById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Supplier createSupplier(
            @Valid @RequestBody SupplierRequest request
    ) {
        return supplierService.createSupplier(request);
    }

    @PutMapping("/{id}")
    public Supplier updateSupplier(
            @PathVariable Long id,
            @Valid @RequestBody SupplierRequest request
    ) {
        return supplierService.updateSupplier(id, request);
    }

    @PatchMapping("/{id}/deactivate")
    public Supplier deactivateSupplier(@PathVariable Long id) {
        return supplierService.deactivateSupplier(id);
    }

    @PatchMapping("/{id}/activate")
    public Supplier activateSupplier(@PathVariable Long id) {
        return supplierService.activateSupplier(id);
    }
}
