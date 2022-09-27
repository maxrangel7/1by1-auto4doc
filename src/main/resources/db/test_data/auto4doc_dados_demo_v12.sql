-- Table `auto4doc`.`empresa_tab`
INSERT INTO `auto4doc`.`empresa_tab` (`CPF_CNPJ`, `NOME`) VALUES ('17150107', 'ONE BY ONE SERVIÇOS EM TI LTDA');
INSERT INTO `auto4doc`.`empresa_tab` (`CPF_CNPJ`, `NOME`) VALUES ('04372548', 'MORILLA CONSULTORIA EM SISTEMAS LTDA');

-- Table `auto4doc`.`estabelecimento_tab`
INSERT INTO `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`,`nome`,`emp_id`,`dia`,`hora`) VALUES ('17150107000119','ONE BY ONE SERVIÇOS - MATRIZ','17150107','27','18:00');
INSERT INTO `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`,`nome`,`emp_id`,`dia`,`hora`) VALUES ('17150107000208','ONE BY ONE SERVIÇOS - PAULINIA','17150107','27','18:00');
INSERT INTO `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`,`nome`,`emp_id`,`dia`,`hora`) VALUES ('17150107000380','ONE BY ONE SERVIÇOS - JUNDIAI','17150107','27','18:00');
INSERT INTO `auto4doc`.`estabelecimento_tab` (`cpf_cnpj`,`nome`,`emp_id`,`dia`,`hora`) VALUES ('04372548000113','MORILLA CONSULTORIA - MATRIZ','04372548','30','21:00');

-- Table `auto4doc`.`permissao_tab`               
INSERT INTO `auto4doc`.`permissao_tab` (`ID`, `DESCRICAO`) VALUES (100, 'ADMIN');
INSERT INTO `auto4doc`.`permissao_tab` (`ID`, `DESCRICAO`) VALUES (75, 'SUPORTE');
INSERT INTO `auto4doc`.`permissao_tab` (`ID`, `DESCRICAO`) VALUES (50, 'ADMIN_CLIENTE');
INSERT INTO `auto4doc`.`permissao_tab` (`ID`, `DESCRICAO`) VALUES (25, 'CLIENTE');
INSERT INTO `auto4doc`.`permissao_tab` (`ID`, `DESCRICAO`) VALUES (10, 'EXTERNO');
INSERT INTO `auto4doc`.`permissao_tab` (`ID`, `DESCRICAO`) VALUES (1, 'APP');

-- Table `auto4doc`.`usuario_tab`
INSERT INTO `auto4doc`.`usuario_tab` (`ID`, `EMAIL`, `NOME`, `SENHA`, `PERFIL`, `ATIVO`, `NOTIFICA`) VALUES (1, 'jsoares@1by1.com.br', 'jsoares', '$2a$12$Rc8PkIWdc113/YemgxHfcukj4tOfif8hPUsBh10yRL5sI7IHRmdVe', 100, 1, 1);
INSERT INTO `auto4doc`.`usuario_tab` (`ID`, `EMAIL`, `NOME`, `SENHA`, `PERFIL`, `ATIVO`, `NOTIFICA`) VALUES (2, 'teste@1by1.com.br', 'teste', '$2a$12$y23zBW7oFZWD.NEhK1yIh.eWWmrnDoa974iDRM3.L2ITuVwEXa0sO', 25, 1, 0);
INSERT INTO `auto4doc`.`usuario_tab` (`ID`, `EMAIL`, `NOME`, `SENHA`, `PERFIL`, `ATIVO`, `NOTIFICA`) VALUES (3, 'mfalcao@1by1.com.br', 'mfalcao', '$2a$12$24S8YGuaLNtx3wpevqwu.egSPQ0Oy1VD0fOr2WZzXVN5TFM1LpCGW', 100, 1, 0);
INSERT INTO `auto4doc`.`usuario_tab` (`ID`, `EMAIL`, `NOME`, `SENHA`, `PERFIL`, `ATIVO`, `NOTIFICA`) VALUES (4, 'mpena@1by1.com.br', 'mpena', '$2a$12$Esckwn84hrO8hYFnFk5NU.XARcDukHA3cOMElzB8oQUJ4KFTjZkOi', 50, 0, 0);
INSERT INTO `auto4doc`.`usuario_tab` (`ID`, `EMAIL`, `NOME`, `SENHA`, `PERFIL`, `ATIVO`, `NOTIFICA`) VALUES (5, 'nandrade@1by1.com.br', 'nandrade', '$2a$12$yjOOoHfnx6nawfdelKYR6OtHrA9zm94gznYlO.8gH6GZ8JPk5xLBO', 100, 1, 1);
INSERT INTO `auto4doc`.`usuario_tab` (`ID`, `EMAIL`, `NOME`, `SENHA`, `PERFIL`, `ATIVO`, `NOTIFICA`) VALUES (6, 'auto4doc-interno@1by1.com.br', 'auto4doc-interno', '$2a$12$eUC9YJC0f/AQYrnvqneFde/QfoAmJXXmw04WMwIgwtcpV6htzGn26', 1, 1, 0);

