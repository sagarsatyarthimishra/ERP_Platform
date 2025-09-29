package com.erp.project_service.client;

import com.erp.project_service.dto.common.ClientMetaDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// assumes client-service registered in Eureka as "client-service"
@FeignClient(name = "client-service", path = "/clients")
public interface ClientClient {

    @GetMapping("/{id}")
    ClientMetaDto getClient(@PathVariable("id") Long id);

    // internal existence check (if needed)
    @GetMapping("/internal/exists")
    Boolean existsByEmail(String email);
}
