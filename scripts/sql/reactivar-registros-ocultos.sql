-- Reactiva registros que nacieron con activo = 0 por la falta de @Builder.Default.
--
-- La API nunca tuvo un endpoint para borrar estas cinco entidades, así que activo = 0 solo pudo
-- venir de ese error o de un cambio hecho a mano en la base. Hacer un backup antes de ejecutar.

-- 1) Revisar qué se va a reactivar.
SELECT 'infracciones' AS tabla, COUNT(*) AS ocultos FROM infracciones WHERE activo = 0
UNION ALL SELECT 'pagos_pendientes', COUNT(*) FROM pagos_pendientes WHERE activo = 0
UNION ALL SELECT 'reservas_amenities', COUNT(*) FROM reservas_amenities WHERE activo = 0
UNION ALL SELECT 'liquidaciones_mensuales', COUNT(*) FROM liquidaciones_mensuales WHERE activo = 0
UNION ALL SELECT 'liquidaciones_unidad', COUNT(*) FROM liquidaciones_unidad WHERE activo = 0;

-- 2) Reservas superpuestas: el control no las veía. Decidir cuáles cancelar.
SELECT a.id AS reserva_1, b.id AS reserva_2, a.amenity_id, a.fecha,
       a.hora_inicio AS inicio_1, a.hora_fin AS fin_1, b.hora_inicio AS inicio_2, b.hora_fin AS fin_2
FROM reservas_amenities a
JOIN reservas_amenities b ON b.amenity_id = a.amenity_id AND b.fecha = a.fecha AND b.id > a.id
WHERE a.estado <> 'CANCELADA' AND b.estado <> 'CANCELADA'
  AND a.hora_inicio < b.hora_fin AND a.hora_fin > b.hora_inicio;

-- 3) Pagos repetidos para la misma unidad y concepto.
SELECT unidad_funcional_id, concepto, COUNT(*) AS cantidad
FROM pagos_pendientes GROUP BY unidad_funcional_id, concepto HAVING COUNT(*) > 1;

-- 4) Reactivar. Termina en ROLLBACK a propósito: cambiarlo por COMMIT después de revisar lo anterior.
START TRANSACTION;
UPDATE infracciones SET activo = 1 WHERE activo = 0;
UPDATE pagos_pendientes SET activo = 1 WHERE activo = 0;
UPDATE reservas_amenities SET activo = 1 WHERE activo = 0;
UPDATE liquidaciones_mensuales SET activo = 1 WHERE activo = 0;
UPDATE liquidaciones_unidad SET activo = 1 WHERE activo = 0;
ROLLBACK;
