ALTER TABLE auto4doc.Notas
ADD CONSTRAINT estabelecimento
    FOREIGN KEY (cnpjcpf_est)
    REFERENCES auto4doc.estabelecimentos (cnpjcpf_est)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION,
ADD CONSTRAINT prestador
    FOREIGN KEY (cnpjcpf_prest)
    REFERENCES auto4doc.prestadores (cnpjcpf_prest)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION;