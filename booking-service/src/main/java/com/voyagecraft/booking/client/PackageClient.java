package com.voyagecraft.booking.client;

import com.voyagecraft.booking.dto.PackageDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Resolved through Eureka and client-side load balanced across all package-service instances. */
@FeignClient(name = "package-service")
public interface PackageClient {

    @GetMapping("/api/packages/{id}")
    PackageDto getPackage(@PathVariable("id") Long id);

    @PostMapping("/api/packages/internal/{id}/reserve")
    PackageDto reserve(@PathVariable("id") Long id, @RequestParam("seats") int seats);

    @PostMapping("/api/packages/internal/{id}/release")
    PackageDto release(@PathVariable("id") Long id, @RequestParam("seats") int seats);
}
