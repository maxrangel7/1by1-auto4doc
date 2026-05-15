DROP VIEW emp_estab_prest_view;

CREATE VIEW emp_estab_prest_view AS
SELECT
    a.id AS id,
    a.prest_id AS prestador,
    b.nome AS nome,
    a.upload_bloqueado AS uploadbloqueado,
    a.emp_id AS empresa,
    a.estab_id AS estabelecimento
FROM emp_estab_prest_tab a
JOIN agente_tab b
    ON a.prest_id = b.codigo;