-- Table `auto4doc`.`usuario_permissao_tab`
INSERT INTO `auto4doc`.`usuario_permissao_tab` (`USUARIO_ID`, `PERMISSAO_ID`) VALUES (1, 100);
INSERT INTO `auto4doc`.`usuario_permissao_tab` (`USUARIO_ID`, `PERMISSAO_ID`) VALUES (2, 25);
INSERT INTO `auto4doc`.`usuario_permissao_tab` (`USUARIO_ID`, `PERMISSAO_ID`) VALUES (3, 100);
INSERT INTO `auto4doc`.`usuario_permissao_tab` (`USUARIO_ID`, `PERMISSAO_ID`) VALUES (4, 50);
INSERT INTO `auto4doc`.`usuario_permissao_tab` (`USUARIO_ID`, `PERMISSAO_ID`) VALUES (5, 100);
INSERT INTO `auto4doc`.`usuario_permissao_tab` (`USUARIO_ID`, `PERMISSAO_ID`) VALUES (6, 1);

-- Table `auto4doc`.`usu_emp_est_tab` 
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (1, '17150107', '17150107000119');
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (1, '17150107', '17150107000208');
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (1, '17150107', '17150107000380');
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (1, '04372548', '04372548000113');
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (2, '17150107', '17150107000119');                                                                      
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (3, '17150107', '17150107000119');
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (3, '17150107', '17150107000208');
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (3, '17150107', '17150107000380');
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (4, '17150107', '17150107000208');
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (5, '17150107', '17150107000119');
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (5, '17150107', '17150107000208');
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (5, '17150107', '17150107000380');
INSERT INTO `auto4doc`.`usu_emp_est_tab` (`USU_ID`, `EMP_ID`, `EST_ID`) VALUES (5, '04372548', '04372548000113');

-- Table `auto4doc`.`prestador_tab`
INSERT INTO `auto4doc`.`prestador_tab` (`CPF_CNPJ`, `NOME`, `IND_UPLOAD_BLOQUEADO`) VALUES ('04372548000113', 'MORILLA CONSULTORIA EM SISTEMAS LTDA', 0);
INSERT INTO `auto4doc`.`prestador_tab` (`CPF_CNPJ`, `NOME`, `IND_UPLOAD_BLOQUEADO`) VALUES ('23344392000108', 'HASHTAG TREINAMENTOS', 0);
INSERT INTO `auto4doc`.`prestador_tab` (`CPF_CNPJ`, `NOME`, `IND_UPLOAD_BLOQUEADO`) VALUES ('73042962000197', 'THE WALT DISNEY COMPANY BRASIL', 1);
INSERT INTO `auto4doc`.`prestador_tab` (`CPF_CNPJ`, `NOME`, `IND_UPLOAD_BLOQUEADO`) VALUES ('46124624000111', 'UNIMED CAMPINAS COOPERATIVA DE TRABALHO MEDICO', 0);

-- Table `auto4doc`.`estab_pres_tab`
INSERT INTO `auto4doc`.`estab_pres_tab` (`EST_ID`, `PRES_ID`) VALUES ('17150107000119', '04372548000113');
INSERT INTO `auto4doc`.`estab_pres_tab` (`EST_ID`, `PRES_ID`) VALUES ('17150107000119', '23344392000108');
INSERT INTO `auto4doc`.`estab_pres_tab` (`EST_ID`, `PRES_ID`) VALUES ('17150107000119', '73042962000197');
INSERT INTO `auto4doc`.`estab_pres_tab` (`EST_ID`, `PRES_ID`) VALUES ('17150107000119', '46124624000111');
INSERT INTO `auto4doc`.`estab_pres_tab` (`EST_ID`, `PRES_ID`) VALUES ('17150107000208', '23344392000108');
INSERT INTO `auto4doc`.`estab_pres_tab` (`EST_ID`, `PRES_ID`) VALUES ('17150107000208', '73042962000197');
INSERT INTO `auto4doc`.`estab_pres_tab` (`EST_ID`, `PRES_ID`) VALUES ('17150107000208', '46124624000111');
INSERT INTO `auto4doc`.`estab_pres_tab` (`EST_ID`, `PRES_ID`) VALUES ('17150107000380', '73042962000197');

