package com.patitas.turno.domain.port.out;

public interface MascotaServicePort {

    boolean existsById(Long id);
    Long obtenerDuenoId(Long mascotaId);
}
