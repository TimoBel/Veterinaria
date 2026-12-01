package com.patitas.turno.adapter.out.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-duenio")
public interface DuenoFeignClient {

    @GetMapping(value = "/api/duenos/{id}", produces = "application/json")
    DuenoResponse findById(@PathVariable("id") Long id);
}
