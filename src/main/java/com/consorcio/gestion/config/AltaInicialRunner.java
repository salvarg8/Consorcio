package com.consorcio.gestion.config;

import com.consorcio.gestion.service.AltaInicialService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(AltaInicialProperties.class)
public class AltaInicialRunner implements ApplicationRunner {

    private final AltaInicialService altaInicialService;
    private final AltaInicialProperties properties;

    @Override
    public void run(ApplicationArguments args) {
        altaInicialService.crearSiLaBaseEstaVacia(properties);
    }
}
