package com.example.statementservice.feign;

import com.example.statementservice.model.OperationDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "ebank-service")
public interface EbankRestClient {
    /** Opérations de tous les comptes entre deux dates incluses (format yyyy-MM-dd). */
    @GetMapping("/operations")
    List<OperationDto> operations(@RequestParam("from") String from, @RequestParam("to") String to);
}
