-- Esquema que creaba Hibernate antes de usar migraciones.
-- No modificar: cada cambio va en un archivo nuevo (V2__descripcion.sql, V3__...).

-- Las tablas se mencionan entre sí en círculo, así que las claves foráneas se controlan recién al final.
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `administracion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activa` bit(1) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `nombre` varchar(255) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `amenities` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `anticipacion_maxima_dias` int DEFAULT NULL,
  `bloquea_morosos` bit(1) NOT NULL DEFAULT b'0',
  `capacidad_maxima` int DEFAULT NULL,
  `costo` decimal(38,2) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `habilitado` bit(1) NOT NULL,
  `hora_apertura` time(6) DEFAULT NULL,
  `hora_cierre` time(6) DEFAULT NULL,
  `max_reservas_mes_por_unidad` int DEFAULT NULL,
  `nombre` varchar(255) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `consorcio_id` bigint NOT NULL,
  `created_by_id` bigint DEFAULT NULL,
  `updated_by_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKpacx2q8l8m2i5oxpsmgih8pts` (`consorcio_id`),
  KEY `FKkodo3kq7qe3xgea7u2j8de5f3` (`created_by_id`),
  KEY `FKfq2e3d6nr75pefk3tef2tvqnh` (`updated_by_id`),
  CONSTRAINT `FKfq2e3d6nr75pefk3tef2tvqnh` FOREIGN KEY (`updated_by_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKkodo3kq7qe3xgea7u2j8de5f3` FOREIGN KEY (`created_by_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKpacx2q8l8m2i5oxpsmgih8pts` FOREIGN KEY (`consorcio_id`) REFERENCES `consorcio` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `archivos` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `contenido` mediumblob NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `nombre` varchar(255) NOT NULL,
  `tipo_contenido` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `cobros` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `anulado_el` date DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `disponible` decimal(38,2) NOT NULL,
  `fecha` date NOT NULL,
  `medio` enum('EFECTIVO','TRANSFERENCIA','DEPOSITO','CHEQUE','TARJETA','OTRO') NOT NULL,
  `monto` decimal(38,2) NOT NULL,
  `motivo_anulacion` varchar(255) DEFAULT NULL,
  `numero` bigint NOT NULL,
  `observaciones` varchar(255) DEFAULT NULL,
  `anulado_por_id` bigint DEFAULT NULL,
  `consorcio_id` bigint NOT NULL,
  `registrado_por_id` bigint NOT NULL,
  `unidad_funcional_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK9eaosq5fg5t2a0lvk0laicppv` (`consorcio_id`,`numero`),
  KEY `FK1ir6us5wva7bc69l2gpovxq9y` (`anulado_por_id`),
  KEY `FKjc1sxk1xjdmmbcpchtwmpw921` (`registrado_por_id`),
  KEY `FKmidba43e3c1uw4segpbw8rx6k` (`unidad_funcional_id`),
  CONSTRAINT `FK1ir6us5wva7bc69l2gpovxq9y` FOREIGN KEY (`anulado_por_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKjab9exonotxjtx13gy6diffdi` FOREIGN KEY (`consorcio_id`) REFERENCES `consorcio` (`id`),
  CONSTRAINT `FKjc1sxk1xjdmmbcpchtwmpw921` FOREIGN KEY (`registrado_por_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKmidba43e3c1uw4segpbw8rx6k` FOREIGN KEY (`unidad_funcional_id`) REFERENCES `unidades_funcionales` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `consorcio` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `ciudad` varchar(255) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `cuit` varchar(255) DEFAULT NULL,
  `direccion` varchar(255) DEFAULT NULL,
  `interes_mensual_mora` decimal(5,2) DEFAULT NULL,
  `nombre` varchar(255) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `administracion_id` bigint NOT NULL,
  `created_by_id` bigint DEFAULT NULL,
  `updated_by_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKcs9m0gjg3919s44pal79xh94h` (`administracion_id`),
  KEY `FKbet9210p41ycm8yuj66bt4e2j` (`created_by_id`),
  KEY `FKf7kp4u6uipj76e4fhwdpgk0jw` (`updated_by_id`),
  CONSTRAINT `FKbet9210p41ycm8yuj66bt4e2j` FOREIGN KEY (`created_by_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKcs9m0gjg3919s44pal79xh94h` FOREIGN KEY (`administracion_id`) REFERENCES `administracion` (`id`),
  CONSTRAINT `FKf7kp4u6uipj76e4fhwdpgk0jw` FOREIGN KEY (`updated_by_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `gastos` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `comprobante_nombre` varchar(255) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `descripcion` varchar(255) NOT NULL,
  `fecha` date NOT NULL,
  `monto` decimal(38,2) NOT NULL,
  `pagador` enum('PROPIETARIO','INQUILINO') NOT NULL,
  `periodo` varchar(7) NOT NULL,
  `rubro` enum('SUELDOS','SERVICIOS_PUBLICOS','MANTENIMIENTO','REPARACIONES','LIMPIEZA','SEGUROS','IMPUESTOS','ADMINISTRACION','BANCARIOS','OTROS') NOT NULL,
  `tipo` enum('ORDINARIO','EXTRAORDINARIO','FONDO_RESERVA') NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `comprobante_id` bigint DEFAULT NULL,
  `consorcio_id` bigint NOT NULL,
  `proveedor_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_ggwo251vohylal1hijd0xtcyt` (`comprobante_id`),
  KEY `FKklmo4jm8g4ho4dlp71vatiqnm` (`consorcio_id`),
  KEY `FK9kl2543xdb965xjxay3hxkxo5` (`proveedor_id`),
  CONSTRAINT `FK9kl2543xdb965xjxay3hxkxo5` FOREIGN KEY (`proveedor_id`) REFERENCES `proveedores` (`id`),
  CONSTRAINT `FKklmo4jm8g4ho4dlp71vatiqnm` FOREIGN KEY (`consorcio_id`) REFERENCES `consorcio` (`id`),
  CONSTRAINT `FKtnvwnoc7cp7csb7no1c11y05q` FOREIGN KEY (`comprobante_id`) REFERENCES `archivos` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `imputaciones` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `capital` decimal(38,2) NOT NULL,
  `desde_saldo_a_favor` bit(1) NOT NULL,
  `interes` decimal(38,2) NOT NULL,
  `sin_interes_desde` date NOT NULL,
  `cobro_id` bigint NOT NULL,
  `pago_pendiente_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK3u90en8ilrev07r0ypqt638q` (`cobro_id`),
  KEY `FKcaxx281qtknxvtuudo188u97v` (`pago_pendiente_id`),
  CONSTRAINT `FK3u90en8ilrev07r0ypqt638q` FOREIGN KEY (`cobro_id`) REFERENCES `cobros` (`id`),
  CONSTRAINT `FKcaxx281qtknxvtuudo188u97v` FOREIGN KEY (`pago_pendiente_id`) REFERENCES `pagos_pendientes` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `infracciones` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `estado` enum('PENDIENTE','PAGADA','ANULADA') NOT NULL,
  `fecha` date NOT NULL,
  `monto_penalizacion` decimal(38,2) NOT NULL,
  `motivo` varchar(255) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `created_by_id` bigint DEFAULT NULL,
  `liquidacion_unidad_id` bigint DEFAULT NULL,
  `unidad_funcional_id` bigint NOT NULL,
  `updated_by_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKp6ie9qmgfy0j0ti0pip7spalj` (`created_by_id`),
  KEY `FKgnwbiny1dh20nuq81bhtrolrv` (`liquidacion_unidad_id`),
  KEY `FK727w72g67utaigjoy06k6jyid` (`unidad_funcional_id`),
  KEY `FK2022hp0id87v7pcsvbaadb3h3` (`updated_by_id`),
  CONSTRAINT `FK2022hp0id87v7pcsvbaadb3h3` FOREIGN KEY (`updated_by_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FK727w72g67utaigjoy06k6jyid` FOREIGN KEY (`unidad_funcional_id`) REFERENCES `unidades_funcionales` (`id`),
  CONSTRAINT `FKgnwbiny1dh20nuq81bhtrolrv` FOREIGN KEY (`liquidacion_unidad_id`) REFERENCES `liquidaciones_unidad` (`id`),
  CONSTRAINT `FKp6ie9qmgfy0j0ti0pip7spalj` FOREIGN KEY (`created_by_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `liquidaciones_mensuales` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `cargos_vinculados` bit(1) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `estado` enum('BORRADOR','PUBLICADA') NOT NULL,
  `gasto_comun_mes` decimal(38,2) NOT NULL,
  `periodo` varchar(7) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `consorcio_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK6p2swu7eldq68x285n4uskx6t` (`consorcio_id`,`periodo`),
  CONSTRAINT `FK7woetc7350p01gpq3o55cy1jd` FOREIGN KEY (`consorcio_id`) REFERENCES `consorcio` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `liquidaciones_unidad` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `coeficiente_aplicado` decimal(10,8) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `expensa_base_calculada` decimal(38,2) NOT NULL,
  `pago_generado` bit(1) DEFAULT NULL,
  `saldo_anterior` decimal(38,2) DEFAULT NULL,
  `total_amenities_mes` decimal(38,2) NOT NULL,
  `total_extraordinarias` decimal(38,2) DEFAULT NULL,
  `total_fondo_reserva` decimal(38,2) DEFAULT NULL,
  `total_infracciones_mes` decimal(38,2) NOT NULL,
  `total_ordinarias` decimal(38,2) DEFAULT NULL,
  `total_pagar` decimal(38,2) NOT NULL,
  `total_propietario` decimal(38,2) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `liquidacion_mensual_id` bigint NOT NULL,
  `unidad_funcional_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK47hiclea8qqicm4phhf2o4f5` (`liquidacion_mensual_id`,`unidad_funcional_id`),
  KEY `FK7qvs1bondpo8xnn3r809iecic` (`unidad_funcional_id`),
  CONSTRAINT `FK7qvs1bondpo8xnn3r809iecic` FOREIGN KEY (`unidad_funcional_id`) REFERENCES `unidades_funcionales` (`id`),
  CONSTRAINT `FKkkwma6mug0392htmuqgm9ix6d` FOREIGN KEY (`liquidacion_mensual_id`) REFERENCES `liquidaciones_mensuales` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `pagos_pendientes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `concepto` varchar(255) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `estado` enum('PENDIENTE','PAGADO','VENCIDO') NOT NULL,
  `fecha_pago` datetime(6) DEFAULT NULL,
  `fecha_vencimiento` date NOT NULL,
  `interes_desde` date DEFAULT NULL,
  `interes_pendiente` decimal(38,2) DEFAULT NULL,
  `monto` decimal(38,2) NOT NULL,
  `saldo` decimal(38,2) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `created_by_id` bigint DEFAULT NULL,
  `liquidacion_unidad_id` bigint DEFAULT NULL,
  `unidad_funcional_id` bigint NOT NULL,
  `updated_by_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKma82ymi556a13bc2dfugmdivj` (`created_by_id`),
  KEY `FK3fc8vjuc3wv9u9g1h1q7iwlao` (`liquidacion_unidad_id`),
  KEY `FKt0sbtau7q0pp7iruvi39uxog3` (`unidad_funcional_id`),
  KEY `FKq97nmxorsgp1xon7eecjlx4qb` (`updated_by_id`),
  CONSTRAINT `FK3fc8vjuc3wv9u9g1h1q7iwlao` FOREIGN KEY (`liquidacion_unidad_id`) REFERENCES `liquidaciones_unidad` (`id`),
  CONSTRAINT `FKma82ymi556a13bc2dfugmdivj` FOREIGN KEY (`created_by_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKq97nmxorsgp1xon7eecjlx4qb` FOREIGN KEY (`updated_by_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKt0sbtau7q0pp7iruvi39uxog3` FOREIGN KEY (`unidad_funcional_id`) REFERENCES `unidades_funcionales` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `proveedores` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `cuit` varchar(255) DEFAULT NULL,
  `email` varchar(255) DEFAULT NULL,
  `nombre` varchar(255) NOT NULL,
  `servicio` varchar(255) DEFAULT NULL,
  `telefono` varchar(255) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `consorcio_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKfyet95uo8ec9u41heq1x1b39s` (`consorcio_id`),
  CONSTRAINT `FKfyet95uo8ec9u41heq1x1b39s` FOREIGN KEY (`consorcio_id`) REFERENCES `consorcio` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `reservas_amenities` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `estado` enum('PENDIENTE','CONFIRMADA','CANCELADA') NOT NULL,
  `fecha` date NOT NULL,
  `hora_fin` time(6) NOT NULL,
  `hora_inicio` time(6) NOT NULL,
  `observaciones` varchar(255) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `amenity_id` bigint NOT NULL,
  `created_by_id` bigint DEFAULT NULL,
  `liquidacion_unidad_id` bigint DEFAULT NULL,
  `unidad_funcional_id` bigint NOT NULL,
  `updated_by_id` bigint DEFAULT NULL,
  `usuario_creador_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKknr6h7m5nleopid6krrbvi6e4` (`amenity_id`),
  KEY `FK4u8kmc8fb4196p3objv008xwl` (`created_by_id`),
  KEY `FKoe5xv368jkjm3wmj67xmlqv4c` (`liquidacion_unidad_id`),
  KEY `FKlm06nx4ocgeh82ibr4mex8u0k` (`unidad_funcional_id`),
  KEY `FKa6md0q3399a8a5k28asbui9da` (`updated_by_id`),
  KEY `FK3h60isc2dcmlet39qloo9yalm` (`usuario_creador_id`),
  CONSTRAINT `FK3h60isc2dcmlet39qloo9yalm` FOREIGN KEY (`usuario_creador_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FK4u8kmc8fb4196p3objv008xwl` FOREIGN KEY (`created_by_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKa6md0q3399a8a5k28asbui9da` FOREIGN KEY (`updated_by_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKknr6h7m5nleopid6krrbvi6e4` FOREIGN KEY (`amenity_id`) REFERENCES `amenities` (`id`),
  CONSTRAINT `FKlm06nx4ocgeh82ibr4mex8u0k` FOREIGN KEY (`unidad_funcional_id`) REFERENCES `unidades_funcionales` (`id`),
  CONSTRAINT `FKoe5xv368jkjm3wmj67xmlqv4c` FOREIGN KEY (`liquidacion_unidad_id`) REFERENCES `liquidaciones_unidad` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `tasas_mora_anteriores` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `hasta` date NOT NULL,
  `tasa` decimal(5,2) NOT NULL,
  `consorcio_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK9rfpubdkehwqtpxpcwtl7aw26` (`consorcio_id`),
  CONSTRAINT `FK9rfpubdkehwqtpxpcwtl7aw26` FOREIGN KEY (`consorcio_id`) REFERENCES `consorcio` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `unidades_funcionales` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activa` bit(1) NOT NULL,
  `coeficiente` decimal(10,8) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `descripcion` varchar(255) DEFAULT NULL,
  `identificador` varchar(255) NOT NULL,
  `piso` int NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `consorcio_id` bigint NOT NULL,
  `created_by_id` bigint DEFAULT NULL,
  `inquilino_id` bigint DEFAULT NULL,
  `propietario_id` bigint DEFAULT NULL,
  `updated_by_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKf14hxi1me9g8snhh6b1yukpbi` (`identificador`,`consorcio_id`),
  KEY `FKh87t3088dqq128syb4wy2o1tu` (`consorcio_id`),
  KEY `FKcr6t3gg2brtyabu58iurjm5kb` (`created_by_id`),
  KEY `FKnpsshsl00lhhu29pegaqwmpb6` (`inquilino_id`),
  KEY `FK7u8b9s4hm27u0yuyn6vfeyqam` (`propietario_id`),
  KEY `FKlj1wx7xdtjv4v29nxjmrokaao` (`updated_by_id`),
  CONSTRAINT `FK7u8b9s4hm27u0yuyn6vfeyqam` FOREIGN KEY (`propietario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKcr6t3gg2brtyabu58iurjm5kb` FOREIGN KEY (`created_by_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKh87t3088dqq128syb4wy2o1tu` FOREIGN KEY (`consorcio_id`) REFERENCES `consorcio` (`id`),
  CONSTRAINT `FKlj1wx7xdtjv4v29nxjmrokaao` FOREIGN KEY (`updated_by_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKnpsshsl00lhhu29pegaqwmpb6` FOREIGN KEY (`inquilino_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `usuario_consorcio` (
  `usuario_id` bigint NOT NULL,
  `consorcio_id` bigint NOT NULL,
  PRIMARY KEY (`usuario_id`,`consorcio_id`),
  KEY `FKt96q59h7fw31d622csxufhqck` (`consorcio_id`),
  CONSTRAINT `FK21mowngsfn4jpiucmi0klbgbc` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKt96q59h7fw31d622csxufhqck` FOREIGN KEY (`consorcio_id`) REFERENCES `consorcio` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `usuario_unidad_funcional` (
  `usuario_id` bigint NOT NULL,
  `unidad_funcional_id` bigint NOT NULL,
  PRIMARY KEY (`usuario_id`,`unidad_funcional_id`),
  KEY `FKmw1tgubd4ldoeq03yulec910m` (`unidad_funcional_id`),
  CONSTRAINT `FKgxhib1chyuggreq9bthoe7yt3` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKmw1tgubd4ldoeq03yulec910m` FOREIGN KEY (`unidad_funcional_id`) REFERENCES `unidades_funcionales` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `usuarios` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `apellido` varchar(255) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `email` varchar(255) NOT NULL,
  `nombre` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `rol` enum('ADMIN','ENCARGADO','PROPIETARIO','INQUILINO') NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `created_by_id` bigint DEFAULT NULL,
  `updated_by_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_kfsp0s1tflm1cwlj8idhqsad0` (`email`),
  KEY `FKxjvlvihk6jawdaopyfkk46e6` (`created_by_id`),
  KEY `FKoofyqnrj22r1jt4hb69npg4bd` (`updated_by_id`),
  CONSTRAINT `FKoofyqnrj22r1jt4hb69npg4bd` FOREIGN KEY (`updated_by_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKxjvlvihk6jawdaopyfkk46e6` FOREIGN KEY (`created_by_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET FOREIGN_KEY_CHECKS = 1;
