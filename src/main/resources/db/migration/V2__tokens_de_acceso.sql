-- Sesiones renovables y links para definir la contraseña. Se guarda el hash: con la base sola no se pueden usar.
CREATE TABLE tokens_usuario (
  id bigint NOT NULL AUTO_INCREMENT,
  usuario_id bigint NOT NULL,
  tipo enum('SESION','CLAVE') NOT NULL,
  hash varchar(64) NOT NULL,
  vence_el datetime(6) NOT NULL,
  created_at datetime(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tokens_usuario_hash (hash),
  KEY ix_tokens_usuario_vence (vence_el),
  CONSTRAINT fk_tokens_usuario_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
