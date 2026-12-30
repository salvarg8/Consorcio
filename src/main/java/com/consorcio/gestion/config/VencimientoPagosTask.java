package com.consorcio.gestion.config;

import com.consorcio.gestion.service.PagoPendienteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Marca los pagos vencidos cada madrugada y al arrancar, por si la aplicación estuvo apagada a esa hora. */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class VencimientoPagosTask {

    private final PagoPendienteService pagoPendienteService;

    @Scheduled(cron = "${app.pagos.vencimiento-cron:0 5 0 * * *}")
    @EventListener(ApplicationReadyEvent.class)
    public void marcarVencidos() {
        int vencidos = pagoPendienteService.marcarVencidos();
        if (vencidos > 0) {
            log.info("Pagos marcados como vencidos: {}", vencidos);
        }
    }
}
