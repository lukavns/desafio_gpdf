package com.gpdf.catalog.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gpdf.catalog.dto.response.CepResponseDto;
import com.gpdf.catalog.service.CepService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/addresses")
public class AddressController {

    private final CepService cepService;

    @GetMapping("/cep/{cep}")
    public ResponseEntity<CepResponseDto> findByCep(@PathVariable String cep) {
        return ResponseEntity.ok(cepService.find(cep));
    }
}
