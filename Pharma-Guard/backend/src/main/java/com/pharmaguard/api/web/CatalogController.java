package com.pharmaguard.api.web;

import com.pharmaguard.api.dto.DrugDtos;
import com.pharmaguard.api.service.DrugService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {

    private final DrugService drugService;

    @GetMapping("/manufacturers")
    public List<DrugDtos.ManufacturerView> manufacturers() {
        return drugService.manufacturers();
    }

    @PostMapping("/manufacturers")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST','QUALITY_OFFICER')")
    @ResponseStatus(HttpStatus.CREATED)
    public DrugDtos.ManufacturerView createManufacturer(@Valid @RequestBody DrugDtos.ManufacturerRequest request) {
        return drugService.createManufacturer(request);
    }

    @GetMapping("/ingredients")
    public List<DrugDtos.IngredientView> ingredients() {
        return drugService.ingredients();
    }

    @PostMapping("/ingredients")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    @ResponseStatus(HttpStatus.CREATED)
    public DrugDtos.IngredientView createIngredient(@Valid @RequestBody DrugDtos.IngredientRequest request) {
        return drugService.createIngredient(request);
    }
}