-- Table `auto4doc`.`servico_tab`
INSERT INTO `auto4doc`.`servico_tab` (`CODIGO`, `DESCRICAO`) VALUES ('08.02', 'Treinamento');
INSERT INTO `auto4doc`.`servico_tab` (`CODIGO`, `DESCRICAO`) VALUES ('07.13', 'Dedetização, desinfecção, desinsetização, imunização, higienização, desratização, pulverização e congêneres');
INSERT INTO `auto4doc`.`servico_tab` (`CODIGO`, `DESCRICAO`) VALUES ('09.01', 'Hospedagem de qualquer natureza em hotéis, apart-service condominiais, flat, apart-hotéis, hotéis residência, residence-service, suite service, hotelaria marítima, motéis, pensões e congêneres');
INSERT INTO `auto4doc`.`servico_tab` (`CODIGO`, `DESCRICAO`) VALUES ('04.22', 'Planos de medicina de grupo ou individual e convênios para prestação de assistência médica, hospitalar, odontológica e congêneres');

-- Table `auto4doc`.`nfse_tab`
INSERT INTO `auto4doc`.`nfse_tab` (`TOMADOR`, `PRESTADOR`, `NUMERO`, `SERIE`, `DH_EMISSAO`, `DH_RECEPCAO`, `VLR_DEDUCAO`, `VLR_SERVICO`, `VLR_NOTA`, `DESCRICAO`, `FORMA_PAGAMENTO`, `CODIGO_SERVICO`, `IND_CANCELADA`, `ISS_RETIDO`, `ALIQ_ISS`, `VLR_ISS`, `VLR_PIS`, `VLR_COFINS`, `VLR_CSLL`, `VLR_IRRF`, `VLR_INSS`, `RPS_SERIE`, `RPS_NUMERO`, `CODIGO_VERIFICACAO`, `CAMINHO_PDF`, `STATUS`) 
VALUES ('17150107000119', '04372548000113', '000001', 'NFE', '2022-07-20', '2022-07-30', 0, 1000, 938.50, 'Treinamento', NULL, '08.02', 'N', 'N', 5.00, 50.00, 6.50, 30.00, 10.00, 15.00, 0, '2', '000003', '70c3a1a9', 'nfse_098822.pdf', 'recepcionada');
INSERT INTO `auto4doc`.`nfse_tab` (`TOMADOR`, `PRESTADOR`, `NUMERO`, `SERIE`, `DH_EMISSAO`, `DH_RECEPCAO`, `VLR_DEDUCAO`, `VLR_SERVICO`, `VLR_NOTA`, `DESCRICAO`, `FORMA_PAGAMENTO`, `CODIGO_SERVICO`, `IND_CANCELADA`, `ISS_RETIDO`, `ALIQ_ISS`, `VLR_ISS`, `VLR_PIS`, `VLR_COFINS`, `VLR_CSLL`, `VLR_IRRF`, `VLR_INSS`, `RPS_SERIE`, `RPS_NUMERO`, `CODIGO_VERIFICACAO`, `CAMINHO_PDF`, `STATUS`) 
VALUES ('17150107000119', '04372548000113', '000002', 'NFE', '2022-08-20', '2022-08-01', 0, 10000, 9385, 'Treinamento DFe', NULL, '08.02', 'N', 'N', 5.00, 500, 65, 300, 100, 150, 0, '2', '000004', '85c3a1a7', 'nfse19234890.pdf', 'recepcionada');
INSERT INTO `auto4doc`.`nfse_tab` (`TOMADOR`, `PRESTADOR`, `NUMERO`, `SERIE`, `DH_EMISSAO`, `DH_RECEPCAO`, `VLR_DEDUCAO`, `VLR_SERVICO`, `VLR_NOTA`, `DESCRICAO`, `FORMA_PAGAMENTO`, `CODIGO_SERVICO`, `IND_CANCELADA`, `ISS_RETIDO`, `ALIQ_ISS`, `VLR_ISS`, `VLR_PIS`, `VLR_COFINS`, `VLR_CSLL`, `VLR_IRRF`, `VLR_INSS`, `RPS_SERIE`, `RPS_NUMERO`, `CODIGO_VERIFICACAO`, `CAMINHO_PDF`, `STATUS`) 
VALUES ('17150107000208', '23344392000108', '126694', NULL, '2022-07-16T05:31:16', '2022-07-25T15:34:09', 0, 97.14, 97.14, 'Curso Online Python Impressionador', NULL, '08.02', 'N', 'N', 5.00, 4.86, 0, 0, 0, 0, 0, '1', '27935727', 'GR2T-VZZZ', 'nfse20641250.pdf', 'recepcionada');
