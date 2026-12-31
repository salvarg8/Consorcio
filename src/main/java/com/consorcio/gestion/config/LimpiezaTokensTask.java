package com.consorcio.gestion.config;

import com.consorcio.gestion.service.AccesoService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LimpiezaTokensTask {

    private final AccesoService accesoService;

    @Scheduled(cron = "0 30 3 * * *")
    public void borrarVencidos() {
        accesoService.borrarVencidos();
    }
}
