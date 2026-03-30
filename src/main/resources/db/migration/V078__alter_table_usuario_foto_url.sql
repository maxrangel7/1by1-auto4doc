DROP PROCEDURE IF EXISTS GerenciarColunaFotoUrl;

DELIMITER //

CREATE PROCEDURE GerenciarColunaFotoUrl()
BEGIN
    -- Verifica se a coluna NÃO existe no banco de dados atual
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'usuario_tab'
          AND column_name = 'foto_url'
    ) THEN
        -- Se não existir, executa o comando
        ALTER TABLE usuario_tab ADD COLUMN foto_url VARCHAR(512);
    END IF;
END //

DELIMITER ;

-- Executa a lógica
CALL GerenciarColunaFotoUrl();

-- Limpa a procedure para não poluir o banco
DROP PROCEDURE GerenciarColunaFotoUrl;