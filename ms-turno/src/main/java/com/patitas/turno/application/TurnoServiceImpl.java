package com.patitas.turno.application;

import com.patitas.turno.adapter.out.feign.DuenoFeignClient;
import com.patitas.turno.adapter.out.feign.DuenoResponse;
import com.patitas.turno.domain.exception.*;
import com.patitas.turno.domain.model.EstadoTurno;
import com.patitas.turno.domain.model.Turno;
import com.patitas.turno.domain.port.in.TurnoService;
import com.patitas.turno.domain.port.out.MascotaServicePort;
import com.patitas.turno.domain.port.out.TurnoRepositoryPort;
import com.patitas.turno.domain.port.out.VeterinarioServicePort;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TurnoServiceImpl implements TurnoService {

    private final TurnoRepositoryPort turnoRepository;
    private final MascotaServicePort mascotaService;
    private final VeterinarioServicePort veterinarioService;
    private final DuenoFeignClient duenoFeignClient;

    @Override
    public List<Turno> listarTodos() {
        return turnoRepository.buscarTodos();
    }

    @Override
    public Turno buscarPorId(Long id) {
        Turno turno = turnoRepository.buscarPorId(id);
        if (turno == null) {
            throw new TurnoNotFoundException(id);
        }
        return turno;
    }

    @Override
    public List<Turno> buscarPorVeterinarioId(Long veterinarioId) {
        return turnoRepository.buscarPorVeterinarioId(veterinarioId);
    }

    @Override
    public List<Turno> buscarPorMascotaId(Long mascotaId) {
        return turnoRepository.buscarPorMascotaId(mascotaId);
    }

    @Override
    @Transactional
    public Turno registrar(Turno turno) {
        if (!mascotaService.existsById(turno.getMascotaId())) {
            throw new MascotaNotFoundException(turno.getMascotaId());
        }
        if (!veterinarioService.existsById(turno.getVeterinarioId())) {
            throw new VeterinarioNotFoundException(turno.getVeterinarioId());
        }
        validarDisponibilidad(turno, null);
        turno.setEstado(EstadoTurno.PENDIENTE);

        // PASO 2 FINAL
        LocalDate fecha = turno.getFechaHora().toLocalDate();
        long turnosDelDia = turnoRepository
                .countByVeterinarioIdAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(
                        turno.getVeterinarioId(),
                        fecha.atStartOfDay(),
                        fecha.plusDays(1).atStartOfDay()
                );

        if (turnosDelDia >= 8) {
            throw new ReglaNegocioException(
                    "El veterinario ya tiene el máximo de turnos para ese día (8)"
            );
        }

        return turnoRepository.guardar(turno);
    }

    @Override
    @Transactional
    public Turno actualizar(Long id, Turno datos) {
        Turno turno = buscarPorId(id);
        if (turno.getEstado() != EstadoTurno.CANCELADO) {
            validarDisponibilidad(datos, id);
        }
        turno.setFechaHora(datos.getFechaHora());
        turno.setMascotaId(datos.getMascotaId());
        turno.setVeterinarioId(datos.getVeterinarioId());
        turno.setMotivo(datos.getMotivo());
        return turnoRepository.guardar(turno);
    }

    @Override
    @Transactional
    public void eliminarPorId(Long id) {
        buscarPorId(id);
        turnoRepository.eliminarPorId(id);
    }

    @Override
    @Transactional
    public Turno cancelar(Long id) {
        Turno turno = buscarPorId(id);
        turno.setEstado(EstadoTurno.CANCELADO);
        return turnoRepository.guardar(turno);
    }

    private void validarDisponibilidad(Turno turno, Long excluirId) {
        if (turnoRepository.existeTurnoActivo(
                turno.getVeterinarioId(), turno.getFechaHora(), excluirId)) {
            throw new TurnoSuperpuestoException(turno.getVeterinarioId(), turno.getFechaHora());
        }
    }

    //PASO 3 FINAL
    @Override
    public String obtenerNombreDueno(Long mascotaId) {
        try {
            Long duenoId = mascotaService.obtenerDuenoId(mascotaId);
            DuenoResponse dueno = duenoFeignClient.findById(duenoId);
            return dueno.getNombre() + " " + dueno.getApellido();
        } catch (FeignException exception) {
            return "No disponible";
        }
    }
}
