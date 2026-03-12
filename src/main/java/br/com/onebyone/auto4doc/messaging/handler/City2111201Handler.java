package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City2111201Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City2111201Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.NUMERO_NOTA)) {
                isInvoice = true;
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.NUMERO_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.DATA_HORA_EMISSAO, normalizeString(content.get(i + 2))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.DATA_HORA_EMISSAO)) {
                int numberOfLines = i + 2;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City2111201Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.RAZAO_SOCIAL_PRESTADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 2));
                    }

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City2111201Dictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.RAZAO_SOCIAL_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
                    }

                    // Usa regexpara identificar o CNPJ
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City2111201Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City2111201Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line));
                    discriminacao.append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.VALOR_SERVICO)) {
                if (convertValueToDouble(content.get(i + 1)) > 1) {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                    indexVisited.add(i + 1);
                } else {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 2)));
                    indexVisited.add(i + 2);
                }
                continue;
            }


            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 19)));
                indexVisited.add(i + 19);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.ISS_RETIDO)) {
                if ("NÃO".equals(content.get(i + 9))) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (normalizedContent.startsWith(City2111201Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 9), 4));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2111201Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2111201Dictionary.CODIGO_SERVICO)) {
                if (content.get(i + 1).contains("LC116")) {
                    String codigoServico = getCodigoServico(content.get(i + 1).replaceAll("LC116", ""));
                    if (codigoServico != null){
                        nfse.setServico(codigoServico);
                        nfse.setServicoLC116(codigoServico);
                    }
                } else {
                    String codigoServico = getCodigoServico(content.get(i + 1));
                    if (codigoServico != null){
                        nfse.setServico(codigoServico);
                        nfse.setServicoLC116(codigoServico);
                    }
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City2111201Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(City2111201Dictionary.CODIGO_VERIFICACAO)) {
                String codigo = normalizedContent.split("codigo de validacao ")[1];
                if (codigo.contains("-")) {
                    nfse.setCodigoVerificacao(codigo.replaceAll("- ", ""));
                } else {
                    nfse.setCodigoVerificacao(codigo);

                }
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SAO_JOSE_DE_RIBAMAR.getCityCode(),
                        AvailableCities.SAO_JOSE_DE_RIBAMAR.getName(),
                        AvailableCities.SAO_JOSE_DE_RIBAMAR.getUf(),
                        null));
    }
}
