package com.hackerrank.corebanking.controller;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.service.BeneficiaryService;
import com.hackerrank.corebanking.web.dto.BeneficiaryResponse;
import com.hackerrank.corebanking.web.dto.CreateBeneficiaryRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/core-banking/beneficiary")
public class BeneficiaryController {
    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BeneficiaryResponse createNewBeneficiary(
            @Valid @RequestBody CreateBeneficiaryRequest request,
            @AuthenticationPrincipal Account account) {
        return beneficiaryService.createNewBeneficiary(account.getAccountId(), request.beneficiaryAccountId());
    }

    @GetMapping
    public List<BeneficiaryResponse> getAllBeneficiaries(@AuthenticationPrincipal Account account) {
        return beneficiaryService.getAllBeneficiaries(account.getAccountId());
    }

    @DeleteMapping("/{beneficiaryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBeneficiaryById(
            @PathVariable Long beneficiaryId,
            @AuthenticationPrincipal Account account) {
        beneficiaryService.deleteBeneficiaryById(beneficiaryId, account.getAccountId());
    }

    @GetMapping("/beneficiary-ids")
    public List<Map<String, String>> getAllBeneficiaryIds(@AuthenticationPrincipal Account account) {
        return beneficiaryService.getAllBeneficiaryAccountIds(account.getAccountId()).stream()
                .map(id -> Map.of("beneficiary", id.toString(), "status", "valid"))
                .toList();
    }
}
