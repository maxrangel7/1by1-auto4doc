-- NF-e: expõe a UF do estabelecimento na view usuario_estab_view (para o front exibir/editar).
drop table if exists `usuario_estab_view`;
create or replace view `usuario_estab_view` as
select row_number() over () as id, est_usu.*
from (
    select
        a.usu_id as usu_id, a.emp_id as emp_id, b.nome as emp_nome,
        a.est_id as est_id, c.nome as est_nome, c.dia as est_dia, c.hora as est_hora, c.uf as est_uf
    from usu_emp_est_tab as a
        inner join empresa_tab as b on a.emp_id = b.cpf_cnpj
        right join estabelecimento_tab as c on a.est_id = c.cpf_cnpj
) est_usu;
